package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.components.TastefulSupportCard
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import java.time.LocalTime

private data class TimeOfDaySunnahSuggestion(
    val momentLabel: String,
    val title: String,
    val subtitle: String,
    val mode: RunMode
)

private fun resolveTimeOfDaySuggestion(hour: Int): TimeOfDaySunnahSuggestion = when (hour) {
    in 4..10 -> TimeOfDaySunnahSuggestion(
        momentLabel = "MORNING RECOMMENDATION",
        title = "Plant a Garden · 33 Beads",
        subtitle = "Start your morning calm and grow 1 tree in My Oasis",
        mode = RunMode.PLANT_GARDEN_33
    )
    in 11..16 -> TimeOfDaySunnahSuggestion(
        momentLabel = "MIDDAY RECOMMENDATION",
        title = "Tasbih Fatimah · 33 · 33 · 34",
        subtitle = "SubhanAllah, Alhamdulillah, Allahu Akbar",
        mode = RunMode.TASBIH_FATIMAH
    )
    in 17..20 -> TimeOfDaySunnahSuggestion(
        momentLabel = "EVENING RECOMMENDATION",
        title = "100× Istighfar",
        subtitle = "Seek forgiveness as twilight mist clears into dawn",
        mode = RunMode.ISTIGHFAR_100
    )
    else -> TimeOfDaySunnahSuggestion(
        momentLabel = "NIGHTLY SUNNAH",
        title = "Tasbih Fatimah · 33 · 33 · 34",
        subtitle = "Peaceful remembrance before rest",
        mode = RunMode.TASBIH_FATIMAH
    )
}

/**
 * Clean, Minimal Home Hub (Light & Dark Mode):
 * - No permanent Male/Female & Robe Color bar cluttering Home (lives in Onboarding & Settings!).
 * - Optional compact "Scene & Weather" pill lets users switch between Courtyard, Open Desert, Meadow, Oasis,
 *   Day/Night, Rain, Windy, Spring, Winter, or Summer right before starting a run!
 */
@Composable
fun HomeHubScreen(
    progress: DailyProgressSummary,
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit = {},
    onStartRun: (RunMode) -> Unit,
    onStartGuidedTourRun: () -> Unit = {},
    onSelectEndlessDhikr: (DhikrPhrase) -> Unit,
    onOpenHadith: (DhikrPhrase?) -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    var plantGarden100Selected by remember { mutableStateOf(false) }
    var showScenePicker by remember { mutableStateOf(false) }
    val suggestion = remember { resolveTimeOfDaySuggestion(LocalTime.now().hour) }

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(enterProgress.value)
            .graphicsLayer { translationY = (1f - enterProgress.value) * 14f }
    ) {
        // 1. Open, Serene 3D Showcase Window (~34% height — zero Male/Female clutter!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.34f)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border)
                ) {
                    Text(
                        text = "Tasbih Run",
                        color = c.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopActionChip(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        label = "Hadith",
                        tint = c.emeraldBrand,
                        onClick = { onOpenHadith(null) }
                    )
                    TopActionChip(
                        icon = Icons.Rounded.Explore,
                        label = "Tour",
                        tint = c.amberGold,
                        onClick = onStartGuidedTourRun
                    )
                    TopActionChip(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        label = null,
                        contentDesc = "Welcome Setup",
                        tint = c.inkPrimary,
                        onClick = onReplayOnboarding
                    )
                }
            }

            // Quiet, optional 1-tap "Scene & Weather" pill tucked neatly at bottom-right of 3D preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = c.card,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, if (showScenePicker) c.emeraldBrand else c.border),
                onClick = { showScenePicker = !showScenePicker },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Landscape,
                        contentDescription = null,
                        tint = c.emeraldBrand,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${settings.preferredEnvironment.label} · ${settings.weatherMood.label}",
                        color = c.inkPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Solid Architectural Sheet (Light Alabaster OR High-Contrast Dark Obsidian!)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = c.bg,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.66f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Optional Expandable World & Weather Quick Picker
                    item {
                        AnimatedVisibility(
                            visible = showScenePicker,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(140))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = c.card,
                                border = BorderStroke(1.dp, c.emeraldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "WHERE WOULD YOU LIKE TO RUN?",
                                        color = c.emeraldBrand,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        RunEnvironmentChoice.entries.forEach { env ->
                                            val sel = settings.preferredEnvironment == env
                                            FilterChip(
                                                selected = sel,
                                                onClick = { onUpdateSettings { it.copy(preferredEnvironment = env) } },
                                                label = { Text(env.label, fontSize = 11.5.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = c.emeraldBrand,
                                                    selectedLabelColor = c.onEmerald,
                                                    containerColor = c.surfaceSubtle,
                                                    labelColor = c.inkPrimary
                                                ),
                                                border = null
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "ATMOSPHERE, WEATHER & SEASON",
                                        color = c.amberGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        RunWeatherMood.entries.forEach { mood ->
                                            val sel = settings.weatherMood == mood
                                            FilterChip(
                                                selected = sel,
                                                onClick = { onUpdateSettings { it.copy(weatherMood = mood) } },
                                                label = { Text(mood.label, fontSize = 11.5.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = c.amberGold,
                                                    selectedLabelColor = c.onAmber,
                                                    containerColor = c.surfaceSubtle,
                                                    labelColor = c.inkPrimary
                                                ),
                                                border = null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Clean 3-Stat Summary Strip
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = c.card,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SummaryStatCell(
                                    label = "Today",
                                    value = "${progress.todayAdhkarCount} beads",
                                    accent = c.emeraldBrand
                                )
                                VerticalSheetDivider()
                                SummaryStatCell(
                                    label = "Daily Streak",
                                    value = "${progress.currentStreakDays} day${if (progress.currentStreakDays == 1) "" else "s"}",
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    accent = c.amberGold
                                )
                                VerticalSheetDivider()
                                SummaryStatCell(
                                    label = "My Oasis",
                                    value = "${progress.plantedItemsCount} planted",
                                    icon = Icons.Rounded.Park,
                                    accent = c.emeraldBrand
                                )
                            }
                        }
                    }

                    // Recommended Quick-Start Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = c.emeraldBrand,
                            onClick = { onStartRun(suggestion.mode) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.momentLabel,
                                        color = c.onEmerald.copy(alpha = 0.85f),
                                        fontSize = 10.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = suggestion.title,
                                        color = c.onEmerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = suggestion.subtitle,
                                        color = c.onEmerald.copy(alpha = 0.90f),
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.card
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Start",
                                            tint = c.emeraldBrand,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "Start",
                                            color = c.emeraldBrand,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "CHOOSE A DHIKR SESSION",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.inkSecondary,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }

                    item {
                        CleanSessionCard(
                            title = RunMode.TASBIH_FATIMAH.title,
                            badge = "33 · 33 · 34",
                            arabicLine = "سُبْحَانَ اللَّهِ · الْحَمْدُ لِلَّهِ · اللَّهُ أَكْبَرُ",
                            plainSubtitle = "Glory to Allah · Praise to Allah · Allah is Greatest",
                            badgeBg = c.amberSoft,
                            badgeText = c.amberGold,
                            onClick = { onStartRun(RunMode.TASBIH_FATIMAH) }
                        )
                    }

                    item {
                        val chosenGardenMode = if (plantGarden100Selected) {
                            RunMode.PLANT_GARDEN_100
                        } else {
                            RunMode.PLANT_GARDEN_33
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = c.card,
                            border = BorderStroke(1.dp, c.emeraldBorder),
                            onClick = { onStartRun(chosenGardenMode) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Plant a Garden",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.inkPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = c.emeraldSoft
                                            ) {
                                                Text(
                                                    text = "+1 Oasis Seed",
                                                    color = c.emeraldBrand,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI.arabic,
                                            fontSize = 15.5.sp,
                                            fontFamily = FontFamily.Serif,
                                            color = c.inkPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(top = 3.dp)
                                        )
                                        Text(
                                            text = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI.englishMeaning,
                                            fontSize = 12.sp,
                                            color = c.inkSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    PlayCircleIcon(tintBg = c.emeraldBrand, iconTint = c.onEmerald)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !plantGarden100Selected,
                                        onClick = { plantGarden100Selected = false },
                                        label = { Text("33 Beads (Quick)", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = c.emeraldBrand,
                                            selectedLabelColor = c.onEmerald,
                                            containerColor = c.surfaceSubtle,
                                            labelColor = c.inkPrimary
                                        ),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = plantGarden100Selected,
                                        onClick = { plantGarden100Selected = true },
                                        label = { Text("100 Beads (Full)", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = c.emeraldBrand,
                                            selectedLabelColor = c.onEmerald,
                                            containerColor = c.surfaceSubtle,
                                            labelColor = c.inkPrimary
                                        ),
                                        border = null
                                    )
                                }
                            }
                        }
                    }

                    item {
                        CleanSessionCard(
                            title = RunMode.ALHAMDULILLAH_100.title,
                            badge = "100 beads",
                            arabicLine = DhikrPhrase.ALHAMDULILLAH.arabic,
                            plainSubtitle = DhikrPhrase.ALHAMDULILLAH.englishMeaning,
                            badgeBg = c.surfaceSubtle,
                            badgeText = c.inkPrimary,
                            onClick = { onStartRun(RunMode.ALHAMDULILLAH_100) }
                        )
                    }

                    item {
                        CleanSessionCard(
                            title = RunMode.ISTIGHFAR_100.title,
                            badge = "100 beads",
                            arabicLine = DhikrPhrase.ASTAGHFIRULLAH.arabic,
                            plainSubtitle = "${DhikrPhrase.ASTAGHFIRULLAH.englishMeaning} · Morning mist clears as you count",
                            badgeBg = c.surfaceSubtle,
                            badgeText = c.inkPrimary,
                            onClick = { onStartRun(RunMode.ISTIGHFAR_100) }
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = c.card,
                            border = BorderStroke(1.dp, c.border),
                            onClick = { onStartRun(RunMode.ENDLESS_SERENITY) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Free Flow (No Limit)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.inkPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = c.amberSoft
                                            ) {
                                                Text(
                                                    text = "Open",
                                                    color = c.amberGold,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Count at your own pace: ${settings.endlessChosenDhikr.englishMeaning}",
                                            fontSize = 12.sp,
                                            color = c.inkSecondary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    PlayCircleIcon(tintBg = c.emeraldBrand, iconTint = c.onEmerald)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DhikrPhrase.entries.forEach { phrase ->
                                        val selected = phrase == settings.endlessChosenDhikr
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectEndlessDhikr(phrase) },
                                            label = { Text(phrase.displayTitle, fontSize = 11.5.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = c.emeraldBrand,
                                                selectedLabelColor = c.onEmerald,
                                                containerColor = c.surfaceSubtle,
                                                labelColor = c.inkPrimary
                                            ),
                                            border = null
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        TastefulSupportCard(onSupportClick = onSupportClick)
                    }
                }

                AndalusianBottomNavBar(
                    current = AppDestination.HOME_HUB,
                    onNavigate = onNavigate
                )
            }
        }
    }
}

@Composable
private fun TopActionChip(
    icon: ImageVector,
    label: String?,
    contentDesc: String? = label,
    tint: Color,
    onClick: () -> Unit
) {
    val c = TasbihTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.card,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, c.border),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = if (label != null) 10.dp else 9.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    color = c.inkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCell(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector? = null
) {
    val c = TasbihTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = c.inkSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = value,
                color = c.inkPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun VerticalSheetDivider() {
    val c = TasbihTheme.colors
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(c.divider)
    )
}

@Composable
private fun CleanSessionCard(
    title: String,
    badge: String,
    arabicLine: String,
    plainSubtitle: String,
    badgeBg: Color,
    badgeText: Color,
    onClick: () -> Unit
) {
    val c = TasbihTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isPressed) c.surfaceSubtle else c.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPressed) c.emeraldBrand else c.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badge,
                            color = badgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = arabicLine,
                    fontSize = 15.5.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    color = c.inkPrimary,
                    modifier = Modifier.padding(top = 3.dp)
                )
                Text(
                    text = plainSubtitle,
                    fontSize = 12.sp,
                    color = c.inkSecondary,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            PlayCircleIcon(tintBg = c.emeraldBrand, iconTint = c.onEmerald)
        }
    }
}

@Composable
private fun PlayCircleIcon(tintBg: Color, iconTint: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(tintBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Start Session",
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AndalusianBottomNavBar(
    current: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    Surface(
        color = c.card,
        border = BorderStroke(1.dp, c.divider),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem("Home", Icons.Rounded.Home, current == AppDestination.HOME_HUB) {
                onNavigate(AppDestination.HOME_HUB)
            }
            NavTabItem("My Oasis", Icons.Rounded.Spa, current == AppDestination.PERSONAL_SANCTUARY) {
                onNavigate(AppDestination.PERSONAL_SANCTUARY)
            }
            NavTabItem("Progress", Icons.Rounded.Timeline, current == AppDestination.PROGRESS_STREAKS) {
                onNavigate(AppDestination.PROGRESS_STREAKS)
            }
            NavTabItem("Settings", Icons.Rounded.Settings, current == AppDestination.SETTINGS) {
                onNavigate(AppDestination.SETTINGS)
            }
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = TasbihTheme.colors
    val tint = if (selected) c.emeraldBrand else c.inkSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.emeraldSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
