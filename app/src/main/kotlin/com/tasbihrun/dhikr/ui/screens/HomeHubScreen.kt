package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.components.TastefulSupportCard
import com.tasbihrun.dhikr.ui.theme.DawnApricot
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmerald
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassCard
import com.tasbihrun.dhikr.ui.theme.TwilightGlassStrong
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoElevated
import java.time.LocalTime
import kotlin.math.sin

private data class TimeOfDaySunnahSuggestion(
    val momentLabel: String,
    val title: String,
    val mode: RunMode
)

private fun resolveTimeOfDaySuggestion(hour: Int): TimeOfDaySunnahSuggestion = when (hour) {
    in 4..10 -> TimeOfDaySunnahSuggestion(
        momentLabel = "FAJR & MORNING SERENITY",
        title = "Plant a Garden · 33× Morning Dhikr",
        mode = RunMode.PLANT_GARDEN_33
    )
    in 11..16 -> TimeOfDaySunnahSuggestion(
        momentLabel = "MIDDAY GRATITUDE",
        title = "Tasbih Fatimah · 33 · 33 · 34",
        mode = RunMode.TASBIH_FATIMAH
    )
    in 17..20 -> TimeOfDaySunnahSuggestion(
        momentLabel = "EVENING RENEWAL",
        title = "100× Istighfar · Clearing the Mist",
        mode = RunMode.ISTIGHFAR_100
    )
    else -> TimeOfDaySunnahSuggestion(
        momentLabel = "NIGHTLY SUNNAH BEFORE REST",
        title = "Tasbih Fatimah · 33 · 33 · 34",
        mode = RunMode.TASBIH_FATIMAH
    )
}

/**
 * GOTY Courtyard Home Hub:
 * - Leaves an airy open 3D Showcase Window at top so your live 3D clothed Wayfarer shines in the moonlit courtyard!
 * - Live Male/Female & 4-Robe swatch bar updates your 3D character immediately on Home.
 * - Time-of-Day recommended Sunnah quick-start pill.
 * - Concise, visual, zero-clutter Sunnah Run Mode cards + tasteful indie Buy Me a Coffee card at the bottom.
 */
@Composable
fun HomeHubScreen(
    progress: DailyProgressSummary,
    settings: UserSettings,
    onSelectTravelerQuick: (TravelerSilhouette) -> Unit = {},
    onSelectRobeQuick: (RobePalette) -> Unit = {},
    onStartRun: (RunMode) -> Unit,
    onStartGuidedTourRun: () -> Unit = {},
    onSelectEndlessDhikr: (DhikrPhrase) -> Unit,
    onOpenHadith: (DhikrPhrase?) -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    var plantGarden100Selected by remember { mutableStateOf(false) }
    val suggestion = remember { resolveTimeOfDaySuggestion(LocalTime.now().hour) }

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
    }

    val moteTransition = rememberInfiniteTransition(label = "fajrMotes")
    val motePhase by moteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "motePhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0x88080D1E),
                        0.18f to Color(0x08080D1E), // Crystal-clear open window for the live 3D Wayfarer & Courtyard!
                        0.42f to Color(0x38080D1E),
                        0.68f to Color(0xAE0B1024),
                        1.00f to Color(0xEA0B1024)
                    )
                )
            )
    ) {
        // Subtle floating golden Fajr light motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 12) {
                val seed = (i * 0.6180339f) % 1f
                val yFrac = (1f - ((motePhase + seed) % 1f))
                val xFrac = ((i * 0.27f + 0.08f) % 0.88f) + 0.06f + sin((motePhase * 6.28f) + i) * 0.018f
                val alpha = (sin(yFrac * 3.14159f) * 0.36f).coerceIn(0f, 0.36f)
                val r = (2.0f + (i % 3) * 1.0f).dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(FajrGoldBright.copy(alpha = alpha), Color.Transparent),
                        center = Offset(size.width * xFrac, size.height * yFrac),
                        radius = r * 2.4f
                    ),
                    radius = r * 2.4f,
                    center = Offset(size.width * xFrac, size.height * yFrac)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .alpha(enterProgress.value)
                .graphicsLayer { translationY = (1f - enterProgress.value) * 22f }
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // 1. Airy Top Brand Header + Quick Utility Icons (Hadith, Guided Tour, Welcome Guide, Coffee)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MINDFUL DHIKR",
                                color = FajrGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.4.sp
                            )
                            Text(
                                text = "Tasbih Run",
                                style = MaterialTheme.typography.displaySmall,
                                color = TravertineIvory
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HeaderIconPill(
                                icon = Icons.Rounded.MenuBook,
                                contentDesc = "Authentic Hadith Library",
                                tint = FajrGoldBright,
                                onClick = { onOpenHadith(null) }
                            )
                            HeaderIconPill(
                                icon = Icons.Rounded.Explore,
                                contentDesc = "Start Guided Interactive Tour",
                                tint = OasisEmeraldLight,
                                onClick = onStartGuidedTourRun
                            )
                            HeaderIconPill(
                                icon = Icons.Rounded.HelpOutline,
                                contentDesc = "Welcome Visual Guide",
                                tint = TravertineIvory,
                                onClick = onReplayOnboarding
                            )
                            HeaderIconPill(
                                icon = Icons.Rounded.LocalCafe,
                                contentDesc = "Support Tasbih Run",
                                tint = DawnApricot,
                                onClick = onSupportClick
                            )
                        }
                    }
                }

                // 2. Open 3D Courtyard Vista Spacer so the live clothed 3D Traveler & Crescent Moon shine unobstructed!
                item {
                    Spacer(modifier = Modifier.height(104.dp))
                }

                // 3. Compact Jewel Bar: Live 3D Character & Robe Customizer + Today's Quiet Progress
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TwilightGlassCard,
                        border = BorderStroke(0.95.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            // Top half: Live 3D Male/Female Switch + 4 Robe Swatches
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isMale = settings.travelerSilhouette == TravelerSilhouette.MALE_CLOAKED
                                    CompactTogglePill(
                                        text = "Male",
                                        selected = isMale,
                                        onClick = { onSelectTravelerQuick(TravelerSilhouette.MALE_CLOAKED) }
                                    )
                                    CompactTogglePill(
                                        text = "Female",
                                        selected = !isMale,
                                        onClick = { onSelectTravelerQuick(TravelerSilhouette.FEMALE_MODEST_ABAYA) }
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RobePalette.entries.forEach { pal ->
                                        val selected = settings.robePalette == pal
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 24.dp else 20.dp)
                                                .clip(CircleShape)
                                                .background(Color(pal.previewColorHex))
                                                .border(
                                                    width = if (selected) 2.dp else 0.9.dp,
                                                    color = if (selected) FajrGoldBright else FajrGold.copy(alpha = 0.5f),
                                                    shape = CircleShape
                                                )
                                                .clickable { onSelectRobeQuick(pal) }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = FajrGoldBorder.copy(alpha = 0.35f))
                            Spacer(modifier = Modifier.height(10.dp))

                            // Bottom half: Today's Adhkar + Private Streak + Sanctuary Oasis Count
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TravertineSubtle,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "${progress.todayAdhkarCount} Adhkar",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FajrGoldBright
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QuietStatBadge(
                                        icon = Icons.Rounded.LocalFireDepartment,
                                        value = "${progress.currentStreakDays}d",
                                        label = "Streak"
                                    )
                                    QuietStatBadge(
                                        icon = Icons.Rounded.Park,
                                        value = "${progress.plantedItemsCount}",
                                        label = "Oasis"
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Smart Time-of-Day Recommended Quick-Start Hero Pill
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xD6162448),
                        border = BorderStroke(1.1.dp, FajrGoldBright.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartRun(suggestion.mode) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0x2EE5BA63), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.WbTwilight,
                                    contentDescription = null,
                                    tint = FajrGoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = suggestion.momentLabel,
                                        color = FajrGold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = suggestion.title,
                                        color = TravertineIvory,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(FajrGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Begin Recommended Sunnah Run",
                                    tint = TwilightIndigoDeep
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "SUNNAH JOURNEYS",
                        style = MaterialTheme.typography.labelSmall,
                        color = FajrGold.copy(alpha = 0.88f),
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Mode 1: Tasbih Fatimah (33-33-34)
                item {
                    SunnahModeCard(
                        title = RunMode.TASBIH_FATIMAH.title,
                        arabicSubtitle = "سُبْحَانَ اللَّهِ · الْحَمْدُ لِلَّهِ · اللَّهُ أَكْبَرُ",
                        meaningLine = "Glory to Allah · Praise to Allah · Allah is Greatest",
                        badge = "33·33·34",
                        zoneStops = 4,
                        accentColor = FajrGold,
                        onClick = { onStartRun(RunMode.TASBIH_FATIMAH) }
                    )
                }

                // Mode 2: 100x Alhamdulillah
                item {
                    SunnahModeCard(
                        title = RunMode.ALHAMDULILLAH_100.title,
                        arabicSubtitle = DhikrPhrase.ALHAMDULILLAH.arabic,
                        meaningLine = DhikrPhrase.ALHAMDULILLAH.englishMeaning,
                        badge = "100×",
                        zoneStops = 4,
                        accentColor = Color(0xFFE9B664),
                        onClick = { onStartRun(RunMode.ALHAMDULILLAH_100) }
                    )
                }

                // Mode 3: 100x Istighfar
                item {
                    SunnahModeCard(
                        title = RunMode.ISTIGHFAR_100.title,
                        arabicSubtitle = DhikrPhrase.ASTAGHFIRULLAH.arabic,
                        meaningLine = "${DhikrPhrase.ASTAGHFIRULLAH.englishMeaning} · Mist clears to dawn",
                        badge = "100×",
                        zoneStops = 4,
                        accentColor = Color(0xFF9CB4E8),
                        onClick = { onStartRun(RunMode.ISTIGHFAR_100) }
                    )
                }

                // Mode 4: Plant a Garden Run (33x or 100x)
                item {
                    val chosenGardenMode = if (plantGarden100Selected) {
                        RunMode.PLANT_GARDEN_100
                    } else {
                        RunMode.PLANT_GARDEN_33
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xC2111932),
                        border = BorderStroke(0.95.dp, OasisEmeraldLight.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartRun(chosenGardenMode) }
                    ) {
                        Column(modifier = Modifier.padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Plant a Garden",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TravertineIvory
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(OasisEmerald.copy(alpha = 0.35f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "+1 Oasis Gift",
                                                color = OasisEmeraldLight,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI.arabic,
                                        fontSize = 15.sp,
                                        fontFamily = FontFamily.Serif,
                                        color = FajrGoldBright,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI.englishMeaning,
                                        fontSize = 11.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = OasisEmeraldLight.copy(alpha = 0.92f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(OasisEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Start Plant a Garden",
                                        tint = TravertineIvory
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !plantGarden100Selected,
                                    onClick = { plantGarden100Selected = false },
                                    label = { Text("33× Quick Sprout", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OasisEmerald,
                                        selectedLabelColor = TravertineIvory
                                    )
                                )
                                FilterChip(
                                    selected = plantGarden100Selected,
                                    onClick = { plantGarden100Selected = true },
                                    label = { Text("100× Full Oasis", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OasisEmerald,
                                        selectedLabelColor = TravertineIvory
                                    )
                                )
                            }
                        }
                    }
                }

                // Mode 5: Endless Serenity Mode
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xC2111932),
                        border = BorderStroke(0.95.dp, FajrGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartRun(RunMode.ENDLESS_SERENITY) }
                    ) {
                        Column(modifier = Modifier.padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = RunMode.ENDLESS_SERENITY.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TravertineIvory
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "∞ Open",
                                            color = FajrGoldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "“${settings.endlessChosenDhikr.englishMeaning}”",
                                        fontSize = 11.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = TravertineSubtle,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Start Endless Serenity",
                                    tint = FajrGoldBright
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
                                    val selected = phrase == settings.endlessChosenDhikr
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectEndlessDhikr(phrase) },
                                        label = { Text(phrase.displayTitle, fontSize = 11.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = FajrGold,
                                            selectedLabelColor = TwilightIndigoDeep
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Classy, Warm Indie Support Card tucked cleanly at the end of Courtyard Hub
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

@Composable
private fun HeaderIconPill(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = TwilightGlassCard,
        border = BorderStroke(0.85.dp, FajrGoldBorder),
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactTogglePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) FajrGold else TwilightIndigoElevated.copy(alpha = 0.75f),
        border = BorderStroke(0.75.dp, if (selected) FajrGoldBright else FajrGoldBorder.copy(alpha = 0.4f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = if (selected) TwilightIndigoDeep else TravertineIvory,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun QuietStatBadge(
    icon: ImageVector,
    value: String,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TwilightIndigoElevated.copy(alpha = 0.85f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Column {
            Text(value, color = TravertineIvory, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(label, color = TravertineSubtle, fontSize = 9.sp)
        }
    }
}

@Composable
private fun SunnahModeCard(
    title: String,
    arabicSubtitle: String,
    meaningLine: String,
    badge: String,
    zoneStops: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Layout-stable button feedback (richer border & warm inner tint on press without outer layout shift!)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isPressed) Color(0xD8182446) else Color(0xC2111932),
        border = BorderStroke(
            width = if (isPressed) 1.3.dp else 0.95.dp,
            color = accentColor.copy(alpha = if (isPressed) 0.92f else 0.48f)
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TravertineIvory
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.22f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = arabicSubtitle,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    color = FajrGoldBright.copy(alpha = 0.94f),
                    modifier = Modifier.padding(top = 3.dp)
                )
                Text(
                    text = meaningLine,
                    fontSize = 11.5.sp,
                    fontStyle = FontStyle.Italic,
                    color = OasisEmeraldLight.copy(alpha = 0.92f),
                    modifier = Modifier.padding(top = 1.dp)
                )

                // Visual 4-Zone Twilight-to-Dawn Progression Strip (replaces verbose text!)
                Spacer(modifier = Modifier.height(7.dp))
                val zoneColors = listOf(
                    Color(0xFF475CA6),
                    Color(0xFF4C8B96),
                    Color(0xFFD69456),
                    Color(0xFF56B896)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(zoneStops.coerceIn(1, 4)) { idx ->
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(zoneColors[idx])
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Twilight → Dawn",
                        color = TravertineSubtle.copy(alpha = 0.78f),
                        fontSize = 9.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Begin $title",
                    tint = TwilightIndigoDeep
                )
            }
        }
    }
}

@Composable
fun AndalusianBottomNavBar(
    current: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TwilightGlassStrong,
        border = BorderStroke(0.8.dp, FajrGoldBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem("Courtyard", Icons.Rounded.AutoAwesome, current == AppDestination.HOME_HUB) {
                onNavigate(AppDestination.HOME_HUB)
            }
            NavTabItem("Sanctuary", Icons.Rounded.Spa, current == AppDestination.PERSONAL_SANCTUARY) {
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
    val tint = if (selected) FajrGoldBright else TravertineSubtle
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x28E5BA63) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
