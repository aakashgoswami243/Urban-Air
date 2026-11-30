package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Geocoder
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AirQualityAiService
import com.example.data.local.AppDatabase
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AlertPreferences
import com.example.data.model.ChatMessage
import com.example.data.model.CityOption
import com.example.data.model.CommuteLogItem
import com.example.data.model.CommuteMode
import com.example.data.model.DailyActionItem
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.data.repository.AirQualityRepository
import com.example.data.repository.FamilyRepository
import com.example.domain.RecommendationEngine
import com.example.notifications.AirQualityNotifier
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

private const val TAG = "UrbanAirViewModel"
private const val CHAT_COOLDOWN_MS = 1500L

sealed interface DailyBriefUiState {
    data object Idle : DailyBriefUiState
    data object Loading : DailyBriefUiState
    data class Success(val text: String) : DailyBriefUiState
    data class Error(val message: String) : DailyBriefUiState
}

class UrbanAirViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val familyRepository = FamilyRepository(
        profileDao = database.familyProfileDao(),
        dailyActionDao = database.dailyActionDao(),
        commuteLogDao = database.commuteLogDao(),
        alertPreferenceDao = database.alertPreferenceDao()
    )
    private val airQualityRepository = AirQualityRepository()
    private val aiService = AirQualityAiService()
    private val notifier = AirQualityNotifier(application)

    val featuredCities: List<CityOption> = airQualityRepository.featuredCities

    private val _isProfileLoaded = MutableStateFlow(false)
    val isProfileLoaded: StateFlow<Boolean> = _isProfileLoaded.asStateFlow()

    private val _profile = MutableStateFlow(FamilyProfile())
    val profile: StateFlow<FamilyProfile> = _profile.asStateFlow()

    val todayActions: StateFlow<List<DailyActionItem>> =
        familyRepository.observeActionsForDate(familyRepository.todayDateKey())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActions: StateFlow<List<DailyActionItem>> =
        familyRepository.recentActionsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commuteLogs: StateFlow<List<CommuteLogItem>> =
        familyRepository.commuteLogsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertPreferences: StateFlow<AlertPreferences> =
        familyRepository.alertPreferencesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AlertPreferences())

    private val _airQuality = MutableStateFlow<AirQualitySnapshot?>(null)
    val airQuality: StateFlow<AirQualitySnapshot?> = _airQuality.asStateFlow()

    private val _isLoadingAqi = MutableStateFlow(false)
    val isLoadingAqi: StateFlow<Boolean> = _isLoadingAqi.asStateFlow()

    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<CityOption>>(emptyList())
    val citySearchResults: StateFlow<List<CityOption>> = _citySearchResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    private val _citySearchError = MutableStateFlow<String?>(null)
    val citySearchError: StateFlow<String?> = _citySearchError.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiStreaming = MutableStateFlow(false)
    val isAiStreaming: StateFlow<Boolean> = _isAiStreaming.asStateFlow()

    private val _dailyBriefState = MutableStateFlow<DailyBriefUiState>(DailyBriefUiState.Idle)
    val dailyBriefState: StateFlow<DailyBriefUiState> = _dailyBriefState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var citySearchJob: Job? = null
    private var lastChatSentAt = 0L
    private var lastFetchedCityKey: String? = null

    init {
        viewModelScope.launch {
            familyRepository.profileFlow.collectLatest { loaded ->
                _profile.value = loaded
                _isProfileLoaded.value = true
                val cityKey = "${loaded.cityName}_${loaded.latitude}_${loaded.longitude}"
                if (lastFetchedCityKey != cityKey) {
                    lastFetchedCityKey = cityKey
                    refreshAirQualityInternal(loaded, _isDemoMode.value)
                } else {
                    syncDailyPlan(loaded, _airQuality.value)
                }
            }
        }
    }

    fun refreshAirQuality() {
        viewModelScope.launch {
            refreshAirQualityInternal(_profile.value, _isDemoMode.value)
        }
    }

    fun setDemoMode(enabled: Boolean) {
        _isDemoMode.value = enabled
        viewModelScope.launch {
            refreshAirQualityInternal(_profile.value, enabled)
            _snackbarMessage.value = if (enabled) {
                "Demo Mode enabled — showing simulated high-AQI scenario (not live)."
            } else {
                "Switched back to Live Data from Open-Meteo."
            }
        }
    }

    private suspend fun refreshAirQualityInternal(profile: FamilyProfile, demoMode: Boolean) {
        _isLoadingAqi.value = true
        val city = profile.toCityOption()
        val snapshot = if (demoMode) {
            airQualityRepository.buildDemoSnapshot(city)
        } else {
            airQualityRepository.fetchLiveAirQuality(city)
        }
        _airQuality.value = snapshot
        _isLoadingAqi.value = false
        syncDailyPlan(profile, snapshot)
        evaluateLocalAlert(snapshot)
    }

    private suspend fun syncDailyPlan(profile: FamilyProfile, snapshot: AirQualitySnapshot?) {
        val dateKey = familyRepository.todayDateKey()
        val generated = RecommendationEngine.generateDailyActionPlan(dateKey, profile, snapshot)
        familyRepository.syncDailyActions(dateKey, generated)
    }

    private suspend fun evaluateLocalAlert(snapshot: AirQualitySnapshot) {
        if (snapshot.mode != DataSourceMode.LIVE) return
        val aqi = snapshot.usAqi ?: return
        val prefs = alertPreferences.value
        if (!prefs.aqiAlertsEnabled) return
        val now = System.currentTimeMillis()
        val sixHoursMs = 6 * 60 * 60 * 1000L
        val crossedThreshold = aqi >= prefs.aqiThreshold
        val significantJump = prefs.lastNotifiedAqi in 1..499 && (aqi - prefs.lastNotifiedAqi) >= 30
        val cooldownPassed = (now - prefs.lastNotifiedAt) > sixHoursMs

        if ((crossedThreshold && cooldownPassed) || significantJump) {
            val sent = notifier.sendAqiAlert(
                cityName = snapshot.city.name,
                aqi = aqi,
                categoryLabel = snapshot.category.label,
                advice = snapshot.category.generalPrecautions.firstOrNull().orEmpty()
            )
            if (sent) {
                familyRepository.saveAlertPreferences(
                    prefs.copy(lastNotifiedAqi = aqi, lastNotifiedAt = now)
                )
            }
        }
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _citySearchResults.value = emptyList()
            _citySearchError.value = null
            _isSearchingCity.value = false
            return
        }
        citySearchJob = viewModelScope.launch {
            delay(320)
            _isSearchingCity.value = true
            _citySearchError.value = null
            val result = airQualityRepository.searchCities(trimmed)
            _isSearchingCity.value = false
            result.onSuccess { cities ->
                _citySearchResults.value = cities
                if (cities.isEmpty()) {
                    _citySearchError.value = "No matching cities found for \"$trimmed\"."
                }
            }.onFailure { err ->
                _citySearchResults.value = emptyList()
                _citySearchError.value = "City search unavailable: ${err.localizedMessage ?: "check connection"}"
            }
        }
    }

    fun selectCity(city: CityOption) {
        val updated = _profile.value.copy(
            cityName = city.name,
            adminArea = city.adminArea,
            country = city.country,
            latitude = city.latitude,
            longitude = city.longitude
        )
        saveFamilyProfile(updated, showToast = "Location updated to ${city.displayLabel}")
        _citySearchResults.value = emptyList()
    }

    @SuppressLint("MissingPermission")
    fun detectCurrentCity() {
        val app = getApplication<Application>()
        val client = LocationServices.getFusedLocationProviderClient(app)
        _isSearchingCity.value = true
        _citySearchError.value = null
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    _isSearchingCity.value = false
                    _snackbarMessage.value = "Unable to detect device location right now. Please search your city."
                    return@addOnSuccessListener
                }
                viewModelScope.launch {
                    val city = reverseGeocodeCity(app, location.latitude, location.longitude)
                    _isSearchingCity.value = false
                    selectCity(city)
                }
            }
            .addOnFailureListener { err ->
                Log.e(TAG, "FusedLocation lookup failed", err)
                _isSearchingCity.value = false
                _snackbarMessage.value = "Could not detect location. Use city search instead."
            }
    }

    private suspend fun reverseGeocodeCity(
        app: Application,
        lat: Double,
        lon: Double
    ): CityOption = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(app, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(lat, lon, 1)
            } else {
                geocoder.getFromLocation(lat, lon, 1)
            }
            val first = addresses?.firstOrNull()
            val name = first?.locality ?: first?.subAdminArea ?: first?.adminArea ?: "Current Area"
            CityOption(
                name = name,
                adminArea = first?.adminArea.orEmpty(),
                country = first?.countryName.orEmpty(),
                latitude = lat,
                longitude = lon
            )
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocode fallback to coordinates", e)
            CityOption(
                name = "Current Area",
                adminArea = String.format(Locale.US, "%.2f, %.2f", lat, lon),
                country = "",
                latitude = lat,
                longitude = lon
            )
        }
    }

    fun saveFamilyProfile(updated: FamilyProfile, showToast: String? = null) {
        _profile.value = updated
        viewModelScope.launch {
            familyRepository.saveProfile(updated)
            val cityKey = "${updated.cityName}_${updated.latitude}_${updated.longitude}"
            if (lastFetchedCityKey != cityKey) {
                lastFetchedCityKey = cityKey
                refreshAirQualityInternal(updated, _isDemoMode.value)
            } else {
                syncDailyPlan(updated, _airQuality.value)
            }
            if (showToast != null) {
                _snackbarMessage.value = showToast
            }
        }
    }

    fun toggleAction(actionId: String, completed: Boolean) {
        viewModelScope.launch {
            familyRepository.toggleActionCompleted(actionId, completed)
        }
    }

    fun logCommute(
        chosenMode: CommuteMode,
        baselineMode: CommuteMode,
        distanceKm: Double,
        note: String
    ) {
        viewModelScope.launch {
            familyRepository.logCommute(chosenMode, baselineMode, distanceKm, note)
            _snackbarMessage.value = "Commute logged (${chosenMode.label}, ${String.format(Locale.US, "%.1f", distanceKm)} km)."
        }
    }

    fun deleteCommuteLog(id: Long) {
        viewModelScope.launch {
            familyRepository.deleteCommuteLog(id)
        }
    }

    fun updateAlertPreferences(prefs: AlertPreferences) {
        viewModelScope.launch {
            familyRepository.saveAlertPreferences(prefs)
        }
    }

    fun sendTestLocalNotification() {
        val snap = _airQuality.value
        val city = _profile.value.cityName
        val sent = if (snap != null && snap.usAqi != null) {
            notifier.sendAqiAlert(
                cityName = city,
                aqi = snap.usAqi,
                categoryLabel = "${snap.category.label} (${snap.mode.name})",
                advice = snap.category.generalPrecautions.firstOrNull().orEmpty()
            )
        } else {
            notifier.sendLocalReminder(
                title = "Urban Air • Daily Check Reminder",
                body = "Review morning air quality and commute guidance for $city."
            )
        }
        _snackbarMessage.value = if (sent) {
            "Local alert notification dispatched."
        } else {
            "Notification permission not granted — enable notifications to receive local alerts."
        }
    }

    fun hasNotificationPermission(): Boolean = notifier.hasNotificationPermission()

    fun sendChatMessage(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        if (_isAiStreaming.value) return

        val now = System.currentTimeMillis()
        if (now - lastChatSentAt < CHAT_COOLDOWN_MS) {
            _snackbarMessage.value = "Please wait a moment before sending another message."
            return
        }
        lastChatSentAt = now

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleaned
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistant = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _chatMessages.value = _chatMessages.value + userMsg + placeholderAssistant
        _isAiStreaming.value = true

        viewModelScope.launch {
            try {
                var finalText = ""
                aiService.streamFamilyResponse(
                    userMessage = cleaned,
                    profile = _profile.value,
                    snapshot = _airQuality.value
                ).collect { accumulated ->
                    finalText = accumulated
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = accumulated, isStreaming = true, isError = false)
                        } else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(text = finalText, isStreaming = false, isError = false)
                    } else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant request failed", e)
                val friendlyError = e.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "Could not reach Gemini AI Assistant. Check connection and try again."
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(
                            text = "Unable to generate AI response: $friendlyError",
                            isStreaming = false,
                            isError = true
                        )
                    } else msg
                }
            } finally {
                _isAiStreaming.value = false
            }
        }
    }

    fun clearChatSession() {
        aiService.resetSession()
        _chatMessages.value = emptyList()
        _snackbarMessage.value = "Started a fresh AI session."
    }

    fun generateDailyBrief() {
        if (_dailyBriefState.value is DailyBriefUiState.Loading) return
        viewModelScope.launch {
            _dailyBriefState.value = DailyBriefUiState.Loading
            try {
                val brief = aiService.generateDailyBrief(_profile.value, _airQuality.value)
                _dailyBriefState.value = DailyBriefUiState.Success(brief)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily brief generation failed", e)
                _dailyBriefState.value = DailyBriefUiState.Error(
                    e.localizedMessage ?: "Failed to generate daily AI brief."
                )
            }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            familyRepository.clearAllLocalData()
            aiService.resetSession()
            _chatMessages.value = emptyList()
            _dailyBriefState.value = DailyBriefUiState.Idle
            _profile.value = FamilyProfile(onboardingCompleted = false)
            _snackbarMessage.value = "All locally stored family data has been cleared."
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }
}
