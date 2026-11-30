package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AlertPreferences
import com.example.data.model.AqiCategory
import com.example.data.model.DailyActionItem
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.domain.RecommendationEngine
import com.example.ui.components.AnimatedAqiCircularGauge
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.IllustratedBannerCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.PressScaleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PastelTeal
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TealTertiary
import com.example.ui.viewmodel.DailyBriefUiState
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    isLoadingAqi: Boolean,
    todayActions: List<DailyActionItem>,
    alertPreferences: AlertPreferences,
    dailyBriefState: DailyBriefUiState,
    onRefreshAqi: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onGenerateDailyBrief: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToAirQuality: () -> Unit,
    onNavigateToDailyPlan: () -> Unit,
    onNavigateToIndoorAir: () -> Unit,
    onNavigateToCommute: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indoorAssessment = remember(profile, snapshot) {
        RecommendationEngine.buildIndoorAssessment(profile, snapshot)
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val completedCount = remember(todayActions) { todayActions.count { it.isCompleted } }
    val totalCount = todayActions.size.coerceAtLeast(1)
    val aqiValue = if (snapshot?.mode == DataSourceMode.UNAVAILABLE) null else snapshot?.usAqi
    val showThresholdAlert = aqiValue != null && aqiValue >= alertPreferences.aqiThreshold
    val category = snapshot?.category ?: AqiCategory.UNKNOWN

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Personalized Top Greeting Header with Notification Bell & Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${profile.cityName} Family",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box {
                            IconButton(
                                onClick = onNavigateToNotifications,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = if (showThresholdAlert) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                    contentDescription = "Open notifications center",
                                    tint = if (showThresholdAlert) category.color else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (showThresholdAlert) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(category.color)
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open settings and privacy",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Illustrated Family Park Welcome Banner
        item {
            StaggeredEntrance(delayMillis = 0) {
                IllustratedBannerCard(
                    imageRes = R.drawable.img_indian_family_park_1795997976809,
                    contentDescription = "Happy Indian family walking in a clean urban park",
                    badgeText = "${profile.familySize} MEMBERS • ${profile.cityName.uppercase(Locale.US)}",
                    title = if (aqiValue != null && aqiValue <= 100) {
                        "Favorable air for mindful family routines"
                    } else if (aqiValue != null) {
                        "Elevated air pollution — plan calmer indoor time"
                    } else {
                        "Tap refresh to check live air quality"
                    },
                    subtitle = "Planned outdoor activity: ${profile.outdoorActivityType} at ${profile.outdoorActivityTime}",
                    height = 158.dp,
                    onClick = onNavigateToDailyPlan
                )
            }
        }

        // Live Circular AQI Gauge + Animated Weather Card (with Shimmer Skeleton when loading)
        item {
            StaggeredEntrance(delayMillis = 60) {
                if (isLoadingAqi && snapshot == null) {
                    ShimmerSkeletonCard(height = 285.dp)
                } else {
                    PremiumCard(
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = category.color.copy(alpha = 0.25f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            category.containerColor.copy(alpha = 0.65f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top Bar: City Selector + Data Integrity Badge + Refresh
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = onOpenCityPicker)
                                        .testTag("city_selector_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = "Change city",
                                            tint = SkyPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = profile.cityName,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
                                    IconButton(
                                        onClick = onRefreshAqi,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("home_refresh_aqi_button")
                                    ) {
                                        if (isLoadingAqi) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = stringResource(R.string.cd_refresh_aqi),
                                                tint = SkyPrimary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Centerpiece: Animated Circular AQI Gauge + Weather Column
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AnimatedAqiCircularGauge(
                                    usAqi = snapshot?.usAqi,
                                    category = category,
                                    mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE,
                                    size = 176.dp
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedWeatherIcon(
                                            weatherCode = snapshot?.weather?.weatherCode,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Column {
                                            Text(
                                                text = snapshot?.weather?.temperatureC?.let {
                                                    "${String.format(Locale.US, "%.0f", it)}°C"
                                                } ?: "--°C",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily)
                                            )
                                            Text(
                                                text = snapshot?.weather?.conditionLabel ?: "Weather N/A",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    WeatherMiniStat(
                                        icon = Icons.Rounded.WaterDrop,
                                        label = "Humidity",
                                        value = snapshot?.weather?.humidityPercent?.let { "$it%" } ?: "--"
                                    )
                                    WeatherMiniStat(
                                        icon = Icons.Rounded.Air,
                                        label = "Wind",
                                        value = snapshot?.weather?.windSpeedKmh?.let { "${String.format(Locale.US, "%.0f", it)} km/h" } ?: "--"
                                    )
                                    WeatherMiniStat(
                                        icon = Icons.Rounded.Thermostat,
                                        label = "Feels like",
                                        value = snapshot?.weather?.apparentTemperatureC?.let { "${String.format(Locale.US, "%.0f", it)}°C" } ?: "--"
                                    )
                                }
                            }

                            Text(
                                text = if (snapshot?.mode == DataSourceMode.UNAVAILABLE && !snapshot.errorMessage.isNullOrBlank()) {
                                    snapshot.errorMessage
                                } else {
                                    category.summary
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = snapshot?.sourceName ?: "Open-Meteo Air Quality API",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = snapshot?.apiTimestamp ?: "--",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Threshold Alert Banner (tappable to open Notification Center)
        if (showThresholdAlert && snapshot != null) {
            item {
                PressScaleCard(
                    onClick = onNavigateToNotifications,
                    containerColor = snapshot.category.containerColor,
                    borderColor = snapshot.category.color.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Air quality alert",
                            tint = snapshot.category.color
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AQI Alert • ${snapshot.usAqi} (${snapshot.category.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = snapshot.category.color
                            )
                            Text(
                                text = "Above your AQI ${alertPreferences.aqiThreshold} threshold. Tap to view alerts & precautions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Quick Tools Grid — Direct visual cards for Daily Plan, Indoor Air, Commute & Pollutants
        item {
            StaggeredEntrance(delayMillis = 120) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Family Air Toolkit",
                        subtitle = "Tailored tools powered by live conditions"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureTileCard(
                            title = "Daily Plan",
                            status = "$completedCount / ${todayActions.size} done",
                            subtitle = "Morning to night checklist",
                            icon = Icons.Rounded.Checklist,
                            accentColor = SkyPrimary,
                            bgTint = PastelSky,
                            onClick = onNavigateToDailyPlan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_tile_daily_plan")
                        )
                        FeatureTileCard(
                            title = "Indoor Air",
                            status = if (indoorAssessment.shouldOpenWindows) "Safe to Ventilate" else "Keep Closed",
                            subtitle = if (profile.hasAirPurifier) "HEPA + room tips" else "Ventilation & dust tips",
                            icon = Icons.Rounded.Home,
                            accentColor = if (indoorAssessment.shouldOpenWindows) AqiGood else AqiSensitive,
                            bgTint = PastelMint,
                            onClick = onNavigateToIndoorAir,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_tile_indoor_air")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureTileCard(
                            title = "Commute",
                            status = profile.primaryCommuteMode.label,
                            subtitle = "${String.format(Locale.US, "%.1f", profile.commuteDistanceKm)} km • Exposure & CO₂",
                            icon = Icons.Rounded.DirectionsBike,
                            accentColor = TealTertiary,
                            bgTint = PastelTeal,
                            onClick = onNavigateToCommute,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_tile_commute")
                        )
                        val cleanest = snapshot?.cleanestForecastWindow
                        FeatureTileCard(
                            title = "Pollutants",
                            status = cleanest?.let { "Best: ${it.hourLabel}" } ?: "24h Forecast",
                            subtitle = "PM2.5, PM10, O₃, NO₂",
                            icon = Icons.Rounded.Air,
                            accentColor = SkyPrimary,
                            bgTint = PastelSky,
                            onClick = onNavigateToAirQuality,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_tile_air_quality")
                        )
                    }
                }
            }
        }

        // Daily Action Summary Progress Card
        item {
            PressScaleCard(
                onClick = onNavigateToDailyPlan,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Today's Family Progress", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$completedCount of ${todayActions.size} protective steps completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${((completedCount.toFloat() / totalCount) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = SkyPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { completedCount.toFloat() / totalCount.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = SkyPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    val nextPending = todayActions.firstOrNull { !it.isCompleted }
                    if (nextPending != null) {
                        Text(
                            text = "Up next (${nextPending.period.label}): ${nextPending.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (todayActions.isNotEmpty()) {
                        Text(
                            text = "Wonderful job! All daily family air steps completed today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AqiGood,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Gemini AI Family Brief Illustrated Card
        item {
            StaggeredEntrance(delayMillis = 170) {
                PremiumCard(
                    containerColor = PastelSky.copy(alpha = 0.72f),
                    borderColor = SkyPrimary.copy(alpha = 0.25f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ai_nature_breeze_1795997980206),
                                contentDescription = "AI air quality companion",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(16.dp))
                                    Text("AI Family Brief", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "Personalized for ${profile.familySize} members • ${profile.cityName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        when (dailyBriefState) {
                            is DailyBriefUiState.Idle -> {
                                Text(
                                    text = "Get a calm, personalized summary grounded in live Open-Meteo readings, hourly trends, and your household schedule.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is DailyBriefUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Crafting your family air brief...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is DailyBriefUiState.Success -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = dailyBriefState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is DailyBriefUiState.Error -> {
                                Text(
                                    text = dailyBriefState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onGenerateDailyBrief,
                                enabled = dailyBriefState !is DailyBriefUiState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_daily_brief_button")
                            ) {
                                Text(if (dailyBriefState is DailyBriefUiState.Success) "Refresh Brief" else "Generate Brief")
                            }
                            OutlinedButton(
                                onClick = onNavigateToAi,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_ai_chat_button")
                            ) {
                                Text("Ask AI")
                            }
                        }
                    }
                }
            }
        }

        // Family Health-Conscious Recommendations Card
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = category.color)
                        Text("Family Precautions (${category.label})", style = MaterialTheme.typography.titleMedium)
                    }
                    category.generalPrecautions.forEach { tip ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = SkyPrimary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun WeatherMiniStat(
    icon: ImageVector,
    label: String,
    value: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun FeatureTileCard(
    title: String,
    status: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    bgTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PressScaleCard(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
