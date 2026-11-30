package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AlertPreferences
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScreenBackHeader
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.PastelAmber
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SkyPrimary
import java.util.Locale
import kotlin.math.roundToInt

private data class AlertFeedItem(
    val title: String,
    val body: String,
    val tag: String,
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color
)

@Composable
fun NotificationsScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    prefs: AlertPreferences,
    hasNotificationPermission: Boolean,
    onBack: () -> Unit,
    onUpdatePrefs: (AlertPreferences) -> Unit,
    onRequestPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedItems = buildList {
        val aqi = if (snapshot?.mode == DataSourceMode.UNAVAILABLE) null else snapshot?.usAqi
        if (aqi != null && aqi >= prefs.aqiThreshold) {
            add(
                AlertFeedItem(
                    title = "AQI Threshold Crossed • US AQI $aqi",
                    body = "${snapshot?.category?.label} air quality in ${profile.cityName} (${snapshot?.mode?.name}). Keep street-facing windows shut and shorten outdoor exertion.",
                    tag = "AQI ALERT",
                    icon = Icons.Rounded.NotificationsActive,
                    tint = snapshot?.category?.color ?: AqiSensitive,
                    containerColor = snapshot?.category?.containerColor ?: PastelAmber
                )
            )
        } else if (aqi != null) {
            add(
                AlertFeedItem(
                    title = "Air Quality Within Your Threshold (AQI $aqi)",
                    body = "Current conditions in ${profile.cityName} are below your AQI ${prefs.aqiThreshold} alert trigger.",
                    tag = "AQI STATUS",
                    icon = Icons.Rounded.CheckCircle,
                    tint = AqiGood,
                    containerColor = PastelMint
                )
            )
        } else {
            add(
                AlertFeedItem(
                    title = "Live AQI Currently Unavailable",
                    body = "We could not confirm live AQI for ${profile.cityName}. Refresh when back online for threshold alerts.",
                    tag = "DATA STATUS",
                    icon = Icons.Rounded.NotificationsOff,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }

        snapshot?.weather?.let { w ->
            val temp = w.temperatureC
            val wind = w.windSpeedKmh
            val weatherAlertText = when {
                temp != null && temp >= 35.0 -> "Warm afternoon (${String.format(Locale.US, "%.0f", temp)}°C). Higher sunlight can elevate ground-level ozone — favor early morning play."
                wind != null && wind < 6.0 -> "Calm winds (${String.format(Locale.US, "%.1f", wind)} km/h) reduce pollutant dispersion near busy roads."
                else -> "${w.conditionLabel}${temp?.let { " • ${String.format(Locale.US, "%.0f", it)}°C" } ?: ""}${wind?.let { " • ${String.format(Locale.US, "%.0f", it)} km/h wind" } ?: ""}."
            }
            add(
                AlertFeedItem(
                    title = "Weather & Dispersion Advisory",
                    body = weatherAlertText,
                    tag = "WEATHER",
                    icon = if (temp != null && temp >= 34.0) Icons.Rounded.WbSunny else Icons.Rounded.Air,
                    tint = SkyPrimary,
                    containerColor = PastelSky
                )
            )
        }

        if (prefs.dailyCheckReminderEnabled) {
            add(
                AlertFeedItem(
                    title = "Daily Family Routine Reminder",
                    body = "Check morning AQI before your ${profile.morningCommuteTime} commute and review ${profile.outdoorActivityTime} outdoor play conditions.",
                    tag = "DAILY REMINDER",
                    icon = Icons.Rounded.Schedule,
                    tint = AqiModerate,
                    containerColor = PastelAmber
                )
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenBackHeader(
                eyebrow = "Alert Center",
                title = "Notifications",
                onBack = onBack,
                trailing = {
                    DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
                }
            )
        }

        // Permission Card if not granted
        if (!hasNotificationPermission) {
            item {
                PremiumCard(containerColor = PastelAmber) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Enable Android Local Notifications", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Grant notification permission so Urban Air can alert your family locally when refreshed live AQI crosses your threshold.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_notification_permission_button")
                        ) {
                            Text("Allow Notifications")
                        }
                    }
                }
            }
        }

        // Active Alerts & Advisories Feed
        item {
            SectionHeader(
                title = "Active Alerts & Family Reminders",
                subtitle = "Derived directly from verified ${profile.cityName} conditions"
            )
        }

        feedItems.forEach { item ->
            item {
                PremiumCard(
                    containerColor = item.containerColor,
                    borderColor = item.tint.copy(alpha = 0.28f)
                ) {
                    Row(
                        modifier = Modifier.padding(15.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.tint,
                            modifier = Modifier.padding(top = 2.dp).size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = item.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = item.tint,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = item.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Notification Preferences Controls
        item {
            SectionHeader(
                title = "Alert Preferences",
                subtitle = "Smart 6-hour cooldown prevents noisy duplicate alerts"
            )
        }

        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Poor Air Quality Alerts", style = MaterialTheme.typography.titleSmall)
                            Text("Trigger local notification when live AQI exceeds threshold", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.aqiAlertsEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(aqiAlertsEnabled = it)) }
                        )
                    }

                    Text(
                        text = "Alert Threshold: US AQI ${prefs.aqiThreshold}+",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = prefs.aqiThreshold.toFloat(),
                        onValueChange = { v -> onUpdatePrefs(prefs.copy(aqiThreshold = (v / 10f).roundToInt() * 10)) },
                        valueRange = 50f..250f,
                        steps = 19
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Outdoor Activity Warnings", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = prefs.outdoorWarningEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(outdoorWarningEnabled = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Family Check Reminders", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = prefs.dailyCheckReminderEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(dailyCheckReminderEnabled = it)) }
                        )
                    }

                    Text(
                        text = "Transparency note: Urban Air uses local Android on-device notifications triggered when live AQI updates — it does not claim remote cloud push alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_local_alert_button")
                    ) {
                        Text("Send Test Local Alert")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
