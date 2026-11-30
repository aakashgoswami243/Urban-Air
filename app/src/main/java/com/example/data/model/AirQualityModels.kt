package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiGoodBg
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiHazardousBg
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiModerateBg
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiSensitiveBg
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiUnhealthyBg
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.AqiVeryUnhealthyBg
import com.example.ui.theme.StatusUnavailable
import com.example.ui.theme.StatusUnavailableBg

enum class DataSourceMode {
    LIVE,
    DEMO,
    UNAVAILABLE
}

enum class AqiCategory(
    val label: String,
    val shortLabel: String,
    val rangeText: String,
    val color: Color,
    val containerColor: Color,
    val summary: String,
    val generalPrecautions: List<String>
) {
    GOOD(
        label = "Good",
        shortLabel = "Good",
        rangeText = "0–50",
        color = AqiGood,
        containerColor = AqiGoodBg,
        summary = "Air quality is satisfactory with low air pollution risk for most outdoor routines.",
        generalPrecautions = listOf(
            "Favorable window for children's outdoor play, walking, and cycling.",
            "Natural cross-ventilation can refresh indoor air efficiently.",
            "Continue routine kitchen exhaust and dust control indoors."
        )
    ),
    MODERATE(
        label = "Moderate",
        shortLabel = "Moderate",
        rangeText = "51–100",
        color = AqiModerate,
        containerColor = AqiModerateBg,
        summary = "Acceptable air quality overall, though unusually sensitive individuals may prefer lighter outdoor exertion.",
        generalPrecautions = listOf(
            "Schedule high-intensity exercise during cleaner morning or breezy windows when forecast supports it.",
            "Prefer low-traffic neighborhood routes away from heavy diesel corridors.",
            "Ventilate indoors briefly during cleaner hours rather than peak traffic periods."
        )
    ),
    UNHEALTHY_SENSITIVE(
        label = "Unhealthy for Sensitive Groups",
        shortLabel = "Sensitive",
        rangeText = "101–150",
        color = AqiSensitive,
        containerColor = AqiSensitiveBg,
        summary = "Children, older adults, and active outdoor commuters may experience increased exposure.",
        generalPrecautions = listOf(
            "Shorten prolonged vigorous outdoor play for children or move active sessions indoors.",
            "Keep street-facing windows closed during peak traffic; run a HEPA air purifier if available.",
            "Consider lower-exposure commute options instead of open two-wheelers on congested arterials."
        )
    ),
    UNHEALTHY(
        label = "Unhealthy",
        shortLabel = "Unhealthy",
        rangeText = "151–200",
        color = AqiUnhealthy,
        containerColor = AqiUnhealthyBg,
        summary = "Everyone may experience elevated pollution exposure outdoors; sensitive groups should limit outdoor time.",
        generalPrecautions = listOf(
            "Move evening exercise and children's play indoors; avoid outdoor workouts near roadways.",
            "Keep exterior windows and doors closed; operate air filtration on medium-high if available.",
            "Use a well-fitting N95/KF94 particulate mask if open-air commuting is unavoidable."
        )
    ),
    VERY_UNHEALTHY(
        label = "Very Unhealthy",
        shortLabel = "Very Poor",
        rangeText = "201–300",
        color = AqiVeryUnhealthy,
        containerColor = AqiVeryUnhealthyBg,
        summary = "Elevated air pollution alert. Minimize non-essential outdoor exposure for all family members.",
        generalPrecautions = listOf(
            "Avoid outdoor physical exertion and keep children's activities indoors.",
            "Seal drafts, avoid indoor incense/smoke/frying without exhaust, and run HEPA filtration continuously.",
            "Consolidate essential trips and prefer enclosed transit or N95/KF94 filtration outdoors."
        )
    ),
    HAZARDOUS(
        label = "Hazardous",
        shortLabel = "Hazardous",
        rangeText = "301+",
        color = AqiHazardous,
        containerColor = AqiHazardousBg,
        summary = "Severe air pollution conditions. Follow official local air advisories and remain indoors.",
        generalPrecautions = listOf(
            "Remain indoors with windows closed and create a designated clean-air room if possible.",
            "Avoid all outdoor exercise and non-essential travel.",
            "Check official municipal and public health advisories regularly."
        )
    ),
    UNKNOWN(
        label = "Unavailable",
        shortLabel = "No Data",
        rangeText = "--",
        color = StatusUnavailable,
        containerColor = StatusUnavailableBg,
        summary = "Live air quality measurements could not be retrieved right now.",
        generalPrecautions = listOf(
            "Check local environmental agency monitors before vigorous outdoor exercise.",
            "Use kitchen exhaust during cooking and avoid indoor smoke sources.",
            "Retry live refresh or inspect Demo Mode to preview how alerts respond."
        )
    );

    companion object {
        fun fromUsAqi(aqi: Int?): AqiCategory = when {
            aqi == null -> UNKNOWN
            aqi <= 50 -> GOOD
            aqi <= 100 -> MODERATE
            aqi <= 150 -> UNHEALTHY_SENSITIVE
            aqi <= 200 -> UNHEALTHY
            aqi <= 300 -> VERY_UNHEALTHY
            else -> HAZARDOUS
        }
    }
}

data class PollutantReading(
    val code: String,
    val name: String,
    val value: Double,
    val unit: String,
    val guidanceRatio: Float, // 0f..1f visual ratio against reference 24h/short-term threshold
    val statusLabel: String,
    val description: String
)

data class HourlyAqiPoint(
    val isoTime: String,
    val hourLabel: String,
    val usAqi: Int,
    val pm25: Double?,
    val isForecast: Boolean
)

data class WeatherSnapshot(
    val temperatureC: Double?,
    val apparentTemperatureC: Double?,
    val humidityPercent: Int?,
    val windSpeedKmh: Double?,
    val weatherCode: Int?,
    val conditionLabel: String
)

data class CityOption(
    val name: String,
    val adminArea: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOf(name, adminArea, country)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
}

data class AirQualitySnapshot(
    val mode: DataSourceMode,
    val city: CityOption,
    val usAqi: Int?,
    val europeanAqi: Int?,
    val pollutants: List<PollutantReading>,
    val weather: WeatherSnapshot?,
    val hourlyTrend: List<HourlyAqiPoint>,
    val sourceName: String,
    val apiTimestamp: String,
    val fetchedAtMillis: Long,
    val errorMessage: String? = null
) {
    val category: AqiCategory
        get() = if (mode == DataSourceMode.UNAVAILABLE) AqiCategory.UNKNOWN else AqiCategory.fromUsAqi(usAqi)

    val cleanestForecastWindow: HourlyAqiPoint?
        get() = hourlyTrend.filter { it.isForecast }.minByOrNull { it.usAqi }

    val peakForecastWindow: HourlyAqiPoint?
        get() = hourlyTrend.filter { it.isForecast }.maxByOrNull { it.usAqi }
}
