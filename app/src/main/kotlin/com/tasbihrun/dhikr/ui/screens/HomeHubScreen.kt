package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

data class HeroRunLaunchInfo(
    val mode: RunMode,
    val displayTitle: String,
    val englishMeaning: String,
    val startRectInRoot: Rect
)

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
        subtitle = "Start your morning calm and earn +1 Oasis Seed",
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

private fun initialPhraseForMode(mode: RunMode, endlessChosen: DhikrPhrase): DhikrPhrase = when (mode) {
    RunMode.TASBIH_FATIMAH -> DhikrPhrase.SUBHANALLAH
    RunMode.ALHAMDULILLAH_100 -> DhikrPhrase.ALHAMDULILLAH
    RunMode.ISTIGHFAR_100 -> DhikrPhrase.ASTAGHFIRULLAH
    RunMode.PLANT_GARDEN_33, RunMode.PLANT_GARDEN_100 -> DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI
    RunMode.ENDLESS_SERENITY -> endlessChosen
}

/**
 * Clean, Tactile Home Hub (Light & Dark Mode):
 * - Always-visible yet 1-tap minimizable "World & Weather" dropdown container with rotating downward chevron.
 * - Tapping any Dhikr session thickens & highlights the container border to show selection, then launches
 *   a shared-element hero flight where the Dhikr title flies smoothly upward into the active running HUD!
 */
@Composable
fun HomeHubScreen(
    progress: DailyProgressSummary,
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit = {},
    onStartRun: (RunMode) -> Unit,
    onStartRunWithHero: ((HeroRunLaunchInfo) -> Unit)? = null,
    onStartGuidedTourRun: () -> Unit = {},
    onSelectEndlessDhikr: (DhikrPhrase) -> Unit,
    onOpenHadith: (DhikrPhrase?) -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val scope = rememberCoroutineScope()
    var plantGarden100Selected by remember { mutableStateOf(false) }
    // Visible by default so users immediately see Scene & Weather choices, yet collapsible with 1 tap!
    var sceneCardExpanded by remember { mutableStateOf(true) }
    var selectedLaunchingKey by remember { mutableStateOf<String?>(null) }
    val suggestion = remember { resolveTimeOfDaySuggestion(LocalTime.now().hour) }

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
    }

    fun triggerSessionLaunch(key: String, mode: RunMode, cardRect: Rect) {
        if (selectedLaunchingKey != null) return
        selectedLaunchingKey = key
        val phrase = initialPhraseForMode(mode, settings.endlessChosenDhikr)
        scope.launch {
            // Brief 185ms tactile beat so the thickened selected border & shape morph register clearly!
            delay(185L)
            if (onStartRunWithHero != null && cardRect.width > 0f) {
                onStartRunWithHero(
                    HeroRunLaunchInfo(
                        mode = mode,
                        displayTitle = phrase.displayTitle,
                        englishMeaning = phrase.englishMeaning,
                        startRectInRoot = cardRect
                    )
                )
            } else {
                onStartRun(mode)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(enterProgress.value)
            .graphicsLayer { translationY = (1f - enterProgress.value) * 14f }
    ) {
        // 1. Open, Serene 3D Showcase Window (~28% height)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.28f)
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
        }

        // 2. Solid Architectural Sheet
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = c.bg,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.72f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Always-Visible Yet Minimizable World & Weather Dropdown Card with Rotating Downward Chevron!
                    item {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (sceneCardExpanded) 180f else 0f,
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                            label = "sceneDropdownChevron"
                        )
                        val cardCorner by animateDpAsState(
                            targetValue = if (sceneCardExpanded) 20.dp else 16.dp,
                            animationSpec = tween(220),
                            label = "sceneDropdownCorner"
                        )
                        val borderCol by animateColorAsState(
                            targetValue = if (sceneCardExpanded) c.emeraldBorder else c.border,
                            animationSpec = tween(220),
                            label = "sceneDropdownBorder"
                        )

                        Surface(
                            shape = RoundedCornerShape(cardCorner),
                            color = c.card,
                            border = BorderStroke(if (sceneCardExpanded) 1.5.dp else 1.dp, borderCol),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Interactive Dropdown Header Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { sceneCardExpanded = !sceneCardExpanded }
                                        .padding(horizontal = 13.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(c.emeraldSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Landscape,
                                                contentDescription = null,
                                                tint = c.emeraldBrand,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "World & Weather",
                                                color = c.inkPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${settings.preferredEnvironment.label} · ${settings.weatherMood.label}",
                                                color = c.emeraldBrand,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.surfaceSubtle,
                                        border = BorderStroke(1.dp, c.border)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = if (sceneCardExpanded) "Minimize" else "Change",
                                                color = c.inkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = if (sceneCardExpanded) "Minimize World & Weather" else "Expand World & Weather",
                                                tint = c.inkPrimary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation }
                                            )
                                        }
                                    }
                                }

                                // Expandable Scene & Atmosphere Rows
                                AnimatedVisibility(
                                    visible = sceneCardExpanded,
                                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 13.dp, end = 13.dp, bottom = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RunEnvironmentChoice.entries.forEach { env ->
                                                MorphingChoiceChip(
                                                    label = env.label,
                                                    selected = settings.preferredEnvironment == env,
                                                    activeBg = c.emeraldBrand,
                                                    activeText = c.onEmerald,
                                                    onClick = { onUpdateSettings { it.copy(preferredEnvironment = env) } }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RunWeatherMood.entries.forEach { mood ->
                                                MorphingChoiceChip(
                                                    label = mood.label,
                                                    selected = settings.weatherMood == mood,
                                                    activeBg = c.amberGold,
                                                    activeText = c.onAmber,
                                                    onClick = { onUpdateSettings { it.copy(weatherMood = mood) } }
                                                )
                                            }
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
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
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

                    // Recommended Quick-Start Card with Thick Selection Border & Hero Fly-Up
                    item {
                        var bannerRect by remember { mutableStateOf(Rect.Zero) }
                        val isSelected = selectedLaunchingKey == "recommended"
                        val borderW by animateDpAsState(
                            targetValue = if (isSelected) 3.5.dp else 0.dp,
                            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                            label = "recBorderW"
                        )
                        val cornerR by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 20.dp,
                            animationSpec = tween(180),
                            label = "recCorner"
                        )
                        Surface(
                            shape = RoundedCornerShape(cornerR),
                            color = c.emeraldBrand,
                            border = if (borderW > 0.dp) BorderStroke(borderW, c.amberGold) else null,
                            onClick = { triggerSessionLaunch("recommended", suggestion.mode, bannerRect) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { bannerRect = it.boundsInRoot() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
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
                                    shape = RoundedCornerShape(if (isSelected) 18.dp else 14.dp),
                                    color = if (isSelected) c.amberGold else c.card
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            if (isSelected) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                                            contentDescription = "Start",
                                            tint = if (isSelected) c.onAmber else c.emeraldBrand,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isSelected) "Opening" else "Start",
                                            color = if (isSelected) c.onAmber else c.emeraldBrand,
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
                            modifier = Modifier.padding(top = 3.dp, start = 2.dp)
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
                            isSelected = selectedLaunchingKey == "fatimah",
                            onClick = { rect -> triggerSessionLaunch("fatimah", RunMode.TASBIH_FATIMAH, rect) }
                        )
                    }

                    item {
                        var gardenRect by remember { mutableStateOf(Rect.Zero) }
                        val chosenGardenMode = if (plantGarden100Selected) {
                            RunMode.PLANT_GARDEN_100
                        } else {
                            RunMode.PLANT_GARDEN_33
                        }
                        val isSelected = selectedLaunchingKey == "garden"
                        val borderW by animateDpAsState(
                            targetValue = if (isSelected) 3.2.dp else 1.2.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                            label = "gardenBorderW"
                        )
                        val cornerR by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 18.dp,
                            animationSpec = tween(180),
                            label = "gardenCorner"
                        )
                        val bgCol by animateColorAsState(
                            targetValue = if (isSelected) c.emeraldSoft else c.card,
                            animationSpec = tween(180),
                            label = "gardenBg"
                        )
                        Surface(
                            shape = RoundedCornerShape(cornerR),
                            color = bgCol,
                            border = BorderStroke(borderW, if (isSelected) c.emeraldBrand else c.emeraldBorder),
                            onClick = { triggerSessionLaunch("garden", chosenGardenMode, gardenRect) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { gardenRect = it.boundsInRoot() }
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
                                                    text = if (plantGarden100Selected) "+2 Oasis Seeds" else "+1 Oasis Seed",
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
                                    PlayCircleIcon(
                                        tintBg = if (isSelected) c.amberGold else c.emeraldBrand,
                                        iconTint = if (isSelected) c.onAmber else c.onEmerald,
                                        isSelected = isSelected
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MorphingChoiceChip(
                                        label = "33 Beads (Quick)",
                                        selected = !plantGarden100Selected,
                                        activeBg = c.emeraldBrand,
                                        activeText = c.onEmerald,
                                        onClick = { plantGarden100Selected = false }
                                    )
                                    MorphingChoiceChip(
                                        label = "100 Beads (Full)",
                                        selected = plantGarden100Selected,
                                        activeBg = c.emeraldBrand,
                                        activeText = c.onEmerald,
                                        onClick = { plantGarden100Selected = true }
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
                            isSelected = selectedLaunchingKey == "alhamdulillah",
                            onClick = { rect -> triggerSessionLaunch("alhamdulillah", RunMode.ALHAMDULILLAH_100, rect) }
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
                            isSelected = selectedLaunchingKey == "istighfar",
                            onClick = { rect -> triggerSessionLaunch("istighfar", RunMode.ISTIGHFAR_100, rect) }
                        )
                    }

                    item {
                        var endlessRect by remember { mutableStateOf(Rect.Zero) }
                        val isSelected = selectedLaunchingKey == "endless"
                        val borderW by animateDpAsState(
                            targetValue = if (isSelected) 3.2.dp else 1.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                            label = "endlessBorderW"
                        )
                        val cornerR by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 18.dp,
                            animationSpec = tween(180),
                            label = "endlessCorner"
                        )
                        val bgCol by animateColorAsState(
                            targetValue = if (isSelected) c.emeraldSoft else c.card,
                            animationSpec = tween(180),
                            label = "endlessBg"
                        )
                        Surface(
                            shape = RoundedCornerShape(cornerR),
                            color = bgCol,
                            border = BorderStroke(borderW, if (isSelected) c.emeraldBrand else c.border),
                            onClick = { triggerSessionLaunch("endless", RunMode.ENDLESS_SERENITY, endlessRect) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { endlessRect = it.boundsInRoot() }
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
                                    PlayCircleIcon(
                                        tintBg = if (isSelected) c.amberGold else c.emeraldBrand,
                                        iconTint = if (isSelected) c.onAmber else c.onEmerald,
                                        isSelected = isSelected
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DhikrPhrase.entries.forEach { phrase ->
                                        MorphingChoiceChip(
                                            label = phrase.displayTitle,
                                            selected = phrase == settings.endlessChosenDhikr,
                                            activeBg = c.emeraldBrand,
                                            activeText = c.onEmerald,
                                            onClick = { onSelectEndlessDhikr(phrase) }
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
fun MorphingChoiceChip(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val corner by animateDpAsState(
        targetValue = if (selected) 18.dp else 10.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "chipCorner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else c.surfaceSubtle,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeText else c.inkPrimary,
        animationSpec = tween(180),
        label = "chipFg"
    )
    val borderW by animateDpAsState(
        targetValue = if (selected) 1.8.dp else 1.dp,
        animationSpec = tween(180),
        label = "chipBorderW"
    )
    Surface(
        shape = RoundedCornerShape(corner),
        color = bg,
        border = BorderStroke(borderW, if (selected) activeBg else c.border),
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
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
    isSelected: Boolean = false,
    onClick: (Rect) -> Unit
) {
    val c = TasbihTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var cardRect by remember { mutableStateOf(Rect.Zero) }

    val active = isSelected || isPressed
    val borderWidth by animateDpAsState(
        targetValue = when {
            isSelected -> 3.2.dp
            isPressed -> 2.0.dp
            else -> 1.dp
        },
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
        label = "sessionBorderW"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 18.dp,
        animationSpec = tween(180),
        label = "sessionCorner"
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            isSelected -> c.emeraldSoft
            isPressed -> c.surfaceSubtle
            else -> c.card
        },
        animationSpec = tween(180),
        label = "sessionCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) c.emeraldBrand else c.border,
        animationSpec = tween(180),
        label = "sessionBorderCol"
    )

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = cardBg,
        border = BorderStroke(width = borderWidth, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardRect = it.boundsInRoot() }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(cardRect) }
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
                        color = if (isSelected) c.emeraldBrand else c.inkPrimary,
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
            PlayCircleIcon(
                tintBg = if (isSelected) c.amberGold else c.emeraldBrand,
                iconTint = if (isSelected) c.onAmber else c.onEmerald,
                isSelected = isSelected
            )
        }
    }
}

@Composable
private fun PlayCircleIcon(
    tintBg: Color,
    iconTint: Color,
    isSelected: Boolean = false
) {
    val corner by animateDpAsState(
        targetValue = if (isSelected) 12.dp else 19.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "playIconShape"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(corner))
            .background(tintBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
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
    val tint by animateColorAsState(
        targetValue = if (selected) c.emeraldBrand else c.inkSecondary,
        animationSpec = tween(180),
        label = "navTint"
    )
    val pillBg by animateColorAsState(
        targetValue = if (selected) c.emeraldSoft else Color.Transparent,
        animationSpec = tween(180),
        label = "navBg"
    )
    val corner by animateDpAsState(
        targetValue = if (selected) 18.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "navCorner"
    )
    val horizPad by animateDpAsState(
        targetValue = if (selected) 17.dp else 13.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "navPad"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(corner))
            .background(pillBg)
            .clickable(onClick = onClick)
            .padding(horizontal = horizPad, vertical = 6.dp)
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
