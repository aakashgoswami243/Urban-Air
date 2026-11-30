package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AgeGroup
import com.example.data.model.CookingVentilation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyProfile
import com.example.data.model.IndoorTrigger
import com.example.data.model.VentilationType
import com.example.ui.components.PremiumCard
import com.example.ui.components.ScreenBackHeader
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SkyPrimary
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPrivacyScreen(
    profile: FamilyProfile,
    onBack: () -> Unit,
    onSaveProfile: (FamilyProfile) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRerunOnboarding: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenBackHeader(
                eyebrow = "Preferences & Control",
                title = "Settings & Privacy",
                onBack = onBack
            )
        }

        // Location & Permissions Management
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SkyPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Location & Permissions", style = MaterialTheme.typography.titleMedium)
                            Text(profile.toCityOption().displayLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = "Approximate location is optional and used only to match your city to Open-Meteo AQI & weather. Manual search always works without GPS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenCityPicker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Change City")
                        }
                        OutlinedButton(
                            onClick = onRequestLocationPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Detect GPS")
                        }
                    }
                }
            }
        }

        // Family Profile & Members Management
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Family Profile (${profile.familySize} members)", style = MaterialTheme.typography.titleMedium)
                            Text("Age groups only — no medical records collected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = { showAddMemberDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_family_member_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_member), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    profile.members.forEach { member ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = SkyPrimary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${member.name} • ${member.ageGroup.label}", style = MaterialTheme.typography.titleSmall)
                                    Text(member.primaryActivity, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        val updated = profile.members.filterNot { it.id == member.id }
                                        onSaveProfile(profile.copy(members = updated, familySize = updated.size.coerceAtLeast(1)))
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_remove_member),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Schedule & Home Air Settings
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Daily Schedule & Indoor Setup", style = MaterialTheme.typography.titleMedium)

                    var morning by remember(profile.morningCommuteTime) { mutableStateOf(profile.morningCommuteTime) }
                    var outdoorTime by remember(profile.outdoorActivityTime) { mutableStateOf(profile.outdoorActivityTime) }
                    var outdoorType by remember(profile.outdoorActivityType) { mutableStateOf(profile.outdoorActivityType) }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = morning,
                            onValueChange = { morning = it.take(24) },
                            label = { Text("Morning Leave") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = outdoorTime,
                            onValueChange = { outdoorTime = it.take(24) },
                            label = { Text("Outdoor Play") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = outdoorType,
                        onValueChange = { outdoorType = it.take(48) },
                        label = { Text("Outdoor Activity") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "One-Way Commute Distance: ${String.format(Locale.US, "%.1f", profile.commuteDistanceKm)} km",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = profile.commuteDistanceKm.toFloat(),
                        onValueChange = { onSaveProfile(profile.copy(commuteDistanceKm = (it * 2).roundToInt() / 2.0)) },
                        valueRange = 1f..30f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HEPA Air Purifier", style = MaterialTheme.typography.titleSmall)
                            Text("Personalizes indoor room tips", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = profile.hasAirPurifier,
                            onCheckedChange = { enabled ->
                                onSaveProfile(profile.copy(hasAirPurifier = enabled, purifierRoomCount = if (enabled) 1 else 0))
                            }
                        )
                    }

                    Text("Home Ventilation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VentilationType.entries.forEach { v ->
                            FilterChip(
                                selected = profile.ventilationType == v,
                                onClick = { onSaveProfile(profile.copy(ventilationType = v)) },
                                label = { Text(v.label) }
                            )
                        }
                    }

                    Text("Kitchen Exhaust", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CookingVentilation.entries.forEach { c ->
                            FilterChip(
                                selected = profile.cookingVentilation == c,
                                onClick = { onSaveProfile(profile.copy(cookingVentilation = c)) },
                                label = { Text(c.label) }
                            )
                        }
                    }

                    Text("Indoor Pollution Triggers", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IndoorTrigger.entries.forEach { trig ->
                            val active = trig in profile.indoorTriggers
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = if (active) profile.indoorTriggers - trig else profile.indoorTriggers + trig
                                    onSaveProfile(profile.copy(indoorTriggers = next))
                                },
                                label = { Text(trig.label) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                profile.copy(
                                    morningCommuteTime = morning.trim().ifBlank { "07:45 AM" },
                                    outdoorActivityTime = outdoorTime.trim().ifBlank { "06:00 PM" },
                                    outdoorActivityType = outdoorType.trim().ifBlank { "Evening park walk" }
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_routine_button")
                    ) {
                        Text("Save Schedule Changes")
                    }
                }
            }
        }

        // Notification Settings Shortcut
        item {
            PremiumCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = SkyPrimary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Settings", style = MaterialTheme.typography.titleSmall)
                        Text("Manage AQI thresholds, weather alerts & reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onOpenNotifications, shape = RoundedCornerShape(12.dp)) {
                        Text("Open")
                    }
                }
            }
        }

        // Data Privacy & Local Data Management
        item {
            PremiumCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = SkyPrimary)
                        Text("Data Privacy & Local Storage", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "• Family routines, checklists, and commute logs stay locally in on-device Room storage.\n• Zero hardcoded API keys — Gemini requests are authenticated via Firebase AI Logic & App Check.\n• Only necessary routine context is shared with Gemini when you explicitly ask the AI Assistant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Save Routine Locally", style = MaterialTheme.typography.titleSmall)
                            Text("Disable to keep session ephemeral", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = profile.localStorageConsent,
                            onCheckedChange = { enabled ->
                                onSaveProfile(profile.copy(localStorageConsent = enabled))
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onRerunOnboarding,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-run Family Onboarding")
                    }

                    OutlinedButton(
                        onClick = { showClearConfirmDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_local_data_button")
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Local Data")
                    }
                }
            }
        }

        // About Urban Air
        item {
            PremiumCard(containerColor = PastelSky.copy(alpha = 0.72f)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_nature_breeze_1795997980206),
                        contentDescription = "Urban Air emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(16.dp))
                            Text("About Urban Air", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • Android Native (Jetpack Compose)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyPrimary
                        )
                        Text(
                            text = "Live AQI & weather via Open-Meteo (CAMS/NOAA). Conversational AI powered securely via Firebase AI Logic & App Check.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showAddMemberDialog) {
        AddMemberModal(
            onAdd = { member ->
                onSaveProfile(
                    profile.copy(
                        members = profile.members + member,
                        familySize = (profile.members.size + 1).coerceAtLeast(profile.familySize)
                    )
                )
                showAddMemberDialog = false
            },
            onDismiss = { showAddMemberDialog = false }
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear All Local Data?") },
            text = {
                Text("This permanently deletes your locally stored family profile, daily action logs, commute logs, and alert settings from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMemberModal(
    onAdd: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(AgeGroup.CHILD) }
    var activity by remember { mutableStateOf("School & outdoor play") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Family Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Name or Role") },
                    placeholder = { Text("e.g., Aarav, Mom, Dada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Age Group", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgeGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = activity,
                    onValueChange = { activity = it.take(48) },
                    label = { Text("Daily Routine") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { selectedGroup.label.substringBefore(" ") }
                    onAdd(
                        FamilyMember(
                            id = UUID.randomUUID().toString(),
                            name = cleanName,
                            ageGroup = selectedGroup,
                            primaryActivity = activity.trim().ifBlank { "Daily routine" }
                        )
                    )
                }
            ) {
                Text("Add Member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
