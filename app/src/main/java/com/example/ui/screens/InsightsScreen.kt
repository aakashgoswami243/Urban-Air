package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CommuteLogItem
import com.example.data.model.CommuteMode
import com.example.data.model.DailyActionItem
import com.example.data.model.FamilyProfile
import com.example.ui.components.IllustratedBannerCard
import com.example.ui.components.PremiumCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyConsistencyChart
import com.example.ui.theme.AqiGood
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelAmber
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TealTertiary
import java.util.Locale
import kotlin.math.roundToInt

private enum class InsightsRange(val label: String, val maxDays: Int) {
    WEEKLY("Weekly (7d)", 7),
    MONTHLY("Monthly (30d)", 30)
}

private data class FamilyAchievement(
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressText: String
)

@Composable
fun InsightsScreen(
    profile: FamilyProfile,
    todayActions: List<DailyActionItem>,
    recentActions: List<DailyActionItem>,
    commuteLogs: List<CommuteLogItem>,
    onLogCommute: (CommuteMode, CommuteMode, Double, String) -> Unit,
    onDeleteCommuteLog: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var selectedRange by remember { mutableStateOf(InsightsRange.WEEKLY) }

    val todayCompleted = todayActions.count { it.isCompleted }
    val todayTotal = todayActions.size.coerceAtLeast(1)
    val todayPct = ((todayCompleted.toFloat() / todayTotal) * 100f).roundToInt()

    val totalCompletedAll = recentActions.count { it.isCompleted }
    val groupedByDate = remember(recentActions, selectedRange) {
        recentActions
            .groupBy { it.dateKey }
            .toList()
            .sortedBy { it.first }
            .takeLast(selectedRange.maxDays)
    }
    val chartData = remember(groupedByDate) {
        val slice = if (groupedByDate.size <= 7) groupedByDate else groupedByDate.takeLast(7)
        slice.map { (dateKey, list) ->
            val shortLabel = dateKey.takeLast(5) // MM-dd
            val ratio = if (list.isEmpty()) 0f else list.count { it.isCompleted }.toFloat() / list.size.toFloat()
            shortLabel to ratio
        }
    }

    val totalCo2SavedKg = remember(commuteLogs) { commuteLogs.sumOf { it.estimatedCo2SavedKg } }
    val totalLoggedKm = remember(commuteLogs) { commuteLogs.sumOf { it.distanceKm } }

    val achievements = remember(totalCompletedAll, todayCompleted, todayTotal, commuteLogs.size) {
        listOf(
            FamilyAchievement(
                title = "Clean Air Starter",
                description = "Complete your first protective daily action",
                unlocked = totalCompletedAll >= 1,
                progressText = "${totalCompletedAll.coerceAtMost(1)}/1"
            ),
            FamilyAchievement(
                title = "Full Day Guardian",
                description = "Check off 100% of today's family plan",
                unlocked = todayCompleted >= todayTotal && todayTotal > 0,
                progressText = "$todayCompleted/$todayTotal"
            ),
            FamilyAchievement(
                title = "Eco Commute Logger",
                description = "Log at least 1 lower-emission commute trip",
                unlocked = commuteLogs.isNotEmpty(),
                progressText = "${commuteLogs.size.coerceAtMost(1)}/1"
            ),
            FamilyAchievement(
                title = "Routine Builder",
                description = "Reach 10 completed family air actions",
                unlocked = totalCompletedAll >= 10,
                progressText = "${totalCompletedAll.coerceAtMost(10)}/10"
            )
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "IMPACT & CONSISTENCY ANALYTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyPrimary
                )
                Text(
                    text = "Family Insights",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }

        // Illustrated Clean Air Impact Hero
        item {
            IllustratedBannerCard(
                imageRes = R.drawable.img_clean_air_hero_1795996627788,
                contentDescription = "Sunlit eco-friendly urban neighborhood with clean air currents",
                badgeText = "TRANSPARENT PROGRESS",
                title = "Small daily choices add up for your family",
                subtitle = "$totalCompletedAll completed actions • ${commuteLogs.size} commute choice(s) logged",
                height = 148.dp
            )
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PremiumCard(modifier = Modifier.weight(1f), containerColor = PastelSky.copy(alpha = 0.72f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AqiGood, modifier = Modifier.size(18.dp))
                            Text("Today's Plan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "$todayPct%",
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                            color = SkyPrimary
                        )
                        Text(
                            text = "$todayCompleted of ${todayActions.size} completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PremiumCard(modifier = Modifier.weight(1f), containerColor = PastelMint.copy(alpha = 0.72f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Eco, contentDescription = null, tint = TealTertiary, modifier = Modifier.size(18.dp))
                            Text("Est. CO₂ Avoided", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (commuteLogs.isEmpty()) "--" else "${String.format(Locale.US, "%.2f", totalCo2SavedKg)} kg",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                            color = TealTertiary
                        )
                        Text(
                            text = if (commuteLogs.isEmpty()) {
                                "Log trips to estimate"
                            } else {
                                "${commuteLogs.size} trip(s) • ${String.format(Locale.US, "%.1f", totalLoggedKm)} km"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Visual Family Achievements Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Family Achievements",
                    subtitle = "${achievements.count { it.unlocked }} of ${achievements.size} unlocked from your real activity"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(achievements) { badge ->
                        Surface(
                            color = if (badge.unlocked) PastelAmber else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (badge.unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.width(172.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = badge.progressText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (badge.unlocked) AqiGood else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(badge.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = badge.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Action Consistency Chart with Weekly / Monthly Toggle
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null, tint = SkyPrimary)
                            Text("Action Consistency", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InsightsRange.entries.forEach { range ->
                            FilterChip(
                                selected = selectedRange == range,
                                onClick = { selectedRange = range },
                                label = { Text(range.label) }
                            )
                        }
                    }

                    Text(
                        text = "$totalCompletedAll completed actions across ${groupedByDate.size} tracked day(s) in ${selectedRange.label.lowercase(Locale.US)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (chartData.isEmpty()) {
                        Text(
                            text = "Complete steps in your Daily Action Plan to populate your family consistency graph.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        WeeklyConsistencyChart(dayLabelsAndPercents = chartData)
                    }
                }
            }
        }

        // Commute Emissions Log Section
        item {
            SectionHeader(
                title = "Commute Decisions & Emissions Log",
                subtitle = "Log alternative trips to estimate avoided direct vehicle tailpipe CO₂",
                actionLabel = "+ Log Trip",
                onActionClick = { showLogDialog = true }
            )
        }

        if (commuteLogs.isEmpty()) {
            item {
                PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("No commute trips logged yet", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Avoided tailpipe emissions are only calculated when you enter real trip details (chosen mode, replaced baseline mode, and distance).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showLogDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("log_commute_trip_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_log_commute), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log a Commute Choice")
                        }
                    }
                }
            }
        } else {
            items(commuteLogs, key = { it.id }) { log ->
                PremiumCard {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${log.chosenMode.label} instead of ${log.baselineMode.label}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${log.dateKey} • ${String.format(Locale.US, "%.1f", log.distanceKm)} km • Est. ${String.format(Locale.US, "%.2f", log.estimatedCo2SavedKg)} kg tailpipe CO₂ avoided",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = TealTertiary
                            )
                            if (log.note.isNotBlank()) {
                                Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteCommuteLog(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete trip log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Transparent Methodology & Scientific Boundaries Card
        item {
            PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = SkyPrimary)
                        Text("Estimation Methodology & Disclosures", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Formula: Est. Avoided Tailpipe CO₂ (kg) = max(0, Baseline Factor − Chosen Mode Factor) × Trip Distance (km)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = "• Representative per-passenger-km direct exhaust factors: Car 0.192 kg/km, Motorcycle 0.095 kg/km, Public Transit 0.055 kg/km, Walking & Cycling 0.000 kg/km.\n• Important distinction: Avoided tailpipe emissions reflect community output and are NOT the same as reduced personal pollution exposure.\n• No measured clinical or health improvements are claimed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showLogDialog) {
        LogCommuteDialog(
            defaultBaseline = profile.primaryCommuteMode,
            defaultDistanceKm = profile.commuteDistanceKm,
            onConfirm = { chosen, baseline, dist, note ->
                onLogCommute(chosen, baseline, dist, note)
                showLogDialog = false
            },
            onDismiss = { showLogDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogCommuteDialog(
    defaultBaseline: CommuteMode,
    defaultDistanceKm: Double,
    onConfirm: (CommuteMode, CommuteMode, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var chosenMode by remember { mutableStateOf(CommuteMode.PUBLIC_TRANSIT) }
    var baselineMode by remember { mutableStateOf(defaultBaseline) }
    var distanceKm by remember { mutableDoubleStateOf(defaultDistanceKm) }
    var note by remember { mutableStateOf("") }

    val previewSaved = ((baselineMode.tailpipeCo2KgPerKm - chosenMode.tailpipeCo2KgPerKm) * distanceKm)
        .coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Commute Decision") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mode You Used", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommuteMode.entries.forEach { mode ->
                        FilterChip(
                            selected = chosenMode == mode,
                            onClick = { chosenMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Instead Of (Baseline)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommuteMode.entries.forEach { mode ->
                        FilterChip(
                            selected = baselineMode == mode,
                            onClick = { baselineMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text(
                    text = "Distance: ${String.format(Locale.US, "%.1f", distanceKm)} km",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = distanceKm.toFloat(),
                    onValueChange = { distanceKm = (it * 2).roundToInt() / 2.0 },
                    valueRange = 0.5f..35f
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(100) },
                    label = { Text("Optional Note") },
                    placeholder = { Text("e.g., Morning school drop-off via bus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Estimate: ${String.format(Locale.US, "%.2f", previewSaved)} kg direct tailpipe CO₂ avoided",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TealTertiary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(chosenMode, baselineMode, distanceKm, note) },
                modifier = Modifier.testTag("confirm_log_commute_button")
            ) {
                Text("Save Trip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
