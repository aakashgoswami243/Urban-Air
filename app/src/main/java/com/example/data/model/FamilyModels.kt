package com.example.data.model

enum class AgeGroup(val label: String, val note: String) {
    CHILD("Child (0–12)", "Developing lungs; higher breathing rate during active play"),
    TEEN("Teen (13–17)", "School commutes and afternoon outdoor sports"),
    ADULT("Adult (18–64)", "Daily work commute and household routines"),
    OLDER_ADULT("Older Adult (65+)", "Benefits from cleaner morning windows and calm indoor air")
}

data class FamilyMember(
    val id: String,
    val name: String,
    val ageGroup: AgeGroup,
    val primaryActivity: String
)

enum class CommuteMode(
    val label: String,
    val tailpipeCo2KgPerKm: Double, // Representative passenger-km direct exhaust emission estimate
    val exposureFactor: String
) {
    WALKING("Walking", 0.0, "High breathing rate near traffic; lower on side streets & parks"),
    CYCLING("Cycling", 0.0, "Elevated breathing rate; strongly improves on low-traffic paths"),
    MOTORCYCLE("Motorcycle / Scooter", 0.095, "High direct roadway exhaust exposure in stop-and-go traffic"),
    CAR("Personal Car", 0.192, "Cabin filtration varies; recirculation helps in dense traffic"),
    PUBLIC_TRANSIT("Public Transit", 0.055, "Lower per-passenger emissions; exposure depends on wait area & AC")
}

enum class VentilationType(val label: String) {
    NATURAL_WINDOWS("Natural Window Ventilation"),
    AC_RECIRCULATING("Air Conditioning (Recirculating)"),
    MECHANICAL_FILTERED("Filtered Mechanical Ventilation"),
    MIXED("Mixed Windows + Fans / AC")
}

enum class CookingVentilation(val label: String) {
    DUCTED_EXHAUST_HOOD("Ducted Chimney / Exhaust Hood"),
    EXHAUST_FAN("Kitchen Exhaust Fan"),
    WINDOW_ONLY("Open Window Only"),
    LIMITED("Limited Kitchen Ventilation")
}

enum class IndoorTrigger(val label: String) {
    COOKING_SMOKE("High-heat cooking / frying"),
    ROAD_DUST("Street dust / nearby construction"),
    CLEANING_SPRAYS("Scented cleaners / aerosols"),
    INCENSE_CANDLES("Incense / candles / coils"),
    INDOOR_SMOKING("Indoor tobacco / smoke"),
    PET_DANDER("Pet dander / soft furnishings")
}

enum class ActionPeriod(val label: String, val timeHint: String) {
    MORNING("Morning", "6:30 – 11:30 AM"),
    AFTERNOON("Afternoon", "12:00 – 4:30 PM"),
    EVENING("Evening", "5:00 – 8:30 PM"),
    NIGHT("Night", "9:00 PM – Bedtime")
}

enum class ActionPriority(val label: String) {
    HIGH("High Priority"),
    MEDIUM("Recommended"),
    LOW("Good Habit")
}

enum class ActionCategory(val label: String) {
    CHECK("AQI Check"),
    OUTDOOR("Outdoor Activity"),
    COMMUTE("Commute"),
    INDOOR("Indoor Air")
}

data class FamilyProfile(
    val cityName: String = "Bharuch",
    val adminArea: String = "Gujarat",
    val country: String = "India",
    val latitude: Double = 21.7051,
    val longitude: Double = 72.9959,
    val familySize: Int = 3,
    val members: List<FamilyMember> = listOf(
        FamilyMember("m1", "Parent 1", AgeGroup.ADULT, "Work commute"),
        FamilyMember("m2", "Parent 2", AgeGroup.ADULT, "School drop-off & errands"),
        FamilyMember("m3", "Child", AgeGroup.CHILD, "Morning school & evening park play")
    ),
    val morningCommuteTime: String = "07:45 AM",
    val workSchoolHours: String = "08:00 AM – 04:30 PM",
    val outdoorActivityTime: String = "06:00 PM",
    val outdoorActivityType: String = "Evening park walk & play",
    val primaryCommuteMode: CommuteMode = CommuteMode.MOTORCYCLE,
    val commuteDistanceKm: Double = 8.0,
    val ventilationType: VentilationType = VentilationType.MIXED,
    val hasAirPurifier: Boolean = false,
    val purifierRoomCount: Int = 0,
    val cookingVentilation: CookingVentilation = CookingVentilation.EXHAUST_FAN,
    val indoorTriggers: Set<IndoorTrigger> = setOf(
        IndoorTrigger.COOKING_SMOKE,
        IndoorTrigger.ROAD_DUST
    ),
    val onboardingCompleted: Boolean = false,
    val localStorageConsent: Boolean = true
) {
    fun toCityOption(): CityOption = CityOption(
        name = cityName,
        adminArea = adminArea,
        country = country,
        latitude = latitude,
        longitude = longitude
    )
}

data class DailyActionItem(
    val id: String,
    val dateKey: String,
    val period: ActionPeriod,
    val priority: ActionPriority,
    val category: ActionCategory,
    val title: String,
    val reason: String,
    val timeWindow: String,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null
)

data class CommuteLogItem(
    val id: Long = 0,
    val dateKey: String,
    val chosenMode: CommuteMode,
    val baselineMode: CommuteMode,
    val distanceKm: Double,
    val estimatedCo2SavedKg: Double,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AlertPreferences(
    val aqiAlertsEnabled: Boolean = true,
    val aqiThreshold: Int = 101,
    val dailyCheckReminderEnabled: Boolean = true,
    val outdoorWarningEnabled: Boolean = true,
    val lastNotifiedAqi: Int = -1,
    val lastNotifiedAt: Long = 0L
)

data class CommuteOptionAnalysis(
    val mode: CommuteMode,
    val isCurrentMode: Boolean,
    val estimatedTripMinutes: Int,
    val estimatedTailpipeCo2Kg: Double,
    val co2DeltaVsCurrentKg: Double,
    val exposureContext: String,
    val practicalAdvice: String,
    val tradeOffNote: String
)

data class IndoorRoomTip(
    val roomName: String,
    val actionTitle: String,
    val detail: String,
    val priority: ActionPriority
)

data class IndoorAirAssessment(
    val ventilationVerdict: String,
    val shouldOpenWindows: Boolean,
    val indoorVsOutdoorExplanation: String,
    val purifierGuidance: String,
    val sourceReductionTips: List<String>,
    val roomByRoomTips: List<IndoorRoomTip>
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)
