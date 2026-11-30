package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_profile")
data class FamilyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val cityName: String,
    val adminArea: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val familySize: Int,
    val membersSerialized: String,
    val morningCommuteTime: String,
    val workSchoolHours: String,
    val outdoorActivityTime: String,
    val outdoorActivityType: String,
    val primaryCommuteMode: String,
    val commuteDistanceKm: Double,
    val ventilationType: String,
    val hasAirPurifier: Boolean,
    val purifierRoomCount: Int,
    val cookingVentilation: String,
    val indoorTriggersSerialized: String,
    val onboardingCompleted: Boolean,
    val localStorageConsent: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_actions")
data class DailyActionEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val period: String,
    val priority: String,
    val category: String,
    val title: String,
    val reason: String,
    val timeWindow: String,
    val isCompleted: Boolean,
    val completedAt: Long?
)

@Entity(tableName = "commute_logs")
data class CommuteLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val chosenMode: String,
    val baselineMode: String,
    val distanceKm: Double,
    val estimatedCo2SavedKg: Double,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_preferences")
data class AlertPreferenceEntity(
    @PrimaryKey val id: Int = 1,
    val aqiAlertsEnabled: Boolean,
    val aqiThreshold: Int,
    val dailyCheckReminderEnabled: Boolean,
    val outdoorWarningEnabled: Boolean,
    val lastNotifiedAqi: Int,
    val lastNotifiedAt: Long
)
