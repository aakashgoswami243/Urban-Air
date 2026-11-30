package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgeGroup
import com.example.data.model.CityOption
import com.example.data.model.CommuteMode
import com.example.data.model.CookingVentilation
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyProfile
import com.example.data.model.IndoorTrigger
import com.example.data.model.VentilationType
import com.example.ui.components.PremiumCard
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelSky
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    initialProfile: FamilyProfile,
    featuredCities: List<CityOption>,
    citySearchResults: List<CityOption>,
    isSearchingCity: Boolean,
    onSearchCity: (String) -> Unit,
    onRequestLocation: () -> Unit,
    onComplete: (FamilyProfile) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var draft by remember(initialProfile) { mutableStateOf(initialProfile) }
    var cityQuery by remember { mutableStateOf("") }

    val totalSteps = 4

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PastelSky, MaterialTheme.colorScheme.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top step indicator with animated capsule pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalSteps) { index ->
                        val isActive = index == step
                        val isCompleted = index < step
                        val width by animateDpAsState(
                            targetValue = if (isActive) 28.dp else 10.dp,
                            label = "pill_w_$index"
                        )
                        val color by animateColorAsState(
                            targetValue = when {
                                isActive -> MaterialTheme.colorScheme.primary
                                isCompleted -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.outline
                            },
                            label = "pill_c_$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${step + 1}/$totalSteps",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = { onComplete(draft.copy(onboardingCompleted = true)) },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        0 -> WelcomeStep(
                            consentEnabled = draft.localStorageConsent,
                            onConsentChange = { draft = draft.copy(localStorageConsent = it) }
                        )

                        1 -> LocationStep(
                            selectedCity = draft.toCityOption(),
                            query = cityQuery,
                            featuredCities = featuredCities,
                            searchResults = citySearchResults,
                            isSearching = isSearchingCity,
                            onQueryChange = {
                                cityQuery = it
                                onSearchCity(it)
                            },
                            onSelectCity = { c ->
                                draft = draft.copy(
                                    cityName = c.name,
                                    adminArea = c.adminArea,
                                    country = c.country,
                                    latitude = c.latitude,
                                    longitude = c.longitude
                                )
                            },
                            onRequestLocation = onRequestLocation
                        )

                        2 -> FamilyRoutineStep(
                            draft = draft,
                            onUpdate = { draft = it }
                        )

                        3 -> IndoorSetupStep(
                            draft = draft,
                            onUpdate = { draft = it }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Friendly bottom action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_back_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            onComplete(draft.copy(onboardingCompleted = true))
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (step < totalSteps - 1) "Continue" else "Start Exploring")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        if (step < totalSteps - 1) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    consentEnabled: Boolean,
    onConsentChange: (Boolean) -> Unit
) {
    Image(
        painter = painterResource(id = R.drawable.img_indian_family_park_1795997976809),
        contentDescription = "Happy Indian family walking in a clean sunlit urban park",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    )

    Text(
        text = "Cleaner daily routines for your whole family.",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground
    )

    Text(
        text = "Urban Air combines live Open-Meteo air quality & weather data with your Gemini family companion to guide park play, school commutes, and fresh indoor air.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    PremiumCard(containerColor = PastelMint.copy(alpha = 0.72f)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "Private & On-Device by Design",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Only practical routine preferences are collected — never medical diagnoses or sensitive records. You stay in complete control.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keep family profile saved on device",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Stored locally in Room; clear anytime in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = consentEnabled,
                    onCheckedChange = onConsentChange,
                    modifier = Modifier.testTag("onboarding_storage_consent_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationStep(
    selectedCity: CityOption,
    query: String,
    featuredCities: List<CityOption>,
    searchResults: List<CityOption>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityOption) -> Unit,
    onRequestLocation: () -> Unit
) {
    Image(
        painter = painterResource(id = R.drawable.img_smart_commute_city_1795997980111),
        contentDescription = "Sunlit neighborhood map illustration with clean air currents",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    )

    Text(
        text = "Choose your home city",
        style = MaterialTheme.typography.headlineMedium
    )

    // Clear Location Permission Explanation Card
    PremiumCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Why we ask for approximate city location", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Optional approximate location helps detect your city for live Open-Meteo AQI & weather. You can search manually instead without granting GPS access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    PremiumCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text("Selected City", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(selectedCity.displayLabel, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text("Search city worldwide") },
        placeholder = { Text("Bharuch, Mumbai, New Delhi, London...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_city_search")
    )

    OutlinedButton(
        onClick = onRequestLocation,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Detect Approximate City Location")
    }

    if (isSearching) {
        Text("Searching Open-Meteo cities...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }

    val options = if (query.trim().length >= 2 && searchResults.isNotEmpty()) searchResults else featuredCities
    Text(
        text = if (query.trim().length >= 2) "Search Matches" else "Popular Cities",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { city ->
            val selected = city.name.equals(selectedCity.name, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = { onSelectCity(city) },
                label = { Text(city.name) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyRoutineStep(
    draft: FamilyProfile,
    onUpdate: (FamilyProfile) -> Unit
) {
    Text(
        text = "Who is in your household?",
        style = MaterialTheme.typography.headlineMedium
    )
    Text(
        text = "Age-based personalization helps tailor children's park hours, school drop-offs, and calmer windows for older adults.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    PremiumCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Household Size: ${draft.familySize} member(s)", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = draft.familySize.toFloat(),
                onValueChange = { v -> onUpdate(draft.copy(familySize = v.roundToInt().coerceIn(1, 10))) },
                valueRange = 1f..8f,
                steps = 6
            )

            Text("Select Age Groups", style = MaterialTheme.typography.titleSmall)
            AgeGroup.entries.forEach { group ->
                val hasGroup = draft.members.any { it.ageGroup == group }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasGroup) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (hasGroup) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val updatedMembers = if (hasGroup) {
                                draft.members.filterNot { it.ageGroup == group }
                            } else {
                                draft.members + FamilyMember(
                                    id = "ob_${group.name}",
                                    name = group.label.substringBefore(" "),
                                    ageGroup = group,
                                    primaryActivity = when (group) {
                                        AgeGroup.CHILD -> "School & evening park play"
                                        AgeGroup.TEEN -> "School & outdoor sports"
                                        AgeGroup.ADULT -> "Work commute"
                                        AgeGroup.OLDER_ADULT -> "Morning neighborhood walk"
                                    }
                                )
                            }
                            onUpdate(draft.copy(members = updatedMembers))
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.label, style = MaterialTheme.typography.titleSmall)
                            Text(group.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (hasGroup) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    PremiumCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Primary Commute & Timings", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommuteMode.entries.forEach { mode ->
                    FilterChip(
                        selected = draft.primaryCommuteMode == mode,
                        onClick = { onUpdate(draft.copy(primaryCommuteMode = mode)) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text(
                text = "Typical One-Way Distance: ${String.format(Locale.US, "%.1f", draft.commuteDistanceKm)} km",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = draft.commuteDistanceKm.toFloat(),
                onValueChange = { onUpdate(draft.copy(commuteDistanceKm = (it * 2).roundToInt() / 2.0)) },
                valueRange = 1f..30f
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.morningCommuteTime,
                    onValueChange = { onUpdate(draft.copy(morningCommuteTime = it.take(24))) },
                    label = { Text("Morning Leave") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.outdoorActivityTime,
                    onValueChange = { onUpdate(draft.copy(outdoorActivityTime = it.take(24))) },
                    label = { Text("Outdoor Play") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndoorSetupStep(
    draft: FamilyProfile,
    onUpdate: (FamilyProfile) -> Unit
) {
    Image(
        painter = painterResource(id = R.drawable.img_indoor_home_air_1795997978367),
        contentDescription = "Happy Indian family relaxing in a sunlit fresh-air living room",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    )

    Text(
        text = "Your home air setup",
        style = MaterialTheme.typography.headlineMedium
    )
    Text(
        text = "Helps us give practical ventilation timing, cooking smoke capture, and HEPA purifier advice.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    PremiumCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Primary Home Ventilation", style = MaterialTheme.typography.titleSmall)
            VentilationType.entries.forEach { vType ->
                val selected = draft.ventilationType == vType
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onUpdate(draft.copy(ventilationType = vType)) }
                ) {
                    Text(
                        text = vType.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("HEPA Air Purifier Available?", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Personalizes bedroom and living-room guidance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.hasAirPurifier,
                    onCheckedChange = { enabled ->
                        onUpdate(
                            draft.copy(
                                hasAirPurifier = enabled,
                                purifierRoomCount = if (enabled) draft.purifierRoomCount.coerceAtLeast(1) else 0
                            )
                        )
                    }
                )
            }

            Text("Kitchen Exhaust", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CookingVentilation.entries.forEach { cType ->
                    FilterChip(
                        selected = draft.cookingVentilation == cType,
                        onClick = { onUpdate(draft.copy(cookingVentilation = cType)) },
                        label = { Text(cType.label) }
                    )
                }
            }

            Text("Indoor Factors to Watch", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndoorTrigger.entries.forEach { trigger ->
                    val selected = trigger in draft.indoorTriggers
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) draft.indoorTriggers - trigger else draft.indoorTriggers + trigger
                            onUpdate(draft.copy(indoorTriggers = next))
                        },
                        label = { Text(trigger.label) }
                    )
                }
            }
        }
    }
}
