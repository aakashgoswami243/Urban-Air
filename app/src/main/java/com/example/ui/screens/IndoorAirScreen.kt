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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.domain.RecommendationEngine
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.IllustratedBannerCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScreenBackHeader
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiGoodBg
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiSensitiveBg
import com.example.ui.theme.SkyPrimary

@Composable
fun IndoorAirScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    onBack: () -> Unit,
    onEditIndoorSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment = remember(profile, snapshot) {
        RecommendationEngine.buildIndoorAssessment(profile, snapshot)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenBackHeader(
                eyebrow = "Home Environment",
                title = "Indoor Air Analyzer",
                onBack = onBack,
                trailing = {
                    DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
                }
            )
        }

        // Cozy Sunlit Home Illustration Banner
        item {
            IllustratedBannerCard(
                imageRes = R.drawable.img_indoor_home_air_1795997978367,
                contentDescription = "Happy family relaxing indoors in a bright fresh-air living room",
                badgeText = if (assessment.shouldOpenWindows) "VENTILATION FAVORABLE" else "PROTECTIVE SEAL MODE",
                title = if (assessment.shouldOpenWindows) "Good window to refresh indoor air" else "Keep exterior windows closed now",
                subtitle = "Configured: ${profile.ventilationType.label} • ${profile.cookingVentilation.label}",
                height = 176.dp
            )
        }

        // Outdoor-Aware Ventilation Verdict Card
        item {
            PremiumCard(
                containerColor = if (assessment.shouldOpenWindows) AqiGoodBg else AqiSensitiveBg,
                borderColor = (if (assessment.shouldOpenWindows) AqiGood else AqiSensitive).copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = if (assessment.shouldOpenWindows) AqiGood else AqiSensitive
                        )
                        Text(
                            text = if (assessment.shouldOpenWindows) "Ventilation Recommended" else "Avoid Opening Windows Automatically",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (assessment.shouldOpenWindows) AqiGood else AqiSensitive
                        )
                    }
                    Text(
                        text = assessment.ventilationVerdict,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Data basis: ${snapshot?.mode?.name ?: "UNAVAILABLE"} (${snapshot?.apiTimestamp ?: "No timestamp"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Indoor vs. Outdoor Explanation
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = SkyPrimary)
                        Text("Indoor vs. Outdoor Air Quality", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = assessment.indoorVsOutdoorExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Filtration & Purifier Card
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (profile.hasAirPurifier) "HEPA Air Purifier Guidance" else "Filtration & Dust-Control Strategy",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = assessment.purifierGuidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Actionable Source Reduction Suggestions
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Actionable Source Reduction", style = MaterialTheme.typography.titleMedium)
                    assessment.sourceReductionTips.forEach { tip ->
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

        // Room-by-Room Guide
        item {
            SectionHeader(
                title = "Room-by-Room Playbook",
                subtitle = "Practical steps for ${profile.cityName} conditions"
            )
        }

        assessment.roomByRoomTips.forEach { room ->
            item(key = room.roomName) {
                PremiumCard {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(18.dp))
                                Text(room.roomName, style = MaterialTheme.typography.titleSmall)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = room.priority.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(room.actionTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(room.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Customize Home Profile Button
        item {
            OutlinedButton(
                onClick = onEditIndoorSetup,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Customize Home Ventilation & Purifier Settings")
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
