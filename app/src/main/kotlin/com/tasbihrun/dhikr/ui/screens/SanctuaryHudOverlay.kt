package com.tasbihrun.dhikr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassCard
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep

/**
 * Floating translucent HUD overlay over the interactive 3D Personal Sanctuary oasis viewer.
 */
@Composable
fun SanctuaryHudOverlay(
    plantedItems: List<PlantedSanctuaryItem>,
    atmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN,
    onSelectAtmosphere: (SanctuaryAtmosphere) -> Unit = {},
    onStartPlantGardenRun: (RunMode) -> Unit,
    onOpenHadith: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = plantedItems.groupingBy { it.itemType }.eachCount()
    val maxSlots = 18
    val bloomFraction = (plantedItems.size.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle top gradient scrim for legible header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xBA0E1428), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Sanctuary Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRIVATE OASIS",
                        color = FajrGold,
                        fontSize = 11.sp,
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Personal Sanctuary",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TravertineIvory
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = FajrGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Drag to orbit · Pinch to zoom",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TravertineIvory.copy(alpha = 0.85f)
                        )
                    }

                    // Live 3D Atmosphere Switcher (Golden Dawn · Fajr Sunrise · Starlit Night)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SanctuaryAtmosphere.entries.forEach { atm ->
                            val selected = atm == atmosphere
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAtmosphere(atm) },
                                label = { Text(atm.label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FajrGold,
                                    selectedLabelColor = TwilightIndigoDeep,
                                    containerColor = TwilightGlassCard,
                                    labelColor = TravertineIvory
                                ),
                                border = BorderStroke(0.7.dp, FajrGoldBorder)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenHadith,
                    modifier = Modifier
                        .size(40.dp)
                        .background(TwilightGlassCard, CircleShape)
                        .border(0.9.dp, FajrGoldBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "Authentic Hadith & Meaning",
                        tint = FajrGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom Sanctuary Legend Card + Bottom Nav
            Column {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TwilightGlassCard,
                    border = BorderStroke(0.9.dp, FajrGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OASIS BLOOM",
                                color = FajrGold,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${plantedItems.size} / $maxSlots courtyard gifts",
                                color = OasisEmeraldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { bloomFraction.coerceAtLeast(0.04f) },
                            color = OasisEmeraldLight,
                            trackColor = Color(0x441F2B4E),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (plantedItems.isEmpty()) {
                            Text(
                                text = "Complete any Sunnah run to plant your first palm, fountain, or lantern.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TravertineIvory
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SanctuaryItemType.entries.forEach { type ->
                                    val cnt = grouped[type] ?: 0
                                    if (cnt > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0x552B7A62),
                                            border = BorderStroke(0.8.dp, OasisEmeraldLight.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "$cnt× ${type.label}",
                                                color = TravertineIvory,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onStartPlantGardenRun(RunMode.PLANT_GARDEN_33) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FajrGold,
                                contentColor = TwilightIndigoDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Plant a Garden · 33× Dhikr Run",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                AndalusianBottomNavBar(
                    current = AppDestination.PERSONAL_SANCTUARY,
                    onNavigate = onNavigate
                )
            }
        }
    }
}
