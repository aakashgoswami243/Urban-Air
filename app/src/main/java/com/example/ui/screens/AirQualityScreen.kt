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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.AqiCategory
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.ui.components.AqiHeroCard
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.HourlyAqiTrendChart
import com.example.ui.components.PollutantMetricCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusDemo
import com.example.ui.theme.StatusDemoBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AirQualityScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    isLoading: Boolean,
    isDemoMode: Boolean,
    onRefresh: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onOpenIndoorAir: () -> Unit,
    onOpenCommute: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REAL-TIME MONITORING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Air Quality Dashboard",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenCityPicker,
                        modifier = Modifier.testTag("aq_city_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = stringResource(R.string.cd_search_city),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("aq_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_aqi),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Data Integrity & Demo Mode Control Card
        item {
            PremiumCard(
                containerColor = if (isDemoMode) StatusDemoBg else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = if (isDemoMode) StatusDemo else MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDemoMode) "Demo Mode Active (Simulated)" else "Live Open-Meteo Feed",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isDemoMode) StatusDemo else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDemoMode) {
                                "Previewing a high-pollution AQI 158 scenario. Never mixed with live data."
                            } else {
                                "Toggle Demo Mode to preview high-AQI alerts & indoor guidance."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDemoMode,
                        onCheckedChange = onToggleDemoMode,
                        modifier = Modifier.testTag("demo_mode_switch")
                    )
                }
            }
        }

        // Hero AQI Card or Loading Shimmer
        item {
            if (isLoading && snapshot == null) {
                ShimmerSkeletonCard(height = 210.dp)
            } else {
                AqiHeroCard(
                    snapshot = snapshot,
                    isLoading = isLoading,
                    cityLabel = profile.toCityOption().displayLabel,
                    onCityClick = onOpenCityPicker
                )
            }
        }

        // Quick Action Links to Dedicated Indoor Air & Commute Analyzers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenIndoorAir,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Indoor Air")
                }
                OutlinedButton(
                    onClick = onOpenCommute,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DirectionsBike, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Commute")
                }
            }
        }

        // Unavailable state transparent recovery actions
        if (snapshot?.mode == DataSourceMode.UNAVAILABLE) {
            item {
                PremiumCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text("Live Data Temporarily Unavailable", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = snapshot.errorMessage ?: "Unable to retrieve live AQI measurements. We never fabricate live readings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Retry Live Fetch")
                            }
                            OutlinedButton(
                                onClick = { onToggleDemoMode(true) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Try Demo Mode")
                            }
                        }
                    }
                }
            }
        }

        // Secondary Metrics (EU AQI + Weather details)
        if (snapshot != null && snapshot.mode != DataSourceMode.UNAVAILABLE) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("European AQI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = snapshot.europeanAqi?.toString() ?: "N/A",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily)
                            )
                            Text("Scale 0–100+", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PremiumCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Weather Context", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = snapshot.weather?.conditionLabel ?: "Unavailable",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            val wind = snapshot.weather?.windSpeedKmh?.let { "${String.format(Locale.US, "%.1f", it)} km/h wind" } ?: "No wind data"
                            Text(wind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 24h Historical & Forecast AQI Trend Chart
        if (snapshot != null && snapshot.hourlyTrend.isNotEmpty()) {
            item {
                PremiumCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Hourly AQI Trend & Forecast",
                            subtitle = "Recent readings & upcoming hours (US AQI)"
                        )
                        HourlyAqiTrendChart(points = snapshot.hourlyTrend)

                        val cleanest = snapshot.cleanestForecastWindow
                        val peak = snapshot.peakForecastWindow
                        if (cleanest != null && peak != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Cleanest Forecast", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${cleanest.hourLabel} • AQI ${cleanest.usAqi}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Peak Forecast", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${peak.hourLabel} • AQI ${peak.usAqi}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Supported Pollutant Readings Grid
        if (snapshot != null && snapshot.pollutants.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Pollutant Breakdown",
                    subtitle = "Showing only pollutants reported by the active data source"
                )
            }

            val rows = snapshot.pollutants.chunked(2)
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { reading ->
                        PollutantMetricCard(
                            reading = reading,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Health-Conscious General Precautions
        item {
            val category = snapshot?.category ?: AqiCategory.UNKNOWN
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = category.color
                        )
                        Text(
                            text = "General Precautions (${category.label})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    category.generalPrecautions.forEach { tip ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.ai_disclaimer_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Data Source & Integrity Transparency Footer
        item {
            val fetchedStr = snapshot?.fetchedAtMillis?.let {
                SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(it))
            } ?: "Not fetched yet"
            PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Data Source & Transparency", style = MaterialTheme.typography.titleSmall)
                        }
                        DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
                    }
                    Text(
                        text = "Provider: ${snapshot?.sourceName ?: "Open-Meteo Air Quality & Weather"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Model Timestamp: ${snapshot?.apiTimestamp ?: "--"}  •  Synced: $fetchedStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
