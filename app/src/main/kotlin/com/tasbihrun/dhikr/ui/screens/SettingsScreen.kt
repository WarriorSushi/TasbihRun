package com.tasbihrun.dhikr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.BeadPosition
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.RecitationPace
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.components.TastefulSupportCard
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassCard
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoElevated

/**
 * Full Settings Screen covering every option in Tasbih Run:
 * - Warm, zero-pressure Buy Me a Coffee indie support card
 * - Single-bead position (L/C/R), tap-to-advance toggle, 5 bead materials, recitation pace
 * - Faceless Male / Female Traveler silhouette + 4 Robe Palettes
 * - Medallion Script & English Meaning toggle
 * - Independent Halal Foley SFX, Ambience & Haptics controls
 * - Guided Interactive Tour, Welcome Guide, Hadith Library & Offline/Online Privacy Policy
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xDC0E1428), Color(0xF50E1428))
                )
            )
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
                            text = "PERSONALIZE & SUPPORT",
                            color = FajrGold,
                            fontSize = 11.sp,
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TravertineIvory
                        )
                    }
                }

                // Classy, Warm Indie Support Card inside Settings
                item {
                    TastefulSupportCard(onSupportClick = onOpenSupport)
                }

                // 1. Single-Bead Tasbih Control
                item {
                    SettingsGroupCard(title = "SINGLE-BEAD TASBIH CONTROL") {
                        Text("Cord Position", color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeadPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = settings.beadPosition == pos,
                                    onClick = { onUpdateSettings { it.copy(beadPosition = pos) } },
                                    label = { Text(pos.label.removePrefix("Bottom-"), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FajrGold,
                                        selectedLabelColor = TwilightIndigoDeep
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchRow(
                            title = "Tap-to-Advance Bead",
                            subtitle = "Both upward slide and gentle tap advance the tasbih bead",
                            checked = settings.tapToAdvanceEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(tapToAdvanceEnabled = checked) }
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Tasbih Bead Material", color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeadMaterial.entries.forEach { mat ->
                                val selected = settings.beadMaterial == mat
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) TwilightIndigoElevated else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.dp else 0.6.dp,
                                            color = if (selected) FajrGold else Color(0x33A9B2C9),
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
                                        color = if (selected) FajrGoldBright else TravertineIvory,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Recitation Pace Cooldown", color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecitationPace.entries.forEach { pace ->
                                FilterChip(
                                    selected = settings.recitationPace == pace,
                                    onClick = { onUpdateSettings { it.copy(recitationPace = pace) } },
                                    label = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(pace.label, fontSize = 12.sp)
                                            Text(pace.subtitle.removeSuffix(" per bead"), fontSize = 9.sp)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FajrGold,
                                        selectedLabelColor = TwilightIndigoDeep
                                    )
                                )
                            }
                        }
                    }
                }

                // 2. Traveler Silhouette & 4 Robe Palettes
                item {
                    SettingsGroupCard(title = "FACELESS TRAVELER APPEARANCE") {
                        Text("Silhouette", color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                TravelerSilhouette.MALE_CLOAKED to "Male Wayfarer",
                                TravelerSilhouette.FEMALE_MODEST_ABAYA to "Female Abaya"
                            ).forEach { (sil, label) ->
                                FilterChip(
                                    selected = settings.travelerSilhouette == sil,
                                    onClick = { onUpdateSettings { it.copy(travelerSilhouette = sil) } },
                                    label = { Text(label, fontSize = 12.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FajrGold,
                                        selectedLabelColor = TwilightIndigoDeep
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Robe Palette", color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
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
                                        .background(if (selected) TwilightIndigoElevated else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.2.dp else 0.7.dp,
                                            color = if (selected) FajrGold else Color(0x33A9B2C9),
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
                                            .border(1.dp, FajrGold, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = pal.label.substringBefore(" "),
                                        color = if (selected) FajrGoldBright else TravertineIvory,
                                        fontSize = 10.5.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Medallion Script & Translation
                item {
                    SettingsGroupCard(title = "DHIKR MEDALLION SCRIPT") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MedallionScript.entries.forEach { script ->
                                FilterChip(
                                    selected = settings.medallionScript == script,
                                    onClick = { onUpdateSettings { it.copy(medallionScript = script) } },
                                    label = { Text(script.label) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FajrGold,
                                        selectedLabelColor = TwilightIndigoDeep
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Show English Meaning",
                            subtitle = "Displays clear English meaning beneath the HUD counter",
                            checked = settings.showEnglishMeaning,
                            onCheckedChange = { show ->
                                onUpdateSettings { it.copy(showEnglishMeaning = show) }
                            }
                        )
                    }
                }

                // 4. Strictly Halal Tactile Foley Audio & Haptics
                item {
                    SettingsGroupCard(title = "HALAL FOLEY AUDIO & HAPTICS") {
                        Text(
                            text = "Tactile Bead & Leap SFX (${(settings.sfxVolume * 100).toInt()}%)",
                            color = TravertineIvory,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = FajrGoldBright,
                                activeTrackColor = FajrGold
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Courtyard Water & Breeze Ambience (${(settings.ambienceVolume * 100).toInt()}%)",
                            color = TravertineIvory,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.ambienceVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(ambienceVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = FajrGoldBright,
                                activeTrackColor = FajrGold
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsSwitchRow(
                            title = "Tactile Haptic Detents",
                            subtitle = "Crisp bead pass click, cord resistance ticks & milestone double-pulse",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(hapticsEnabled = enabled) }
                            }
                        )
                    }
                }

                // 5. Interactive Guides, Hadith Sources & Privacy Policy
                item {
                    SettingsGroupCard(title = "GUIDED TOUR, SOURCES & PRIVACY") {
                        OutlinedButton(
                            onClick = onStartGuidedTour,
                            border = BorderStroke(0.95.dp, FajrGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Explore, null, tint = FajrGoldBright, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Interactive Guided Tour", color = FajrGoldBright, fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReplayGuide,
                                border = BorderStroke(0.9.dp, FajrGoldBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.HelpOutline, null, tint = TravertineIvory, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Intro", color = TravertineIvory, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenHadith,
                                border = BorderStroke(0.9.dp, OasisEmeraldLight.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.MenuBook, null, tint = OasisEmeraldLight, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Hadith", color = OasisEmeraldLight, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPrivacyPolicy,
                                border = BorderStroke(0.9.dp, FajrGoldBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = OasisEmeraldLight, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Privacy Policy", color = TravertineIvory, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenOnlinePrivacyPolicy,
                                border = BorderStroke(0.9.dp, FajrGoldBorder.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, null, tint = FajrGoldBright, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Web Policy", color = TravertineSubtle, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Ethos & Ownership Footer
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "Tasbih Run · v1.0.0 · 100% Free & Offline · Zero Ads · Zero Music",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OasisEmeraldLight.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Crafted by Syed Irfan · AltCorp (altcorp.in)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TravertineSubtle.copy(alpha = 0.72f),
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

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = TwilightGlassCard,
        border = BorderStroke(0.9.dp, FajrGoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = FajrGold,
                letterSpacing = 1.5.sp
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = TravertineIvory, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(subtitle, color = TravertineSubtle, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TwilightIndigoDeep,
                checkedTrackColor = FajrGold
            )
        )
    }
}
