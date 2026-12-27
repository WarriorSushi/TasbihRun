package com.tasbihrun.dhikr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.AppThemeMode
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.BeadPosition
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.RecitationPace
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.components.TastefulSupportCard
import com.tasbihrun.dhikr.ui.theme.TasbihTheme

/**
 * Thoughtfully Crafted, Visual-First Settings Screen (Light & Dark Mode):
 * 1. Support & Humble Dua Card
 * 2. App Theme (Light / Dark / Auto) & Live Card + Font Size Slider with real-time scaling preview!
 * 3. World Environment & Animated Weather/Season selector
 * 4. Interactive Visual 2D Bead Placement Mover (drag bead Left/Right & Up/Down on a live mini screen!)
 * 5. Traveler Character (Male / Female) & 4 Robe Colors
 * 6. Word Card Script, Halal Audio & Haptics, Guided Tour, Hadith & Privacy Policy
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit,
    onStartGuidedTour: () -> Unit = {},
    onReplayGuide: () -> Unit = {},
    onOpenHadith: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenOnlinePrivacyPolicy: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "PERSONALIZE EVERY DETAIL",
                            color = c.emeraldBrand,
                            fontSize = 11.sp,
                            letterSpacing = 1.3.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 0. Humble Indie Support & Dua Card
                item {
                    TastefulSupportCard(onSupportClick = onOpenSupport)
                }

                // 1. Theme Mode (Light / Dark / Auto) + Live Card & Font Size Preview Slider!
                item {
                    SettingsGroupCard(title = "THEME, CARD & FONT SIZE") {
                        Text("Color Mode", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.emeraldBrand,
                                        selectedLabelColor = c.onEmerald,
                                        containerColor = c.surfaceSubtle,
                                        labelColor = c.inkPrimary
                                    ),
                                    border = BorderStroke(1.dp, if (selected) c.emeraldBrand else c.border)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card & Text Size",
                                color = c.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${(settings.uiAndCardScale * 100).toInt()}%",
                                color = c.emeraldBrand,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Slider(
                            value = settings.uiAndCardScale,
                            onValueChange = { v -> onUpdateSettings { it.copy(uiAndCardScale = v) } },
                            valueRange = 0.85f..1.45f,
                            colors = SliderDefaults.colors(
                                thumbColor = c.emeraldBrand,
                                activeTrackColor = c.emeraldBrand,
                                inactiveTrackColor = c.surfaceSubtle
                            )
                        )

                        // Live Interactive Scaling Preview Box (shows hovering card + counter growing live!)
                        val previewScale = settings.uiAndCardScale.coerceIn(0.85f, 1.45f)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.bg)
                                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                                .padding(vertical = 14.dp, horizontal = 10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = c.card,
                                    border = BorderStroke(1.5.dp, c.amberGold)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(
                                            horizontal = (14f * previewScale).dp,
                                            vertical = (7f * previewScale).dp
                                        )
                                    ) {
                                        Text(
                                            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                                            color = c.inkPrimary,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (18f * previewScale).sp
                                        )
                                        Text(
                                            text = "SubhanAllahi wa bihamdihi",
                                            color = c.emeraldBrand,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (12f * previewScale).sp
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(14.dp)
                                        .background(c.amberGold)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(c.amberGold)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "28 / 100",
                                    color = c.inkPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (16f * previewScale.coerceAtMost(1.3f)).sp
                                )
                            }
                        }
                    }
                }

                // 2. Interactive Visual 2D Tasbih Bead Placement Mover!
                item {
                    SettingsGroupCard(title = "TASBIH BEAD PLACEMENT & FEEL") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.OpenWith,
                                    contentDescription = null,
                                    tint = c.emeraldBrand,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Drag Bead to Any Spot",
                                    color = c.inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            beadPosition = BeadPosition.BOTTOM_RIGHT,
                                            beadHorizontalBias = 0.86f,
                                            beadVerticalOffset = 0.38f
                                        )
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = c.emeraldBrand, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset", color = c.emeraldBrand, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "Touch and drag inside the screen preview below to move your bead left, right, up, or down:",
                            color = c.inkSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Interactive Visual Phone-Screen 2D Mover Canvas!
                        VisualBeadPlacementMover(
                            horizontalBias = settings.beadHorizontalBias,
                            verticalOffset = settings.beadVerticalOffset,
                            beadMaterial = settings.beadMaterial,
                            onMove = { newX, newY ->
                                val snappedPos = when {
                                    newX < 0.33f -> BeadPosition.BOTTOM_LEFT
                                    newX > 0.67f -> BeadPosition.BOTTOM_RIGHT
                                    else -> BeadPosition.BOTTOM_CENTER
                                }
                                onUpdateSettings {
                                    it.copy(
                                        beadPosition = snappedPos,
                                        beadHorizontalBias = newX,
                                        beadVerticalOffset = newY
                                    )
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Left / Center / Right Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeadPosition.entries.forEach { pos ->
                                val selected = kotlin.math.abs(settings.beadHorizontalBias - pos.defaultHorizontalBias) < 0.14f
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                beadPosition = pos,
                                                beadHorizontalBias = pos.defaultHorizontalBias
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = pos.label.removePrefix("Bottom-"),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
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

                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchRow(
                            title = "Allow Tap to Count",
                            subtitle = "Advance the bead with either an upward slide or a gentle tap",
                            checked = settings.tapToAdvanceEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(tapToAdvanceEnabled = checked) }
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Bead Material", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeadMaterial.entries.forEach { mat ->
                                val selected = settings.beadMaterial == mat
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) c.emeraldSoft else c.surfaceSubtle)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) c.emeraldBrand else c.border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onUpdateSettings { it.copy(beadMaterial = mat) }
                                            onPreviewBeadMaterial(mat)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        Color(mat.highlightColorHex),
                                                        Color(mat.primaryColorHex),
                                                        Color(mat.secondaryColorHex)
                                                    )
                                                )
                                            )
                                            .border(1.dp, Color(mat.capMetalHex), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = mat.label,
                                        color = if (selected) c.emeraldBrand else c.inkPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Counting Pace", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecitationPace.entries.forEach { pace ->
                                val selected = settings.recitationPace == pace
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(recitationPace = pace) } },
                                    label = {
                                        Text(
                                            text = pace.label,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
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

                // 3. Run Environment, Day/Night, Weather & Seasons
                item {
                    SettingsGroupCard(title = "RUN SCENE, WEATHER & SEASONS") {
                        Text("Where to Run", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RunEnvironmentChoice.entries.forEach { env ->
                                val sel = settings.preferredEnvironment == env
                                FilterChip(
                                    selected = sel,
                                    onClick = { onUpdateSettings { it.copy(preferredEnvironment = env) } },
                                    label = { Text(env.label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.emeraldBrand,
                                        selectedLabelColor = c.onEmerald,
                                        containerColor = c.surfaceSubtle,
                                        labelColor = c.inkPrimary
                                    ),
                                    border = BorderStroke(1.dp, if (sel) c.emeraldBrand else c.border)
                                )
                            }
                        }
                        Text(
                            text = settings.preferredEnvironment.subtitle,
                            color = c.inkSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Time of Day, Weather & Season", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RunWeatherMood.entries.forEach { mood ->
                                val sel = settings.weatherMood == mood
                                FilterChip(
                                    selected = sel,
                                    onClick = { onUpdateSettings { it.copy(weatherMood = mood) } },
                                    label = { Text(mood.label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.amberGold,
                                        selectedLabelColor = c.onAmber,
                                        containerColor = c.surfaceSubtle,
                                        labelColor = c.inkPrimary
                                    ),
                                    border = BorderStroke(1.dp, if (sel) c.amberGold else c.border)
                                )
                            }
                        }
                        Text(
                            text = settings.weatherMood.subtitle,
                            color = c.inkSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                // 4. Traveler Character (Male / Female) & Robe Color
                item {
                    SettingsGroupCard(title = "YOUR TRAVELER") {
                        Text("Character", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                TravelerSilhouette.MALE_CLOAKED to "Male Traveler",
                                TravelerSilhouette.FEMALE_MODEST_ABAYA to "Female Traveler"
                            ).forEach { (sil, label) ->
                                val selected = settings.travelerSilhouette == sil
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(travelerSilhouette = sil) } },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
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

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Robe Color", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            RobePalette.entries.forEach { pal ->
                                val selected = settings.robePalette == pal
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) c.emeraldSoft else c.surfaceSubtle)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) c.emeraldBrand else c.border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(robePalette = pal) } }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.previewColorHex))
                                            .border(1.dp, c.amberGold, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = pal.label.substringBefore(" "),
                                        color = if (selected) c.emeraldBrand else c.inkPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.5.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Hovering Word Card Text
                item {
                    SettingsGroupCard(title = "HOVERING WORD CARDS") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MedallionScript.entries.forEach { script ->
                                val selected = settings.medallionScript == script
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(medallionScript = script) } },
                                    label = { Text(script.label) },
                                    modifier = Modifier.fillMaxWidth(),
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
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Show English Meaning",
                            subtitle = "Displays the English translation on the top card & hovering cards",
                            checked = settings.showEnglishMeaning,
                            onCheckedChange = { show ->
                                onUpdateSettings { it.copy(showEnglishMeaning = show) }
                            }
                        )
                    }
                }

                // 6. Sound & Vibration
                item {
                    SettingsGroupCard(title = "SOUND & VIBRATION (NO MUSIC)") {
                        Text(
                            text = "Bead Click & Footsteps (${(settings.sfxVolume * 100).toInt()}%)",
                            color = c.inkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = c.emeraldBrand,
                                activeTrackColor = c.emeraldBrand,
                                inactiveTrackColor = c.surfaceSubtle
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Water & Gentle Breeze (${(settings.ambienceVolume * 100).toInt()}%)",
                            color = c.inkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.ambienceVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(ambienceVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = c.emeraldBrand,
                                activeTrackColor = c.emeraldBrand,
                                inactiveTrackColor = c.surfaceSubtle
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsSwitchRow(
                            title = "Bead Vibration",
                            subtitle = "Gentle tactile click as each bead slides past your thumb",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(hapticsEnabled = enabled) }
                            }
                        )
                    }
                }

                // 7. Guided Tour, Hadith & Privacy Policy
                item {
                    SettingsGroupCard(title = "HELP, HADITH & PRIVACY") {
                        OutlinedButton(
                            onClick = onStartGuidedTour,
                            border = BorderStroke(1.dp, c.emeraldBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Explore, null, tint = c.emeraldBrand, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Interactive Guided Tour", color = c.emeraldBrand, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReplayGuide,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, tint = c.inkPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Welcome Setup", color = c.inkPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenHadith,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = c.emeraldBrand, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Hadith", color = c.inkPrimary, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPrivacyPolicy,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = c.emeraldBrand, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Privacy Policy", color = c.inkPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenOnlinePrivacyPolicy,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = c.amberGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Web Policy", color = c.inkSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "Tasbih Run · v1.2 · 100% Free & Offline · Zero Ads · Zero Music",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.emeraldBrand,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Crafted by Syed Irfan · AltCorp (altcorp.in)",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            AndalusianBottomNavBar(
                current = AppDestination.SETTINGS,
                onNavigate = onNavigate
            )
        }
    }
}

/**
 * Interactive Visual 2D Phone-Screen Bead Placement Pad:
 * Users touch or drag anywhere inside the mini screen preview to position their Tasbih Bead
 * horizontally (Left <-> Right) and vertically (Up <-> Down) in real time!
 */
@Composable
fun VisualBeadPlacementMover(
    horizontalBias: Float,
    verticalOffset: Float,
    beadMaterial: BeadMaterial,
    onMove: (newHorizontalBias: Float, newVerticalOffset: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val currentMove by rememberUpdatedState(onMove)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (c.isDark) Color(0xFF0B111A) else Color(0xFF1A2639))
            .border(1.5.dp, c.emeraldBorder, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                fun updateFromOffset(pos: Offset, w: Float, h: Float) {
                    if (w <= 0f || h <= 0f) return
                    val nx = (pos.x / w).coerceIn(0.08f, 0.92f)
                    // Top of lower zone = 1.0 (higher up), bottom = 0.0 (lower down)
                    val ny = ((h - pos.y - 24f) / (h * 0.62f)).coerceIn(0.0f, 1.0f)
                    currentMove(nx, ny)
                }
                detectTapGestures { offset ->
                    updateFromOffset(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    if (w > 0f && h > 0f) {
                        val nx = (change.position.x / w).coerceIn(0.08f, 0.92f)
                        val ny = ((h - change.position.y - 24f) / (h * 0.62f)).coerceIn(0.0f, 1.0f)
                        currentMove(nx, ny)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Mini top HUD silhouette
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.22f, 10.dp.toPx()),
                size = Size(w * 0.56f, 18.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx())
            )

            // Perspective runway guide lines
            for (lane in -1..1) {
                drawLine(
                    color = Color.White.copy(alpha = 0.12f),
                    start = Offset(w * 0.5f + lane * 12.dp.toPx(), h * 0.28f),
                    end = Offset(w * 0.5f + lane * 56.dp.toPx(), h),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Crosshair grid showing live bead coordinates
            val bx = w * horizontalBias.coerceIn(0.08f, 0.92f)
            val by = (h - 26.dp.toPx()) - verticalOffset.coerceIn(0f, 1f) * (h * 0.52f)

            drawLine(
                color = Color(0x4437C497),
                start = Offset(bx, 0f),
                end = Offset(bx, h),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color(0x4437C497),
                start = Offset(0f, by),
                end = Offset(w, by),
                strokeWidth = 1.dp.toPx()
            )

            // Golden silk cord
            val cordTop = (by - 58.dp.toPx()).coerceAtLeast(10.dp.toPx())
            drawRoundRect(
                color = Color(0xFFE5B85C),
                topLeft = Offset(bx - 1.8.dp.toPx(), cordTop),
                size = Size(3.6.dp.toPx(), h - cordTop),
                cornerRadius = CornerRadius(2.dp.toPx())
            )

            val chev = Path().apply {
                moveTo(bx - 7.dp.toPx(), cordTop + 6.dp.toPx())
                lineTo(bx, cordTop)
                lineTo(bx + 7.dp.toPx(), cordTop + 6.dp.toPx())
            }
            drawPath(
                chev,
                color = Color(0xFFFFECA8),
                style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 3D-shaded live draggable bead!
            val r = 18.dp.toPx()
            drawCircle(
                color = Color(0x5537C497),
                radius = r * 1.45f,
                center = Offset(bx, by)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(beadMaterial.highlightColorHex),
                        Color(beadMaterial.primaryColorHex),
                        Color(beadMaterial.secondaryColorHex)
                    ),
                    center = Offset(bx - r * 0.3f, by - r * 0.3f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = Offset(bx, by)
            )
            drawCircle(
                color = Color(0xFFFFECA8),
                radius = r,
                center = Offset(bx, by),
                style = Stroke(1.6.dp.toPx())
            )
        }

        Text(
            text = "Drag bead Left ↔ Right · Up ↕ Down",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val c = TasbihTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = c.inkSecondary,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = TasbihTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = c.inkSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onEmerald,
                checkedTrackColor = c.emeraldBrand,
                uncheckedThumbColor = c.card,
                uncheckedTrackColor = c.surfaceSubtle,
                uncheckedBorderColor = c.border
            )
        )
    }
}
