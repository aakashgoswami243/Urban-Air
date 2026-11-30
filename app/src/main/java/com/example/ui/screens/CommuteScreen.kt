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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.CommuteMode
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.domain.RecommendationEngine
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.IllustratedBannerCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScreenBackHeader
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelTeal
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TealTertiary
import java.util.Locale

@Composable
fun CommuteScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    onBack: () -> Unit,
    onSelectPrimaryMode: (CommuteMode) -> Unit,
    onQuickLogCommute: (CommuteMode, CommuteMode, Double, String) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val commuteOptions = remember(profile, snapshot) {
        RecommendationEngine.analyzeCommuteOptions(profile, snapshot)
    }
    val cleanest = snapshot?.cleanestForecastWindow
    val peak = snapshot?.peakForecastWindow

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenBackHeader(
                eyebrow = "Smart Mobility",
                title = "Commute Analyzer",
                onBack = onBack,
                trailing = {
                    DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
                }
            )
        }

        // Map-Inspired Eco Commute Illustration
        item {
            IllustratedBannerCard(
                imageRes = R.drawable.img_smart_commute_city_1795997980111,
                contentDescription = "Isometric eco-friendly city corridor with bike lane, electric bus, and clean air currents",
                badgeText = "${String.format(Locale.US, "%.1f", profile.commuteDistanceKm)} KM ONE-WAY • ${profile.morningCommuteTime}",
                title = "Compare travel exposure & emissions",
                subtitle = "Current primary: ${profile.primaryCommuteMode.label} in ${profile.cityName}",
                height = 172.dp
            )
        }

        // Outdoor AQI & Best Available Travel Time Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PremiumCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Outdoor AQI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (snapshot?.mode == DataSourceMode.UNAVAILABLE || snapshot?.usAqi == null) "--" else "${snapshot.usAqi}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                            color = snapshot?.category?.color ?: MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = snapshot?.category?.shortLabel ?: "Unavailable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PremiumCard(modifier = Modifier.weight(1f), containerColor = PastelTeal.copy(alpha = 0.72f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TealTertiary, modifier = Modifier.size(15.dp))
                            Text("Best Window", style = MaterialTheme.typography.labelMedium, color = TealTertiary)
                        }
                        Text(
                            text = cleanest?.let { it.hourLabel } ?: "Check later",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = cleanest?.let { "Est. AQI ${it.usAqi} (peak ${peak?.hourLabel ?: "--"})" }
                                ?: "Forecast unavailable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Clear Location Permission & City Switcher Card
        item {
            PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SkyPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Commute Location: ${profile.toCityOption().displayLabel}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Approximate city location updates outdoor AQI & travel-time windows. Manual city search works without GPS permission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenCityPicker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Change City")
                        }
                        OutlinedButton(
                            onClick = onRequestLocation,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use GPS")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Transport Mode Comparison",
                subtitle = "Tailpipe emissions and personal pollution exposure are evaluated separately"
            )
        }

        items(commuteOptions, key = { it.mode.name }) { opt ->
            val modeIcon = when (opt.mode) {
                CommuteMode.WALKING -> Icons.Rounded.DirectionsWalk
                CommuteMode.CYCLING -> Icons.Rounded.DirectionsBike
                CommuteMode.MOTORCYCLE -> Icons.Rounded.TwoWheeler
                CommuteMode.CAR -> Icons.Rounded.DirectionsCar
                CommuteMode.PUBLIC_TRANSIT -> Icons.Rounded.DirectionsBus
            }
            PremiumCard(
                borderColor = if (opt.isCurrentMode) SkyPrimary else MaterialTheme.colorScheme.outline
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (opt.isCurrentMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = opt.mode.label,
                                    tint = if (opt.isCurrentMode) SkyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(9.dp).size(22.dp)
                                )
                            }
                            Column {
                                Text(opt.mode.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "~${opt.estimatedTripMinutes} min  •  Est. ${String.format(Locale.US, "%.2f", opt.estimatedTailpipeCo2Kg)} kg CO₂",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = SkyPrimary
                                )
                            }
                        }

                        if (opt.isCurrentMode) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Primary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            TextButton(onClick = { onSelectPrimaryMode(opt.mode) }) {
                                Text("Set Primary")
                            }
                        }
                    }

                    Text(
                        text = "Exposure context: ${opt.exposureContext}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Practical fit: ${opt.practicalAdvice}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!opt.isCurrentMode && opt.co2DeltaVsCurrentKg > 0.0) {
                        Button(
                            onClick = {
                                onQuickLogCommute(
                                    opt.mode,
                                    profile.primaryCommuteMode,
                                    profile.commuteDistanceKm,
                                    "Chose ${opt.mode.label} from Commute Analyzer"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_log_${opt.mode.name.lowercase(Locale.US)}")
                        ) {
                            Text(
                                text = "Log This Trip (Est. ${String.format(Locale.US, "%.2f", opt.co2DeltaVsCurrentKg)} kg CO₂ avoided)",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
