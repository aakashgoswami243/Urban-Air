package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActionCategory
import com.example.data.model.ActionPeriod
import com.example.data.model.ActionPriority
import com.example.data.model.AirQualitySnapshot
import com.example.data.model.DailyActionItem
import com.example.data.model.DataSourceMode
import com.example.data.model.FamilyProfile
import com.example.ui.components.DataIntegrityBadge
import com.example.ui.components.IllustratedBannerCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.PressScaleCard
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SkyPrimary

@Composable
fun DailyPlanScreen(
    profile: FamilyProfile,
    snapshot: AirQualitySnapshot?,
    todayActions: List<DailyActionItem>,
    onToggleAction: (String, Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf<ActionPeriod?>(null) }

    val filteredActions = remember(todayActions, selectedPeriod) {
        if (selectedPeriod == null) todayActions else todayActions.filter { it.period == selectedPeriod }
    }
    val completedCount = remember(todayActions) { todayActions.count { it.isCompleted } }
    val totalCount = todayActions.size.coerceAtLeast(1)
    val animatedProgress by animateFloatAsState(
        targetValue = completedCount.toFloat() / totalCount.toFloat(),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "daily_plan_progress"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART DAILY SCHEDULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyPrimary
                    )
                    Text(
                        text = "Daily Action Plan",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                DataIntegrityBadge(mode = snapshot?.mode ?: DataSourceMode.UNAVAILABLE)
            }
        }

        // Illustrated Family Routine Banner
        item {
            IllustratedBannerCard(
                imageRes = R.drawable.img_indian_family_park_1795997976809,
                contentDescription = "Family walking outdoors along a sunlit park path",
                badgeText = "TAILORED FOR ${profile.familySize} MEMBERS",
                title = "Step-by-step air care from morning to bedtime",
                subtitle = if (snapshot?.usAqi != null && snapshot.mode != DataSourceMode.UNAVAILABLE) {
                    "Adapted to ${profile.cityName} US AQI ${snapshot.usAqi} (${snapshot.category.label})"
                } else {
                    "General protective habits while live AQI refreshes"
                },
                height = 148.dp
            )
        }

        // Animated Progress Card
        item {
            PremiumCard(containerColor = PastelSky.copy(alpha = 0.72f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Today's Completion", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$completedCount of ${todayActions.size} actions checked off",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = SkyPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = SkyPrimary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }

        // Morning / Afternoon / Evening / Night Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedPeriod == null,
                        onClick = { selectedPeriod = null },
                        label = { Text("All (${todayActions.size})") }
                    )
                }
                items(ActionPeriod.entries) { period ->
                    val count = todayActions.count { it.period == period }
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text("${period.label} ($count)") }
                    )
                }
            }
        }

        if (filteredActions.isEmpty()) {
            item {
                PremiumCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No actions for this window yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Pull or refresh live AQI on the Home screen to generate today's tailored steps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredActions, key = { it.id }) { action ->
                DailyPlanTaskCard(
                    action = action,
                    onToggle = { onToggleAction(action.id, !action.isCompleted) }
                )
            }
        }

        // Family Reminders Card
        item {
            PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = SkyPrimary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Family Routine Reminders", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Configure local AQI threshold alerts and morning check reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenNotifications,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Manage")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun DailyPlanTaskCard(
    action: DailyActionItem,
    onToggle: () -> Unit
) {
    val priorityColor = when (action.priority) {
        ActionPriority.HIGH -> AqiUnhealthy
        ActionPriority.MEDIUM -> SkyPrimary
        ActionPriority.LOW -> AqiGood
    }
    val categoryIcon = when (action.category) {
        ActionCategory.CHECK -> Icons.Rounded.Visibility
        ActionCategory.OUTDOOR -> Icons.Rounded.Park
        ActionCategory.COMMUTE -> Icons.Rounded.DirectionsCar
        ActionCategory.INDOOR -> Icons.Rounded.Home
    }
    val cardBg by animateColorAsState(
        targetValue = if (action.isCompleted) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "task_card_bg"
    )

    PressScaleCard(
        onClick = onToggle,
        containerColor = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_card_${action.id}")
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (action.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (action.isCompleted) "Completed" else "Mark task done",
                    tint = if (action.isCompleted) AqiGood else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = priorityColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = action.priority.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(categoryIcon, contentDescription = null, modifier = Modifier.size(12.dp), tint = SkyPrimary)
                            Text(
                                text = action.period.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = action.timeWindow,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (action.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = action.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
