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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Explore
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
import com.tasbihrun.dhikr.ui.theme.AlabasterBg
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.EmeraldBorder
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.InkMuted
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle

/**
 * Clean, Minimal, Plain-Language Settings Screen (100% Solid Warm-Alabaster & Crisp White Cards).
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
            .background(AlabasterBg)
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
                            text = "PREFERENCES & SUPPORT",
                            color = EmeraldBrand,
                            fontSize = 11.sp,
                            letterSpacing = 1.3.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Classy Indie Support Card inside Settings
                item {
                    TastefulSupportCard(onSupportClick = onOpenSupport)
                }

                // 1. Tasbih Bead & Counting Pace
                item {
                    SettingsGroupCard(title = "TASBIH BEAD & COUNTING PACE") {
                        Text("Thumb Position", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeadPosition.entries.forEach { pos ->
                                val selected = settings.beadPosition == pos
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(beadPosition = pos) } },
                                    label = { Text(pos.label.removePrefix("Bottom-"), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldBrand,
                                        selectedLabelColor = Color.White,
                                        containerColor = StoneSurfaceSubtle,
                                        labelColor = InkPrimary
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
                        Text("Bead Style", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeadMaterial.entries.forEach { mat ->
                                val selected = settings.beadMaterial == mat
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) EmeraldSoft else StoneSurfaceSubtle)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) EmeraldBrand else StoneBorder,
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
                                        color = if (selected) EmeraldBrand else InkPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Counting Pace", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
                                        Text(pace.label, fontSize = 12.sp)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldBrand,
                                        selectedLabelColor = Color.White,
                                        containerColor = StoneSurfaceSubtle,
                                        labelColor = InkPrimary
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }

                // 2. Traveler Appearance
                item {
                    SettingsGroupCard(title = "YOUR TRAVELER") {
                        Text("Character", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
                                    label = { Text(label, fontSize = 12.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldBrand,
                                        selectedLabelColor = Color.White,
                                        containerColor = StoneSurfaceSubtle,
                                        labelColor = InkPrimary
                                    ),
                                    border = null
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Robe Color", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
                                        .background(if (selected) EmeraldSoft else StoneSurfaceSubtle)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) EmeraldBrand else StoneBorder,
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
                                            .border(1.dp, AmberGold, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = pal.label.substringBefore(" "),
                                        color = if (selected) EmeraldBrand else InkPrimary,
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

                // 3. Hovering Word Card Text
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
                                        selectedContainerColor = EmeraldBrand,
                                        selectedLabelColor = Color.White,
                                        containerColor = StoneSurfaceSubtle,
                                        labelColor = InkPrimary
                                    ),
                                    border = null
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Show English Meaning",
                            subtitle = "Displays the English translation on the top bar & hovering cards",
                            checked = settings.showEnglishMeaning,
                            onCheckedChange = { show ->
                                onUpdateSettings { it.copy(showEnglishMeaning = show) }
                            }
                        )
                    }
                }

                // 4. Sound & Vibration
                item {
                    SettingsGroupCard(title = "SOUND & VIBRATION (NO MUSIC)") {
                        Text(
                            text = "Bead Click & Footsteps (${(settings.sfxVolume * 100).toInt()}%)",
                            color = InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldBrand,
                                activeTrackColor = EmeraldBrand,
                                inactiveTrackColor = StoneSurfaceSubtle
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Water & Gentle Breeze (${(settings.ambienceVolume * 100).toInt()}%)",
                            color = InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Slider(
                            value = settings.ambienceVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(ambienceVolume = v) } },
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldBrand,
                                activeTrackColor = EmeraldBrand,
                                inactiveTrackColor = StoneSurfaceSubtle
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

                // 5. Guided Tour, Hadith & Privacy Policy
                item {
                    SettingsGroupCard(title = "HELP, HADITH & PRIVACY") {
                        OutlinedButton(
                            onClick = onStartGuidedTour,
                            border = BorderStroke(1.dp, EmeraldBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Explore, null, tint = EmeraldBrand, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Interactive Guided Tour", color = EmeraldBrand, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReplayGuide,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Welcome Guide", color = InkPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenHadith,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = EmeraldBrand, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Hadith", color = InkPrimary, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPrivacyPolicy,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = EmeraldBrand, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Privacy Policy", color = InkPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenOnlinePrivacyPolicy,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = AmberGold, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Web Policy", color = InkSecondary, fontSize = 12.sp)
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
                            text = "Tasbih Run · v1.1 · 100% Free & Offline · Zero Ads · Zero Music",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldBrand,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Crafted by Syed Irfan · AltCorp (altcorp.in)",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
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
        color = PureCardWhite,
        border = BorderStroke(1.dp, StoneBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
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
            Text(title, color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = InkSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldBrand,
                uncheckedThumbColor = PureCardWhite,
                uncheckedTrackColor = StoneSurfaceSubtle,
                uncheckedBorderColor = StoneBorder
            )
        )
    }
}
