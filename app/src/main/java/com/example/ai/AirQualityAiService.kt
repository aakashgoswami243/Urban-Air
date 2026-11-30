package com.example.ai

import android.util.Log
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.Locale

private const val TAG = "AirQualityAiService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class AirQualityAiService {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(SYSTEM_INSTRUCTIONS)
            }
        )
    }

    private var activeChat: Chat? = null
    private var lastContextFingerprint: String? = null

    fun resetSession() {
        activeChat = null
        lastContextFingerprint = null
    }

    fun streamFamilyResponse(
        userMessage: String,
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): Flow<String> = flow {
        val sanitized = sanitizeUserInput(userMessage)
        require(sanitized.isNotBlank()) { "Please enter a question about your family's air quality or routine." }

        val contextBlock = buildGroundedContext(profile, snapshot)
        val fingerprint = "${profile.cityName}|${snapshot?.mode}|${snapshot?.usAqi}|${profile.primaryCommuteMode}"
        val shouldIncludeFullContext = activeChat == null || lastContextFingerprint != fingerprint

        val chat = activeChat ?: chatModel.startChat(history = emptyList<Content>()).also {
            activeChat = it
        }
        lastContextFingerprint = fingerprint

        val promptToSend = if (shouldIncludeFullContext) {
            """
            [VERIFIED CONTEXT — DO NOT INVENT READINGS OUTSIDE THIS BLOCK]
            $contextBlock

            [USER QUESTION]
            $sanitized
            """.trimIndent()
        } else {
            """
            [CURRENT DATA STATUS: ${snapshot?.mode?.name ?: "UNAVAILABLE"} | AQI: ${snapshot?.usAqi?.toString() ?: "Unavailable"} | City: ${profile.cityName}]
            [USER FOLLOW-UP]
            $sanitized
            """.trimIndent()
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(AI_TIMEOUT_MS) {
                chat.sendMessageStream(promptToSend).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Assistant returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming response timed out", e)
            throw IllegalStateException("AI assistant timed out after 60 seconds. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            throw e
        }
    }

    suspend fun generateDailyBrief(
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): String {
        val contextBlock = buildGroundedContext(profile, snapshot)
        val prompt = """
            $contextBlock

            Create a concise, calm 4-bullet Family Air Quality Brief for today (max 110 words total):
            1. Current air status (citing exact mode: LIVE DATA, DEMO DATA, or UNAVAILABLE DATA, plus timestamp/source).
            2. Highest-exposure routine slot for this specific family and why.
            3. One practical commute or outdoor timing adjustment (only cite forecast times if present in the context).
            4. One specific indoor air step tailored to their home setup.
        """.trimIndent()

        return try {
            withTimeout(AI_TIMEOUT_MS) {
                val response = chatModel.generateContent(prompt)
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Model returned an empty daily brief.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Daily brief timed out", e)
            throw IllegalStateException("Daily brief timed out after 60 seconds.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily brief generation failed", e)
            throw e
        }
    }

    private fun sanitizeUserInput(raw: String): String {
        return raw
            .replace(Regex("[\\p{Cntrl}&&[^\n\t]]"), "")
            .trim()
            .take(1000)
    }

    private fun buildGroundedContext(
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Location: ${profile.toCityOption().displayLabel} (${String.format(Locale.US, "%.3f, %.3f", profile.latitude, profile.longitude)})")
        if (snapshot == null || snapshot.mode == DataSourceMode.UNAVAILABLE) {
            sb.appendLine("Data Status: UNAVAILABLE DATA (No live AQI readings currently available. State this clearly and provide general non-fabricated advice.)")
        } else {
            val modeLabel = if (snapshot.mode == DataSourceMode.DEMO) "DEMO DATA (SIMULATED — NOT LIVE)" else "LIVE DATA"
            sb.appendLine("Data Status: $modeLabel")
            sb.appendLine("Source: ${snapshot.sourceName}")
            sb.appendLine("Timestamp: ${snapshot.apiTimestamp}")
            sb.appendLine("US AQI: ${snapshot.usAqi ?: "Unavailable"} (${snapshot.category.label})")
            sb.appendLine("European AQI: ${snapshot.europeanAqi ?: "Unavailable"}")
            if (snapshot.pollutants.isNotEmpty()) {
                val pList = snapshot.pollutants.joinToString(", ") {
                    "${it.code}: ${String.format(Locale.US, "%.1f", it.value)} ${it.unit} (${it.statusLabel})"
                }
                sb.appendLine("Available Pollutants: $pList")
            }
            snapshot.weather?.let { w ->
                sb.appendLine(
                    "Weather: ${w.conditionLabel}, Temp=${w.temperatureC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "N/A"}, " +
                        "Humidity=${w.humidityPercent?.let { "$it%" } ?: "N/A"}, " +
                        "Wind=${w.windSpeedKmh?.let { String.format(Locale.US, "%.1f km/h", it) } ?: "N/A"}"
                )
            }
            snapshot.cleanestForecastWindow?.let { clean ->
                sb.appendLine("Forecast Cleanest Window: around ${clean.hourLabel} (est. US AQI ${clean.usAqi})")
            }
            snapshot.peakForecastWindow?.let { peak ->
                sb.appendLine("Forecast Peak Pollution Window: around ${peak.hourLabel} (est. US AQI ${peak.usAqi})")
            }
        }

        sb.appendLine("--- Family Profile ---")
        sb.appendLine("Family Size: ${profile.familySize}")
        if (profile.members.isNotEmpty()) {
            val mText = profile.members.joinToString("; ") { "${it.name} (${it.ageGroup.label}, ${it.primaryActivity})" }
            sb.appendLine("Members: $mText")
        }
        sb.appendLine("Morning Commute: ${profile.morningCommuteTime} via ${profile.primaryCommuteMode.label} (~${String.format(Locale.US, "%.1f", profile.commuteDistanceKm)} km one-way)")
        sb.appendLine("Work / School Hours: ${profile.workSchoolHours}")
        sb.appendLine("Planned Outdoor Activity: ${profile.outdoorActivityType} at ${profile.outdoorActivityTime}")
        sb.appendLine("Indoor Setup: Ventilation=${profile.ventilationType.label}, Air Purifier=${if (profile.hasAirPurifier) "Yes (${profile.purifierRoomCount} rooms)" else "No"}, Cooking Exhaust=${profile.cookingVentilation.label}")
        if (profile.indoorTriggers.isNotEmpty()) {
            sb.appendLine("Indoor Triggers Noted: ${profile.indoorTriggers.joinToString(", ") { it.label }}")
        }
        return sb.toString()
    }

    companion object {
        private val SYSTEM_INSTRUCTIONS = """
            You are the Urban Air Quality Assistant, a calm, practical, scientifically grounded family air-quality advisor.
            
            STRICT RESPONSIBLE AI RULES:
            1. NEVER invent, guess, or fabricate AQI numbers, pollutant levels, forecast hours, or environmental statistics. Use ONLY the verified values supplied in the context block.
            2. Clearly distinguish verified readings (cite Data Status: LIVE DATA, DEMO DATA, or UNAVAILABLE DATA, plus source/timestamp) from general estimates or qualitative guidance.
            3. If Data Status is UNAVAILABLE DATA, explicitly say live readings are unavailable right now and offer general protective habits without pretending they reflect live measurements.
            4. If Data Status is DEMO DATA, remind the user that recommendations are based on the simulated demo scenario.
            5. NEVER provide medical diagnoses, prescribe medication, or claim to predict or prevent specific diseases. Avoid fear-based or alarming language. Keep tone calm, supportive, and empowering.
            6. Always explain WHY each recommendation matters for this specific family's routine, age groups, commute mode, and indoor environment.
            7. NEVER recommend automatically opening windows when outdoor AQI is above 100 or unavailable; explain the trade-off between outdoor infiltration and indoor pollution sources.
            8. For commuting, clearly separate lower tailpipe emissions from lower personal pollution exposure — never claim a mode is always cleaner for personal exposure without context.
            9. If useful context is missing (e.g., whether a school has indoor recess or whether public transit is AC-enclosed), ask 1–2 concise follow-up questions at the end.
            10. Structure responses cleanly with short headings or bullet points for easy reading on a phone screen.
        """.trimIndent()
    }
}
