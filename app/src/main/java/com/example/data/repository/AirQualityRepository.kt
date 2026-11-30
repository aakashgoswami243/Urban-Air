package com.example.data.repository

import android.util.Log
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.CityOption
import com.example.data.model.DataSourceMode
import com.example.data.model.HourlyAqiPoint
import com.example.data.model.PollutantReading
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.CurrentAirQualityDto
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.OpenMeteoNetwork
import com.example.data.remote.OpenMeteoWeatherApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

private const val TAG = "AirQualityRepository"

class AirQualityRepository(
    private val airQualityApi: OpenMeteoAirQualityApi = OpenMeteoNetwork.airQualityApi,
    private val weatherApi: OpenMeteoWeatherApi = OpenMeteoNetwork.weatherApi,
    private val geocodingApi: OpenMeteoGeocodingApi = OpenMeteoNetwork.geocodingApi
) {
    val featuredCities: List<CityOption> = listOf(
        CityOption("Bharuch", "Gujarat", "India", 21.7051, 72.9959),
        CityOption("New Delhi", "Delhi", "India", 28.6139, 77.2090),
        CityOption("Mumbai", "Maharashtra", "India", 19.0760, 72.8777),
        CityOption("Bengaluru", "Karnataka", "India", 12.9716, 77.5946),
        CityOption("London", "England", "United Kingdom", 51.5072, -0.1276),
        CityOption("San Francisco", "California", "United States", 37.7749, -122.4194),
        CityOption("Tokyo", "Tokyo", "Japan", 35.6762, 139.6503)
    )

    suspend fun searchCities(rawQuery: String): Result<List<CityOption>> {
        val query = rawQuery.trim().take(80)
        if (query.length < 2) return Result.success(emptyList())
        return try {
            val response = geocodingApi.searchCity(query = query)
            val mapped = response.results.orEmpty().mapNotNull { dto ->
                val name = dto.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lat = dto.latitude ?: return@mapNotNull null
                val lon = dto.longitude ?: return@mapNotNull null
                CityOption(
                    name = name,
                    adminArea = dto.admin1.orEmpty(),
                    country = dto.country.orEmpty(),
                    latitude = lat,
                    longitude = lon
                )
            }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "City geocoding search failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchLiveAirQuality(city: CityOption): AirQualitySnapshot {
        val nowMillis = System.currentTimeMillis()
        return try {
            coroutineScope {
                val aqDeferred = async {
                    airQualityApi.getAirQuality(
                        latitude = city.latitude,
                        longitude = city.longitude
                    )
                }
                val weatherDeferred = async {
                    runCatching {
                        weatherApi.getCurrentWeather(
                            latitude = city.latitude,
                            longitude = city.longitude
                        )
                    }.getOrNull()
                }

                val aqResponse = aqDeferred.await()
                val weatherResponse = weatherDeferred.await()
                val current = aqResponse.current

                if (current == null || current.usAqi == null) {
                    return@coroutineScope unavailableSnapshot(
                        city = city,
                        reason = "Live air quality API returned no AQI measurement for ${city.displayLabel}."
                    )
                }

                val pollutants = buildPollutantReadings(current)
                val currentIso = current.time.orEmpty()
                val hourlyTimes = aqResponse.hourly?.time.orEmpty()
                val hourlyAqis = aqResponse.hourly?.usAqi.orEmpty()
                val hourlyPm25 = aqResponse.hourly?.pm25.orEmpty()

                val trendPoints = hourlyTimes.indices.mapNotNull { idx ->
                    val iso = hourlyTimes[idx]
                    val aqi = hourlyAqis.getOrNull(idx) ?: return@mapNotNull null
                    val pm = hourlyPm25.getOrNull(idx)
                    val isForecast = currentIso.isNotBlank() && iso > currentIso
                    HourlyAqiPoint(
                        isoTime = iso,
                        hourLabel = formatHourFromIso(iso),
                        usAqi = aqi,
                        pm25 = pm,
                        isForecast = isForecast
                    )
                }

                val weather = weatherResponse?.current?.let { w ->
                    WeatherSnapshot(
                        temperatureC = w.temperature2m,
                        apparentTemperatureC = w.apparentTemperature,
                        humidityPercent = w.relativeHumidity2m,
                        windSpeedKmh = w.windSpeed10m,
                        weatherCode = w.weatherCode,
                        conditionLabel = mapWmoWeatherCode(w.weatherCode)
                    )
                }

                AirQualitySnapshot(
                    mode = DataSourceMode.LIVE,
                    city = city,
                    usAqi = current.usAqi,
                    europeanAqi = current.europeanAqi,
                    pollutants = pollutants,
                    weather = weather,
                    hourlyTrend = trendPoints,
                    sourceName = "Open-Meteo Air Quality & Weather (CAMS / NOAA)",
                    apiTimestamp = formatApiTimestamp(currentIso),
                    fetchedAtMillis = nowMillis,
                    errorMessage = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live AQI fetch failed for ${city.displayLabel}", e)
            unavailableSnapshot(
                city = city,
                reason = "Unable to reach Open-Meteo live AQI service (${e.localizedMessage ?: "network error"})."
            )
        }
    }

    fun buildDemoSnapshot(city: CityOption): AirQualitySnapshot {
        val nowMillis = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        val simulatedPoints = listOf(
            HourlyAqiPoint("00", "06h", 142, 54.0, false),
            HourlyAqiPoint("01", "08h", 158, 66.2, false),
            HourlyAqiPoint("02", "10h", 146, 56.5, false),
            HourlyAqiPoint("03", "12h", 122, 44.1, false),
            HourlyAqiPoint("04", "14h", 114, 40.3, true),
            HourlyAqiPoint("05", "16h", 118, 42.5, true),
            HourlyAqiPoint("06", "18h", 164, 71.8, true),
            HourlyAqiPoint("07", "20h", 172, 78.0, true),
            HourlyAqiPoint("08", "22h", 154, 62.4, true),
            HourlyAqiPoint("09", "00h", 136, 50.2, true),
            HourlyAqiPoint("10", "04h", 126, 45.8, true),
            HourlyAqiPoint("11", "07h", 110, 39.0, true)
        )
        val demoCurrent = CurrentAirQualityDto(
            time = "Simulated Demo",
            usAqi = 158,
            europeanAqi = 78,
            pm25 = 66.2,
            pm10 = 114.5,
            carbonMonoxide = 780.0,
            nitrogenDioxide = 44.8,
            sulphurDioxide = 18.4,
            ozone = 68.0
        )
        return AirQualitySnapshot(
            mode = DataSourceMode.DEMO,
            city = city,
            usAqi = demoCurrent.usAqi,
            europeanAqi = demoCurrent.europeanAqi,
            pollutants = buildPollutantReadings(demoCurrent),
            weather = WeatherSnapshot(
                temperatureC = 31.4,
                apparentTemperatureC = 33.0,
                humidityPercent = 52,
                windSpeedKmh = 9.2,
                weatherCode = 2,
                conditionLabel = "Partly Cloudy (Demo)"
            ),
            hourlyTrend = simulatedPoints,
            sourceName = "Simulated High-Pollution Scenario (Demo Mode — Not Live)",
            apiTimestamp = "Demo sample • ${timeFmt.format(Date(nowMillis))}",
            fetchedAtMillis = nowMillis,
            errorMessage = null
        )
    }

    fun unavailableSnapshot(city: CityOption, reason: String): AirQualitySnapshot {
        return AirQualitySnapshot(
            mode = DataSourceMode.UNAVAILABLE,
            city = city,
            usAqi = null,
            europeanAqi = null,
            pollutants = emptyList(),
            weather = null,
            hourlyTrend = emptyList(),
            sourceName = "Open-Meteo Air Quality API (Unreachable)",
            apiTimestamp = "Unavailable",
            fetchedAtMillis = System.currentTimeMillis(),
            errorMessage = reason
        )
    }

    private fun buildPollutantReadings(dto: CurrentAirQualityDto): List<PollutantReading> {
        val list = mutableListOf<PollutantReading>()
        dto.pm25?.let { v ->
            list.add(
                PollutantReading(
                    code = "PM2.5",
                    name = "Fine Particulate Matter",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 75.0).toFloat()),
                    statusLabel = when {
                        v <= 12.0 -> "Low"
                        v <= 35.4 -> "Moderate"
                        v <= 55.4 -> "Elevated"
                        else -> "High"
                    },
                    description = "Microscopic particles from traffic, combustion, and industrial plumes that travel deep indoors."
                )
            )
        }
        dto.pm10?.let { v ->
            list.add(
                PollutantReading(
                    code = "PM10",
                    name = "Coarse Dust & Particles",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 150.0).toFloat()),
                    statusLabel = when {
                        v <= 54.0 -> "Low"
                        v <= 154.0 -> "Moderate"
                        else -> "High"
                    },
                    description = "Road dust, construction debris, and airborne pollen."
                )
            )
        }
        dto.nitrogenDioxide?.let { v ->
            list.add(
                PollutantReading(
                    code = "NO₂",
                    name = "Nitrogen Dioxide",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 100.0).toFloat()),
                    statusLabel = when {
                        v <= 25.0 -> "Low"
                        v <= 60.0 -> "Moderate"
                        else -> "High"
                    },
                    description = "Traffic-related gas concentrated along congested urban roads and intersections."
                )
            )
        }
        dto.ozone?.let { v ->
            list.add(
                PollutantReading(
                    code = "O₃",
                    name = "Ground-Level Ozone",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 160.0).toFloat()),
                    statusLabel = when {
                        v <= 100.0 -> "Low"
                        v <= 140.0 -> "Moderate"
                        else -> "High"
                    },
                    description = "Forms in sunlight from urban emissions; often peaks during warm afternoons."
                )
            )
        }
        dto.carbonMonoxide?.let { v ->
            list.add(
                PollutantReading(
                    code = "CO",
                    name = "Carbon Monoxide",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 4000.0).toFloat()),
                    statusLabel = when {
                        v <= 1000.0 -> "Low"
                        v <= 4000.0 -> "Moderate"
                        else -> "Elevated"
                    },
                    description = "Incomplete combustion gas from idling engines and unvented indoor burners."
                )
            )
        }
        dto.sulphurDioxide?.let { v ->
            list.add(
                PollutantReading(
                    code = "SO₂",
                    name = "Sulphur Dioxide",
                    value = v,
                    unit = "µg/m³",
                    guidanceRatio = min(1f, (v / 80.0).toFloat()),
                    statusLabel = when {
                        v <= 20.0 -> "Low"
                        v <= 50.0 -> "Moderate"
                        else -> "Elevated"
                    },
                    description = "Gas associated with power generation, shipping, and industrial fuel use."
                )
            )
        }
        return list
    }

    private fun formatHourFromIso(iso: String): String {
        val tIndex = iso.indexOf('T')
        if (tIndex == -1 || iso.length < tIndex + 3) return iso.takeLast(5)
        return iso.substring(tIndex + 1, tIndex + 3) + "h"
    }

    private fun formatApiTimestamp(iso: String): String {
        if (iso.isBlank()) return "Unknown"
        return iso.replace('T', ' ')
    }

    private fun mapWmoWeatherCode(code: Int?): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Haze / Fog"
        51, 53, 55, 56, 57 -> "Light Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Ambient Conditions"
    }
}
