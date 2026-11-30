package com.example

import com.example.data.model.ActionPeriod
import com.example.data.model.ActionPriority
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AqiCategory
import com.example.data.model.CityOption
import com.example.data.model.CommuteMode
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.domain.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private val bharuchCity = CityOption("Bharuch", "Gujarat", "India", 21.7051, 72.9959)
    private val defaultProfile = FamilyProfile()

    @Test
    fun indoorAssessment_highOutdoorAqi_neverRecommendsOpeningWindows() {
        val highAqiSnapshot = AirQualitySnapshot(
            mode = DataSourceMode.LIVE,
            city = bharuchCity,
            usAqi = 165,
            europeanAqi = 80,
            pollutants = emptyList(),
            weather = null,
            hourlyTrend = emptyList(),
            sourceName = "Open-Meteo",
            apiTimestamp = "2026-11-29 08:00",
            fetchedAtMillis = 0L
        )
        val assessment = RecommendationEngine.buildIndoorAssessment(defaultProfile, highAqiSnapshot)
        assertFalse(assessment.shouldOpenWindows)
        assertTrue(assessment.ventilationVerdict.contains("Do NOT open", ignoreCase = true))
        assertTrue(assessment.roomByRoomTips.size >= 4)
    }

    @Test
    fun indoorAssessment_unavailableData_doesNotAutoRecommendOpeningWindows() {
        val unavailableSnapshot = AirQualitySnapshot(
            mode = DataSourceMode.UNAVAILABLE,
            city = bharuchCity,
            usAqi = null,
            europeanAqi = null,
            pollutants = emptyList(),
            weather = null,
            hourlyTrend = emptyList(),
            sourceName = "Open-Meteo (Unreachable)",
            apiTimestamp = "Unavailable",
            fetchedAtMillis = 0L,
            errorMessage = "Offline"
        )
        val assessment = RecommendationEngine.buildIndoorAssessment(defaultProfile, unavailableSnapshot)
        assertFalse(assessment.shouldOpenWindows)
        assertTrue(assessment.ventilationVerdict.contains("unavailable", ignoreCase = true))
    }

    @Test
    fun indoorAssessment_goodOutdoorAqi_allowsVentilation() {
        val goodAqiSnapshot = AirQualitySnapshot(
            mode = DataSourceMode.LIVE,
            city = bharuchCity,
            usAqi = 34,
            europeanAqi = 18,
            pollutants = emptyList(),
            weather = null,
            hourlyTrend = emptyList(),
            sourceName = "Open-Meteo",
            apiTimestamp = "2026-11-29 08:00",
            fetchedAtMillis = 0L
        )
        val assessment = RecommendationEngine.buildIndoorAssessment(defaultProfile, goodAqiSnapshot)
        assertTrue(assessment.shouldOpenWindows)
    }

    @Test
    fun dailyActionPlan_coversAllFourDayPeriodsAndPrioritizesHighAqi() {
        val demoHighSnapshot = AirQualitySnapshot(
            mode = DataSourceMode.DEMO,
            city = bharuchCity,
            usAqi = 158,
            europeanAqi = 78,
            pollutants = emptyList(),
            weather = null,
            hourlyTrend = emptyList(),
            sourceName = "Simulated Demo",
            apiTimestamp = "Demo",
            fetchedAtMillis = 0L
        )
        val plan = RecommendationEngine.generateDailyActionPlan("2026-11-29", defaultProfile, demoHighSnapshot)
        val periods = plan.map { it.period }.toSet()
        assertEquals(ActionPeriod.entries.toSet(), periods)
        assertTrue(plan.any { it.priority == ActionPriority.HIGH })
        assertTrue(plan.all { it.reason.isNotBlank() && it.title.isNotBlank() })
        assertTrue(plan.any { it.reason.contains("Demo AQI 158") })
    }

    @Test
    fun commuteAnalyzer_evaluatesAllFiveTransportModesAndAccurateCo2Delta() {
        val carProfile = defaultProfile.copy(
            primaryCommuteMode = CommuteMode.CAR,
            commuteDistanceKm = 10.0
        )
        val analysis = RecommendationEngine.analyzeCommuteOptions(carProfile, null)
        assertEquals(CommuteMode.entries.size, analysis.size)
        assertEquals(1, analysis.count { it.isCurrentMode })
        assertTrue(analysis.all { it.estimatedTripMinutes >= 3 && it.estimatedTailpipeCo2Kg >= 0.0 })

        val walking = analysis.first { it.mode == CommuteMode.WALKING }
        assertEquals(0.0, walking.estimatedTailpipeCo2Kg, 0.001)
        assertEquals(1.92, walking.co2DeltaVsCurrentKg, 0.01)
    }

    @Test
    fun aqiCategory_mapsEpaBoundariesAccurately() {
        assertEquals(AqiCategory.GOOD, AqiCategory.fromUsAqi(50))
        assertEquals(AqiCategory.MODERATE, AqiCategory.fromUsAqi(51))
        assertEquals(AqiCategory.UNHEALTHY_SENSITIVE, AqiCategory.fromUsAqi(101))
        assertEquals(AqiCategory.UNHEALTHY, AqiCategory.fromUsAqi(151))
        assertEquals(AqiCategory.VERY_UNHEALTHY, AqiCategory.fromUsAqi(201))
        assertEquals(AqiCategory.HAZARDOUS, AqiCategory.fromUsAqi(301))
        assertEquals(AqiCategory.UNKNOWN, AqiCategory.fromUsAqi(null))
    }
}
