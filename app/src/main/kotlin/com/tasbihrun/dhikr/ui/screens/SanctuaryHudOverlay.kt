package com.tasbihrun.dhikr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.ui.theme.EmeraldBorder
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle

/**
 * Clean, Solid, High-Legibility HUD over the interactive 3D My Oasis (Personal Sanctuary) viewer.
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Solid Header Pill + Atmosphere Chips (100% readable against Dawn, Sunrise & Night skies!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureCardWhite,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, StoneBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "My Oasis",
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = EmeraldBrand,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Drag to look around · Pinch to zoom",
                                        color = InkSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = PureCardWhite,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, StoneBorder),
                        onClick = onOpenHadith,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "Hadith & Meaning",
                                tint = EmeraldBrand,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SanctuaryAtmosphere.entries.forEach { atm ->
                        val selected = atm == atmosphere
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectAtmosphere(atm) },
                            label = {
                                Text(
                                    text = atm.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldBrand,
                                selectedLabelColor = Color.White,
                                containerColor = PureCardWhite,
                                labelColor = InkPrimary
                            ),
                            border = BorderStroke(1.dp, if (selected) EmeraldBrand else StoneBorder)
                        )
                    }
                }
            }

            // Bottom Solid Oasis Growth Card + Bottom Nav
            Column {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PureCardWhite,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, StoneBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "YOUR OASIS GARDEN",
                                color = InkSecondary,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${plantedItems.size} / $maxSlots planted",
                                color = EmeraldBrand,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { bloomFraction.coerceAtLeast(0.04f) },
                            color = EmeraldBrand,
                            trackColor = StoneSurfaceSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (plantedItems.isEmpty()) {
                            Text(
                                text = "Finish any dhikr session to plant your first date palm, fountain, or lantern here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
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
                                            color = EmeraldSoft,
                                            border = BorderStroke(1.dp, EmeraldBorder)
                                        ) {
                                            Text(
                                                text = "$cnt× ${type.label}",
                                                color = EmeraldBrand,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onStartPlantGardenRun(RunMode.PLANT_GARDEN_33) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBrand,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Grow Oasis · 33-Bead Session",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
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
