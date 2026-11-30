package com.example.data.repository

import com.example.data.local.AlertPreferenceDao
import com.example.data.local.AlertPreferenceEntity
import com.example.data.local.CommuteLogDao
import com.example.data.local.CommuteLogEntity
import com.example.data.local.DailyActionDao
import com.example.data.local.DailyActionEntity
import com.example.data.local.FamilyProfileDao
import com.example.data.local.FamilyProfileEntity
import com.example.data.model.ActionCategory
import com.example.data.model.ActionPeriod
import com.example.data.model.ActionPriority
import com.example.data.model.AgeGroup
import com.example.data.model.AlertPreferences
import com.example.data.model.CommuteLogItem
import com.example.data.model.CommuteMode
import com.example.data.model.CookingVentilation
import com.example.data.model.DailyActionItem
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyProfile
import com.example.data.model.IndoorTrigger
import com.example.data.model.VentilationType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FamilyRepository(
    private val profileDao: FamilyProfileDao,
    private val dailyActionDao: DailyActionDao,
    private val commuteLogDao: CommuteLogDao,
    private val alertPreferenceDao: AlertPreferenceDao
) {
    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val profileFlow: Flow<FamilyProfile> = profileDao.observeProfile().map { entity ->
        entity?.toDomain() ?: FamilyProfile()
    }

    fun observeActionsForDate(dateKey: String): Flow<List<DailyActionItem>> =
        dailyActionDao.observeActionsForDate(dateKey).map { list ->
            list.map { it.toDomain() }
        }

    val recentActionsFlow: Flow<List<DailyActionItem>> =
        dailyActionDao.observeRecentActions().map { list ->
            list.map { it.toDomain() }
        }

    val commuteLogsFlow: Flow<List<CommuteLogItem>> =
        commuteLogDao.observeLogs().map { list ->
            list.map { it.toDomain() }
        }

    val alertPreferencesFlow: Flow<AlertPreferences> =
        alertPreferenceDao.observePreferences().map { entity ->
            entity?.toDomain() ?: AlertPreferences()
        }

    suspend fun saveProfile(profile: FamilyProfile) {
        if (!profile.localStorageConsent) {
            profileDao.clearAll()
            return
        }
        profileDao.upsertProfile(profile.toEntity())
    }

    suspend fun syncDailyActions(dateKey: String, generated: List<DailyActionItem>) {
        val existingById = dailyActionDao.getActionsForDateOnce(dateKey).associateBy { it.id }
        val merged = generated.map { item ->
            val prev = existingById[item.id]
            item.copy(
                isCompleted = prev?.isCompleted ?: false,
                completedAt = prev?.completedAt
            ).toEntity()
        }
        dailyActionDao.upsertActions(merged)
    }

    suspend fun toggleActionCompleted(actionId: String, completed: Boolean) {
        dailyActionDao.setActionCompleted(
            id = actionId,
            completed = completed,
            completedAt = if (completed) System.currentTimeMillis() else null
        )
    }

    suspend fun logCommute(
        chosenMode: CommuteMode,
        baselineMode: CommuteMode,
        distanceKm: Double,
        note: String
    ) {
        val safeDistance = distanceKm.coerceIn(0.2, 250.0)
        val savedKg = ((baselineMode.tailpipeCo2KgPerKm - chosenMode.tailpipeCo2KgPerKm) * safeDistance)
            .coerceAtLeast(0.0)
        commuteLogDao.insertLog(
            CommuteLogEntity(
                dateKey = todayDateKey(),
                chosenMode = chosenMode.name,
                baselineMode = baselineMode.name,
                distanceKm = safeDistance,
                estimatedCo2SavedKg = savedKg,
                note = note.trim().take(120)
            )
        )
    }

    suspend fun deleteCommuteLog(id: Long) {
        commuteLogDao.deleteLog(id)
    }

    suspend fun saveAlertPreferences(prefs: AlertPreferences) {
        alertPreferenceDao.upsertPreferences(prefs.toEntity())
    }

    suspend fun clearAllLocalData() {
        profileDao.clearAll()
        dailyActionDao.clearAll()
        commuteLogDao.clearAll()
        alertPreferenceDao.clearAll()
    }

    private fun FamilyProfile.toEntity(): FamilyProfileEntity {
        val membersArray = JSONArray()
        members.forEach { m ->
            membersArray.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("ageGroup", m.ageGroup.name)
                    put("primaryActivity", m.primaryActivity)
                }
            )
        }
        val triggersArray = JSONArray()
        indoorTriggers.forEach { triggersArray.put(it.name) }

        return FamilyProfileEntity(
            id = 1,
            cityName = cityName,
            adminArea = adminArea,
            country = country,
            latitude = latitude,
            longitude = longitude,
            familySize = familySize,
            membersSerialized = membersArray.toString(),
            morningCommuteTime = morningCommuteTime,
            workSchoolHours = workSchoolHours,
            outdoorActivityTime = outdoorActivityTime,
            outdoorActivityType = outdoorActivityType,
            primaryCommuteMode = primaryCommuteMode.name,
            commuteDistanceKm = commuteDistanceKm,
            ventilationType = ventilationType.name,
            hasAirPurifier = hasAirPurifier,
            purifierRoomCount = purifierRoomCount,
            cookingVentilation = cookingVentilation.name,
            indoorTriggersSerialized = triggersArray.toString(),
            onboardingCompleted = onboardingCompleted,
            localStorageConsent = localStorageConsent,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun FamilyProfileEntity.toDomain(): FamilyProfile {
        val parsedMembers = runCatching {
            val arr = JSONArray(membersSerialized)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FamilyMember(
                    id = obj.optString("id", "m$i"),
                    name = obj.optString("name", "Member ${i + 1}"),
                    ageGroup = runCatching { AgeGroup.valueOf(obj.optString("ageGroup")) }
                        .getOrDefault(AgeGroup.ADULT),
                    primaryActivity = obj.optString("primaryActivity", "Daily routine")
                )
            }
        }.getOrDefault(emptyList())

        val parsedTriggers = runCatching {
            val arr = JSONArray(indoorTriggersSerialized)
            (0 until arr.length()).mapNotNull { i ->
                runCatching { IndoorTrigger.valueOf(arr.getString(i)) }.getOrNull()
            }.toSet()
        }.getOrDefault(emptySet())

        return FamilyProfile(
            cityName = cityName,
            adminArea = adminArea,
            country = country,
            latitude = latitude,
            longitude = longitude,
            familySize = familySize,
            members = parsedMembers,
            morningCommuteTime = morningCommuteTime,
            workSchoolHours = workSchoolHours,
            outdoorActivityTime = outdoorActivityTime,
            outdoorActivityType = outdoorActivityType,
            primaryCommuteMode = runCatching { CommuteMode.valueOf(primaryCommuteMode) }
                .getOrDefault(CommuteMode.MOTORCYCLE),
            commuteDistanceKm = commuteDistanceKm,
            ventilationType = runCatching { VentilationType.valueOf(ventilationType) }
                .getOrDefault(VentilationType.MIXED),
            hasAirPurifier = hasAirPurifier,
            purifierRoomCount = purifierRoomCount,
            cookingVentilation = runCatching { CookingVentilation.valueOf(cookingVentilation) }
                .getOrDefault(CookingVentilation.EXHAUST_FAN),
            indoorTriggers = parsedTriggers,
            onboardingCompleted = onboardingCompleted,
            localStorageConsent = localStorageConsent
        )
    }

    private fun DailyActionItem.toEntity(): DailyActionEntity = DailyActionEntity(
        id = id,
        dateKey = dateKey,
        period = period.name,
        priority = priority.name,
        category = category.name,
        title = title,
        reason = reason,
        timeWindow = timeWindow,
        isCompleted = isCompleted,
        completedAt = completedAt
    )

    private fun DailyActionEntity.toDomain(): DailyActionItem = DailyActionItem(
        id = id,
        dateKey = dateKey,
        period = runCatching { ActionPeriod.valueOf(period) }.getOrDefault(ActionPeriod.MORNING),
        priority = runCatching { ActionPriority.valueOf(priority) }.getOrDefault(ActionPriority.MEDIUM),
        category = runCatching { ActionCategory.valueOf(category) }.getOrDefault(ActionCategory.CHECK),
        title = title,
        reason = reason,
        timeWindow = timeWindow,
        isCompleted = isCompleted,
        completedAt = completedAt
    )

    private fun CommuteLogEntity.toDomain(): CommuteLogItem = CommuteLogItem(
        id = id,
        dateKey = dateKey,
        chosenMode = runCatching { CommuteMode.valueOf(chosenMode) }.getOrDefault(CommuteMode.PUBLIC_TRANSIT),
        baselineMode = runCatching { CommuteMode.valueOf(baselineMode) }.getOrDefault(CommuteMode.CAR),
        distanceKm = distanceKm,
        estimatedCo2SavedKg = estimatedCo2SavedKg,
        note = note,
        createdAt = createdAt
    )

    private fun AlertPreferences.toEntity(): AlertPreferenceEntity = AlertPreferenceEntity(
        id = 1,
        aqiAlertsEnabled = aqiAlertsEnabled,
        aqiThreshold = aqiThreshold,
        dailyCheckReminderEnabled = dailyCheckReminderEnabled,
        outdoorWarningEnabled = outdoorWarningEnabled,
        lastNotifiedAqi = lastNotifiedAqi,
        lastNotifiedAt = lastNotifiedAt
    )

    private fun AlertPreferenceEntity.toDomain(): AlertPreferences = AlertPreferences(
        aqiAlertsEnabled = aqiAlertsEnabled,
        aqiThreshold = aqiThreshold,
        dailyCheckReminderEnabled = dailyCheckReminderEnabled,
        outdoorWarningEnabled = outdoorWarningEnabled,
        lastNotifiedAqi = lastNotifiedAqi,
        lastNotifiedAt = lastNotifiedAt
    )
}
