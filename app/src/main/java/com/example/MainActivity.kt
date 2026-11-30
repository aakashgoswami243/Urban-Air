package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.components.CityPickerBottomSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AirQualityScreen
import com.example.ui.screens.CommuteScreen
import com.example.ui.screens.DailyPlanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IndoorAirScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.UrbanAirTheme
import com.example.ui.viewmodel.UrbanAirViewModel

private const val ROUTE_INDOOR_AIR = "indoor_air"
private const val ROUTE_COMMUTE = "commute"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_SETTINGS = "settings_privacy"

private enum class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    AIR_QUALITY("air_quality", R.string.nav_air_quality, Icons.Rounded.Air, Icons.Outlined.Air),
    AI_ASSISTANT("ai_assistant", R.string.nav_ai_assistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    DAILY_PLAN("daily_plan", R.string.nav_daily_plan, Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    INSIGHTS("insights", R.string.nav_insights, Icons.Rounded.Insights, Icons.Outlined.Insights)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            UrbanAirTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UrbanAirRootApp()
                }
            }
        }
    }
}

@Composable
private fun UrbanAirRootApp(
    viewModel: UrbanAirViewModel = viewModel()
) {
    val isProfileLoaded by viewModel.isProfileLoaded.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val airQuality by viewModel.airQuality.collectAsStateWithLifecycle()
    val isLoadingAqi by viewModel.isLoadingAqi.collectAsStateWithLifecycle()
    val isDemoMode by viewModel.isDemoMode.collectAsStateWithLifecycle()
    val todayActions by viewModel.todayActions.collectAsStateWithLifecycle()
    val recentActions by viewModel.recentActions.collectAsStateWithLifecycle()
    val commuteLogs by viewModel.commuteLogs.collectAsStateWithLifecycle()
    val alertPreferences by viewModel.alertPreferences.collectAsStateWithLifecycle()
    val citySearchResults by viewModel.citySearchResults.collectAsStateWithLifecycle()
    val isSearchingCity by viewModel.isSearchingCity.collectAsStateWithLifecycle()
    val citySearchError by viewModel.citySearchError.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiStreaming by viewModel.isAiStreaming.collectAsStateWithLifecycle()
    val dailyBriefState by viewModel.dailyBriefState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var notificationPermState by remember { mutableStateOf(viewModel.hasNotificationPermission()) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.detectCurrentCity()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermState = granted || viewModel.hasNotificationPermission()
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Screen 1: Animated Splash Screen
    if (!splashCompleted) {
        SplashScreen(onFinished = { splashCompleted = true })
        return
    }

    if (!isProfileLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Screen 2: Multi-step Family Onboarding
    if (!profile.onboardingCompleted) {
        OnboardingScreen(
            initialProfile = profile,
            featuredCities = viewModel.featuredCities,
            citySearchResults = citySearchResults,
            isSearchingCity = isSearchingCity,
            onSearchCity = viewModel::searchCities,
            onRequestLocation = {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            },
            onComplete = { completedProfile ->
                viewModel.saveFamilyProfile(
                    updated = completedProfile,
                    showToast = "Welcome! Personalized guidance ready for ${completedProfile.cityName}."
                )
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopLevelTab.HOME.route
    val isTopLevelRoute = TopLevelTab.entries.any { it.route == currentRoute }

    fun navigateTopLevel(tab: TopLevelTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateSecondary(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded && isTopLevelRoute) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelTab.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelTab.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = TopLevelTab.HOME.route,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    ) {
                        // Screen 3: Home Dashboard
                        composable(TopLevelTab.HOME.route) {
                            HomeScreen(
                                profile = profile,
                                snapshot = airQuality,
                                isLoadingAqi = isLoadingAqi,
                                todayActions = todayActions,
                                alertPreferences = alertPreferences,
                                dailyBriefState = dailyBriefState,
                                onRefreshAqi = viewModel::refreshAirQuality,
                                onOpenCityPicker = { showCityPicker = true },
                                onGenerateDailyBrief = viewModel::generateDailyBrief,
                                onNavigateToAi = { navigateTopLevel(TopLevelTab.AI_ASSISTANT) },
                                onNavigateToAirQuality = { navigateTopLevel(TopLevelTab.AIR_QUALITY) },
                                onNavigateToDailyPlan = { navigateTopLevel(TopLevelTab.DAILY_PLAN) },
                                onNavigateToIndoorAir = { navigateSecondary(ROUTE_INDOOR_AIR) },
                                onNavigateToCommute = { navigateSecondary(ROUTE_COMMUTE) },
                                onNavigateToNotifications = { navigateSecondary(ROUTE_NOTIFICATIONS) },
                                onNavigateToSettings = { navigateSecondary(ROUTE_SETTINGS) }
                            )
                        }

                        // Live Air Quality & Weather Dashboard
                        composable(TopLevelTab.AIR_QUALITY.route) {
                            AirQualityScreen(
                                profile = profile,
                                snapshot = airQuality,
                                isLoading = isLoadingAqi,
                                isDemoMode = isDemoMode,
                                onRefresh = viewModel::refreshAirQuality,
                                onOpenCityPicker = { showCityPicker = true },
                                onToggleDemoMode = viewModel::setDemoMode,
                                onOpenIndoorAir = { navigateSecondary(ROUTE_INDOOR_AIR) },
                                onOpenCommute = { navigateSecondary(ROUTE_COMMUTE) }
                            )
                        }

                        // Screen 4: AI Family Assistant
                        composable(TopLevelTab.AI_ASSISTANT.route) {
                            AiAssistantScreen(
                                profile = profile,
                                snapshot = airQuality,
                                messages = chatMessages,
                                isStreaming = isAiStreaming,
                                onSendMessage = viewModel::sendChatMessage,
                                onClearChat = viewModel::clearChatSession
                            )
                        }

                        // Screen 5: Daily Action Plan
                        composable(TopLevelTab.DAILY_PLAN.route) {
                            DailyPlanScreen(
                                profile = profile,
                                snapshot = airQuality,
                                todayActions = todayActions,
                                onToggleAction = viewModel::toggleAction,
                                onOpenNotifications = { navigateSecondary(ROUTE_NOTIFICATIONS) }
                            )
                        }

                        // Screen 8: Impact Insights
                        composable(TopLevelTab.INSIGHTS.route) {
                            InsightsScreen(
                                profile = profile,
                                todayActions = todayActions,
                                recentActions = recentActions,
                                commuteLogs = commuteLogs,
                                onLogCommute = viewModel::logCommute,
                                onDeleteCommuteLog = viewModel::deleteCommuteLog
                            )
                        }

                        // Screen 6: Indoor Air Analyzer
                        composable(ROUTE_INDOOR_AIR) {
                            IndoorAirScreen(
                                profile = profile,
                                snapshot = airQuality,
                                onBack = { navController.popBackStack() },
                                onEditIndoorSetup = { navigateSecondary(ROUTE_SETTINGS) }
                            )
                        }

                        // Screen 7: Commute Analyzer
                        composable(ROUTE_COMMUTE) {
                            CommuteScreen(
                                profile = profile,
                                snapshot = airQuality,
                                onBack = { navController.popBackStack() },
                                onSelectPrimaryMode = { mode ->
                                    viewModel.saveFamilyProfile(
                                        updated = profile.copy(primaryCommuteMode = mode),
                                        showToast = "Primary commute set to ${mode.label}."
                                    )
                                },
                                onQuickLogCommute = viewModel::logCommute,
                                onOpenCityPicker = { showCityPicker = true },
                                onRequestLocation = {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            )
                        }

                        // Screen 9: Notifications Center
                        composable(ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                profile = profile,
                                snapshot = airQuality,
                                prefs = alertPreferences,
                                hasNotificationPermission = notificationPermState,
                                onBack = { navController.popBackStack() },
                                onUpdatePrefs = viewModel::updateAlertPreferences,
                                onRequestPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notificationPermState = true
                                    }
                                },
                                onSendTestNotification = viewModel::sendTestLocalNotification
                            )
                        }

                        // Screen 10: Settings & Privacy
                        composable(ROUTE_SETTINGS) {
                            SettingsPrivacyScreen(
                                profile = profile,
                                onBack = { navController.popBackStack() },
                                onSaveProfile = { updated ->
                                    viewModel.saveFamilyProfile(updated, showToast = "Settings saved.")
                                },
                                onOpenCityPicker = { showCityPicker = true },
                                onRequestLocationPermission = {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                },
                                onOpenNotifications = { navigateSecondary(ROUTE_NOTIFICATIONS) },
                                onRerunOnboarding = {
                                    viewModel.saveFamilyProfile(
                                        updated = profile.copy(onboardingCompleted = false),
                                        showToast = "Re-opening family onboarding."
                                    )
                                },
                                onClearAllData = viewModel::clearAllLocalData
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerBottomSheet(
            featuredCities = viewModel.featuredCities,
            searchResults = citySearchResults,
            isSearching = isSearchingCity,
            searchError = citySearchError,
            onQueryChange = viewModel::searchCities,
            onSelectCity = viewModel::selectCity,
            onDetectLocationClick = {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
