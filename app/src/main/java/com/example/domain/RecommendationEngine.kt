package com.example.domain

import com.example.data.model.ActionCategory
import com.example.data.model.ActionPeriod
import com.example.data.model.ActionPriority
import com.example.data.model.AgeGroup
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.CommuteMode
import com.example.data.model.CommuteOptionAnalysis
import com.example.data.model.CookingVentilation
import com.example.data.model.DailyActionItem
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.data.model.IndoorAirAssessment
import com.example.data.model.IndoorRoomTip
import com.example.data.model.IndoorTrigger
import java.util.Locale
import kotlin.math.roundToInt

object RecommendationEngine {

    fun generateDailyActionPlan(
        dateKey: String,
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): List<DailyActionItem> {
        val aqi = if (snapshot?.mode == DataSourceMode.UNAVAILABLE) null else snapshot?.usAqi
        val isDemo = snapshot?.mode == DataSourceMode.DEMO
        val dataPrefix = when {
            aqi == null -> "Live AQI is currently unavailable; using general protective habits."
            isDemo -> "Demo AQI $aqi (${snapshot?.category?.label})."
            else -> "Current live US AQI is $aqi (${snapshot?.category?.label}) in ${profile.cityName}."
        }
        val hasChildren = profile.members.any { it.ageGroup == AgeGroup.CHILD }
        val hasOlderAdults = profile.members.any { it.ageGroup == AgeGroup.OLDER_ADULT }
        val cleanestWindow = snapshot?.cleanestForecastWindow
        val isElevated = aqi != null && aqi > 100
        val isHigh = aqi != null && aqi > 150

        val items = mutableListOf<DailyActionItem>()

        // MORNING
        items.add(
            DailyActionItem(
                id = "${dateKey}_m1",
                dateKey = dateKey,
                period = ActionPeriod.MORNING,
                priority = if (isElevated) ActionPriority.HIGH else ActionPriority.MEDIUM,
                category = ActionCategory.CHECK,
                title = "Check morning AQI before ${profile.morningCommuteTime} departure",
                reason = "$dataPrefix Morning traffic and calm boundary-layer winds can trap PM2.5 near street level.",
                timeWindow = "Before ${profile.morningCommuteTime}"
            )
        )

        val commuteTitle = when {
            isHigh && profile.primaryCommuteMode == CommuteMode.MOTORCYCLE ->
                "Reduce roadway exposure on ${profile.morningCommuteTime} motorcycle trip"
            isElevated && profile.primaryCommuteMode == CommuteMode.CAR ->
                "Switch cabin AC to recirculate on congested corridors"
            isElevated && (profile.primaryCommuteMode == CommuteMode.WALKING || profile.primaryCommuteMode == CommuteMode.CYCLING) ->
                "Shift route onto low-traffic side streets"
            else ->
                "Use steady-pace, low-traffic routing for ${profile.primaryCommuteMode.label}"
        }
        val commuteReason = when {
            isHigh && profile.primaryCommuteMode == CommuteMode.MOTORCYCLE ->
                "Open two-wheeler riding in AQI $aqi places riders directly in vehicle tailpipe plumes. If enclosed transit or carpool is feasible, use it; otherwise wear a well-fitting N95/KF94 mask and depart 10–15 min outside peak gridlock."
            isElevated ->
                "Elevated outdoor AQI ($aqi) concentrates NO₂ and fine particles along arterial lanes. Keeping windows closed or taking calmer backstreets lowers trip exposure."
            else ->
                "Current air quality allows your routine ${profile.primaryCommuteMode.label.lowercase(Locale.US)} trip; avoiding idling junctions keeps both exposure and emissions lower."
        }
        items.add(
            DailyActionItem(
                id = "${dateKey}_m2",
                dateKey = dateKey,
                period = ActionPeriod.MORNING,
                priority = if (isHigh) ActionPriority.HIGH else ActionPriority.MEDIUM,
                category = ActionCategory.COMMUTE,
                title = commuteTitle,
                reason = commuteReason,
                timeWindow = profile.morningCommuteTime
            )
        )

        // AFTERNOON
        items.add(
            DailyActionItem(
                id = "${dateKey}_a1",
                dateKey = dateKey,
                period = ActionPeriod.AFTERNOON,
                priority = if (isElevated && (hasChildren || hasOlderAdults)) ActionPriority.HIGH else ActionPriority.MEDIUM,
                category = ActionCategory.OUTDOOR,
                title = if (hasChildren) "Adjust school/afternoon outdoor breaks for children" else "Pace midday outdoor errands (${profile.workSchoolHours})",
                reason = when {
                    isHigh -> "At AQI $aqi, prolonged vigorous outdoor play increases particle intake; prefer shaded indoor recreation during midday hours."
                    isElevated -> "Sensitive groups including children benefit from shorter outdoor exertion and staying away from busy pickup lanes."
                    else -> "Moderate or good conditions allow normal school and work routines; stay hydrated and check afternoon ozone if sunny."
                },
                timeWindow = "12:30 – 3:30 PM"
            )
        )

        val indoorMiddayTitle = when {
            isElevated -> "Keep exterior windows closed; vent kitchen during lunch prep"
            else -> "Briefly cross-ventilate indoors for 15 minutes"
        }
        val indoorMiddayReason = when {
            isElevated -> "Outdoor AQI ($aqi) is elevated, so opening windows brings outdoor particulates inside. Run your ${profile.cookingVentilation.label.lowercase(Locale.US)} while cooking instead."
            aqi == null -> "Without confirmed live outdoor AQI, avoid leaving roadside windows wide open during heavy traffic; prioritize kitchen exhaust during cooking."
            else -> "With cleaner outdoor air (AQI $aqi), short cross-ventilation flushes indoor CO₂, cooking fumes, and cleaning VOCs."
        }
        items.add(
            DailyActionItem(
                id = "${dateKey}_a2",
                dateKey = dateKey,
                period = ActionPeriod.AFTERNOON,
                priority = if (isElevated) ActionPriority.HIGH else ActionPriority.LOW,
                category = ActionCategory.INDOOR,
                title = indoorMiddayTitle,
                reason = indoorMiddayReason,
                timeWindow = "1:00 – 4:00 PM"
            )
        )

        // EVENING
        val eveningTitle = when {
            isHigh -> "Move ${profile.outdoorActivityType.lowercase(Locale.US)} indoors today"
            isElevated && cleanestWindow != null && cleanestWindow.usAqi < (aqi ?: 150) - 12 ->
                "Shift outdoor activity toward cleaner ${cleanestWindow.hourLabel} window (~AQI ${cleanestWindow.usAqi})"
            isElevated ->
                "Keep ${profile.outdoorActivityType.lowercase(Locale.US)} brief & low-intensity"
            else ->
                "Enjoy planned ${profile.outdoorActivityType.lowercase(Locale.US)} at ${profile.outdoorActivityTime}"
        }
        val eveningReason = when {
            isHigh -> "Evening traffic and cooling air often push PM2.5 higher (AQI $aqi). Indoor stretching, games, or courtyard play away from roads avoids peak exposure."
            isElevated && cleanestWindow != null -> "Forecast trend indicates cleaner air near ${cleanestWindow.hourLabel} (estimated AQI ${cleanestWindow.usAqi}). Shifting activity time reduces total particle dose."
            isElevated -> "Keep active play away from main roads and shorten intense cardio while AQI remains elevated."
            else -> "Conditions are favorable for outdoor family movement; parks and tree-lined paths offer extra buffer from roadway dust."
        }
        items.add(
            DailyActionItem(
                id = "${dateKey}_e1",
                dateKey = dateKey,
                period = ActionPeriod.EVENING,
                priority = if (isElevated) ActionPriority.HIGH else ActionPriority.MEDIUM,
                category = ActionCategory.OUTDOOR,
                title = eveningTitle,
                reason = eveningReason,
                timeWindow = profile.outdoorActivityTime
            )
        )

        items.add(
            DailyActionItem(
                id = "${dateKey}_e2",
                dateKey = dateKey,
                period = ActionPeriod.EVENING,
                priority = ActionPriority.MEDIUM,
                category = ActionCategory.INDOOR,
                title = "Control evening cooking smoke and entryway dust",
                reason = "Dinner cooking and shoes brought indoors are top indoor PM2.5 spikes. Cover pans, run exhaust for 10 min after cooking, and leave outdoor footwear at the door.",
                timeWindow = "6:30 – 8:30 PM"
            )
        )

        // NIGHT
        val nightTitle = if (profile.hasAirPurifier) {
            "Run HEPA purifier in sleeping rooms 30 min before bedtime"
        } else {
            "Prepare low-dust, closed-window bedroom airflow for sleep"
        }
        val nightReason = if (profile.hasAirPurifier) {
            "Pre-cleaning bedrooms on medium speed, then switching to quiet sleep mode, maintains lower overnight particle levels without drafts."
        } else if (isElevated) {
            "Keep street-facing bedroom windows closed while outdoor AQI ($aqi) is elevated, damp-wipe surfaces rather than dry-dusting, and avoid burning coils or incense indoors."
        } else {
            "Damp-wipe dusty surfaces, avoid scented sprays or incense before bed, and keep airflow gentle and dust-free."
        }
        items.add(
            DailyActionItem(
                id = "${dateKey}_n1",
                dateKey = dateKey,
                period = ActionPeriod.NIGHT,
                priority = if (isElevated) ActionPriority.HIGH else ActionPriority.MEDIUM,
                category = ActionCategory.INDOOR,
                title = nightTitle,
                reason = nightReason,
                timeWindow = "9:00 – 10:30 PM"
            )
        )

        items.add(
            DailyActionItem(
                id = "${dateKey}_n2",
                dateKey = dateKey,
                period = ActionPeriod.NIGHT,
                priority = ActionPriority.LOW,
                category = ActionCategory.CHECK,
                title = "Review tomorrow's morning commute & log today's actions",
                reason = "Checking overnight forecast trends helps decide morning school/work commute alternatives ahead of rush hour.",
                timeWindow = "Before bedtime"
            )
        )

        return items
    }

    fun buildIndoorAssessment(
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): IndoorAirAssessment {
        val aqi = if (snapshot?.mode == DataSourceMode.UNAVAILABLE) null else snapshot?.usAqi
        val shouldOpenWindows = aqi != null && aqi <= 75

        val ventilationVerdict = when {
            aqi == null -> "Outdoor AQI unavailable — ventilate cautiously away from traffic hours and use kitchen exhaust."
            aqi <= 50 -> "Good outdoor air (AQI $aqi) — ideal time for 15–20 minutes of cross-ventilation."
            aqi <= 75 -> "Acceptable outdoor air (AQI $aqi) — brief ventilation is helpful when traffic outside is light."
            aqi <= 100 -> "Moderate outdoor air (AQI $aqi) — keep roadside windows mostly closed; ventilate briefly only during cleaner hours."
            else -> "Do NOT open exterior windows automatically (AQI $aqi). Keep outdoor pollution out and focus on indoor filtration and source control."
        }

        val indoorVsOutdoor = "Outdoor air pollution is driven by traffic exhaust, industrial plumes, road dust, and regional haze. " +
            "Indoor air combines infiltrating outdoor particles WITH indoor-generated pollutants like frying aerosols, gas stove NO₂, incense/smoke, cleaning VOCs, and resuspended floor dust. " +
            "When outdoor AQI is high, closing windows blocks outdoor spikes, so reducing indoor sources becomes even more critical."

        val purifierGuidance = if (profile.hasAirPurifier) {
            val rooms = profile.purifierRoomCount.coerceAtLeast(1)
            "You have filtration covering $rooms room(s). Place units away from walls/curtains, keep doors closed in the active room, run medium-high during cooking or high-AQI hours, and check pre-filter dust monthly."
        } else {
            "No dedicated HEPA air purifier configured. Prioritize keeping street-facing gaps sealed on poor-AQI days, running your ${profile.cookingVentilation.label.lowercase(Locale.US)}, wet-mopping instead of dry sweeping, and creating one low-dust sleeping room."
        }

        val sourceTips = mutableListOf<String>()
        if (IndoorTrigger.COOKING_SMOKE in profile.indoorTriggers) {
            sourceTips.add("Cooking smoke: Use back burners under the ${profile.cookingVentilation.label.lowercase(Locale.US)}, cover pans, and run exhaust 10 minutes after finishing.")
        }
        if (IndoorTrigger.ROAD_DUST in profile.indoorTriggers) {
            sourceTips.add("Dust control: Use a damp microfiber cloth and wet mop instead of dry brooms; keep a shoe-free doormat at the entryway.")
        }
        if (IndoorTrigger.CLEANING_SPRAYS in profile.indoorTriggers) {
            sourceTips.add("Cleaning products: Swap aerosol air fresheners and strong chlorine/ammonia sprays for unscented liquid cleaners or diluted vinegar/soap.")
        }
        if (IndoorTrigger.INCENSE_CANDLES in profile.indoorTriggers) {
            sourceTips.add("Incense & candles: Burning sticks, coils, or scented candles releases concentrated fine particles indoors — pause during elevated AQI days.")
        }
        if (IndoorTrigger.INDOOR_SMOKING in profile.indoorTriggers) {
            sourceTips.add("Smoke-free indoors: Keep all tobacco and smoke strictly outdoors away from open doors and windows.")
        }
        if (IndoorTrigger.PET_DANDER in profile.indoorTriggers) {
            sourceTips.add("Soft surfaces: Wash bedding weekly in warm water and vacuum upholstered seating regularly.")
        }
        if (sourceTips.isEmpty()) {
            sourceTips.add("Keep cooking exhaust active, avoid unvented combustion indoors, and wet-mop floors to prevent dust resuspension.")
        }

        val roomTips = listOf(
            IndoorRoomTip(
                roomName = "Kitchen",
                actionTitle = "Capture cooking particles at the source",
                detail = "Run ${profile.cookingVentilation.label.lowercase(Locale.US)} before heating oil, use lids on simmering pots, and clean grease filters regularly.",
                priority = ActionPriority.HIGH
            ),
            IndoorRoomTip(
                roomName = "Living Room",
                actionTitle = if (shouldOpenWindows) "Short cross-breeze refresh" else "Keep street-facing windows sealed",
                detail = if (shouldOpenWindows) {
                    "Open opposite windows for 15 minutes away from peak rush hour to clear stale indoor air."
                } else {
                    "Outdoor AQI is elevated or unconfirmed; keep exterior windows closed and damp-dust flat surfaces."
                },
                priority = if (shouldOpenWindows) ActionPriority.MEDIUM else ActionPriority.HIGH
            ),
            IndoorRoomTip(
                roomName = "Bedrooms",
                actionTitle = "Create a calm overnight clean-air zone",
                detail = if (profile.hasAirPurifier) {
                    "Run HEPA filtration 30 minutes before sleep with bedroom doors closed, then switch to sleep mode."
                } else {
                    "Keep windows shut during high-AQI nights, reduce clutter that traps dust, and wash pillowcases weekly."
                },
                priority = ActionPriority.HIGH
            ),
            IndoorRoomTip(
                roomName = "Entryway",
                actionTitle = "Stop street dust at the door",
                detail = "Leave outdoor shoes and dusty jackets near the entrance so road particles aren't tracked across floors.",
                priority = ActionPriority.MEDIUM
            )
        )

        return IndoorAirAssessment(
            ventilationVerdict = ventilationVerdict,
            shouldOpenWindows = shouldOpenWindows,
            indoorVsOutdoorExplanation = indoorVsOutdoor,
            purifierGuidance = purifierGuidance,
            sourceReductionTips = sourceTips,
            roomByRoomTips = roomTips
        )
    }

    fun analyzeCommuteOptions(
        profile: FamilyProfile,
        snapshot: AirQualitySnapshot?
    ): List<CommuteOptionAnalysis> {
        val distance = profile.commuteDistanceKm.coerceIn(0.5, 100.0)
        val aqi = if (snapshot?.mode == DataSourceMode.UNAVAILABLE) null else snapshot?.usAqi
        val currentCo2 = profile.primaryCommuteMode.tailpipeCo2KgPerKm * distance

        return CommuteMode.entries.map { mode ->
            val speedKmh = when (mode) {
                CommuteMode.WALKING -> 4.8
                CommuteMode.CYCLING -> 14.0
                CommuteMode.MOTORCYCLE -> 26.0
                CommuteMode.CAR -> 24.0
                CommuteMode.PUBLIC_TRANSIT -> 20.0
            }
            val minutes = ((distance / speedKmh) * 60.0).roundToInt().coerceAtLeast(3)
            val co2Kg = mode.tailpipeCo2KgPerKm * distance
            val delta = currentCo2 - co2Kg

            val exposureContext = when (mode) {
                CommuteMode.WALKING -> when {
                    aqi == null -> "Zero tailpipe emissions, but personal exposure depends strongly on road traffic and current AQI."
                    aqi > 150 -> "Not ideal for long trips during AQI $aqi because elevated breathing rate increases inhaled particles."
                    else -> "Practical for shorter trips (<2.5 km) when using shaded side streets away from heavy traffic."
                }
                CommuteMode.CYCLING -> when {
                    aqi == null -> "Zero tailpipe emissions; personal particle intake rises with exertion near busy roads."
                    aqi > 130 -> "Higher breathing rate during AQI $aqi increases particle intake unless on separated low-traffic greenways."
                    else -> "Strong low-emission option for 2–10 km when separated bike paths or calm neighborhood roads exist."
                }
                CommuteMode.MOTORCYCLE -> "Riders sit close to exhaust height in stop-and-go lanes. Lowering peak-hour idling or wearing a certified N95/KF94 helps when AQI is elevated."
                CommuteMode.CAR -> "Direct tailpipe emissions are higher per solo passenger, though closed windows with AC recirculation and a clean cabin filter can reduce in-cabin particles during poor-AQI days."
                CommuteMode.PUBLIC_TRANSIT -> "Lower per-passenger emissions than solo driving; personal exposure depends on whether vehicles are enclosed/AC and how close stops are to heavy traffic."
            }

            val practicalAdvice = when (mode) {
                CommuteMode.WALKING -> if (distance <= 2.5) "Feasible daily distance (${String.format(Locale.US, "%.1f", distance)} km)." else "Better combined with transit for a ${String.format(Locale.US, "%.1f", distance)} km trip."
                CommuteMode.CYCLING -> if (distance <= 10.0) "Feasible on calmer morning routes (${minutes} min est.)." else "Longer trip (${minutes} min); consider e-bike or transit."
                CommuteMode.MOTORCYCLE -> "Avoid tailgating diesel buses/trucks; shift departure 15 min off peak where possible."
                CommuteMode.CAR -> "Carpooling with family or colleagues splits per-person tailpipe emissions; replace cabin filter every 12 months."
                CommuteMode.PUBLIC_TRANSIT -> "Wait slightly back from bus bays/curbside exhaust while boarding."
            }

            val tradeOffNote = "Note: Tailpipe CO₂ reduction and personal pollution exposure are distinct — an option with lower emissions is not automatically lower-exposure on a heavily congested high-AQI arterial."

            CommuteOptionAnalysis(
                mode = mode,
                isCurrentMode = mode == profile.primaryCommuteMode,
                estimatedTripMinutes = minutes,
                estimatedTailpipeCo2Kg = co2Kg,
                co2DeltaVsCurrentKg = delta,
                exposureContext = exposureContext,
                practicalAdvice = practicalAdvice,
                tradeOffNote = tradeOffNote
            )
        }
    }
}
