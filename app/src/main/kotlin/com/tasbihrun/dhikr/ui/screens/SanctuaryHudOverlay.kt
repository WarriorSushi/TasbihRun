package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbIncandescent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.engine.FilamentSceneController
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import kotlin.math.roundToInt

/**
 * Interactive, Simplified My Oasis Screen:
 * - Upper ~58%: Live 360-degree 3D Oasis Courtyard where newly planted trees, fountains, flowers & lanterns
 *   VISIBLY SPROUT AND GROW out of the earth in real time!
 * - Lower sheet: Intuitive Visual Chahar-Bagh Oasis Map with 12 tappable garden plots around the 4 water channels.
 *   Tap any `+` plot to choose a tree/garden/fountain and watch it grow live in 3D!
 */
@Composable
fun SanctuaryHudOverlay(
    plantedItems: List<PlantedSanctuaryItem>,
    completedRunsCount: Int = 0,
    atmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN,
    onSelectAtmosphere: (SanctuaryAtmosphere) -> Unit = {},
    onPlantAtSlot: (slotIndex: Int, itemType: SanctuaryItemType) -> Unit = { _, _ -> },
    onClearSlot: (slotIndex: Int) -> Unit = {},
    onStartPlantGardenRun: (RunMode) -> Unit,
    onOpenHadith: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val totalPlots = FilamentSceneController.OASIS_12_PLOTS.size
    val itemsBySlot = remember(plantedItems) {
        val map = LinkedHashMap<Int, SanctuaryItemType>()
        plantedItems.forEach { item ->
            val clean = ((item.slotIndex % totalPlots) + totalPlots) % totalPlots
            map[clean] = item.itemType
        }
        map
    }

    // Every player gets 3 free starter Oasis seeds out of the box + 1 seed per completed run!
    val totalUnlockedSeeds = (3 + completedRunsCount).coerceAtMost(totalPlots)
    val availableSeeds = (totalUnlockedSeeds - itemsBySlot.size).coerceAtLeast(0)

    var selectedSlot by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Clean Minimal Top Header + Day/Dawn/Night Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.card,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = c.emeraldBrand,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "My Oasis · ${itemsBySlot.size}/$totalPlots Grown",
                                    color = c.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (availableSeeds > 0) "$availableSeeds seed${if (availableSeeds == 1) "" else "s"} ready · Tap a plot below to grow!" else "Drag 3D view to orbit · Tap any plot to edit",
                                    color = if (availableSeeds > 0) c.emeraldBrand else c.inkSecondary,
                                    fontWeight = if (availableSeeds > 0) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = c.card,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, c.border),
                        onClick = onOpenHadith,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "Hadith & Meaning",
                                tint = c.emeraldBrand,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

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
                                selectedContainerColor = c.emeraldBrand,
                                selectedLabelColor = c.onEmerald,
                                containerColor = c.card,
                                labelColor = c.inkPrimary
                            ),
                            border = BorderStroke(1.dp, if (selected) c.emeraldBrand else c.border)
                        )
                    }
                }
            }

            // 2. Simplified Interactive Visual Oasis Map & 1-Tap Plant Bar + Bottom Nav
            Column {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.card,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OASIS GARDEN MAP (TAP A PLOT)",
                                color = c.inkSecondary,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (availableSeeds > 0) c.emeraldSoft else c.surfaceSubtle
                            ) {
                                Text(
                                    text = if (availableSeeds > 0) "$availableSeeds Seeds Ready" else "Tap Run for +1 Seed",
                                    color = if (availableSeeds > 0) c.emeraldBrand else c.inkSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Interactive Bird's-Eye 2D Map of the 4-Channel Oasis Courtyard!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(118.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.bg)
                                .border(1.dp, c.border, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val waterTint = if (c.isDark) Color(0xFF1A5A68) else Color(0xFF8BD4DB)
                            val octagonTint = if (c.isDark) Color(0xFF283446) else Color(0xFFE7DEC9)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.5f
                                // 4 crossing Chahar-Bagh water channels
                                drawRect(
                                    color = waterTint,
                                    topLeft = Offset(cx - 8.dp.toPx(), 0f),
                                    size = Size(16.dp.toPx(), size.height)
                                )
                                drawRect(
                                    color = waterTint,
                                    topLeft = Offset(0f, cy - 7.dp.toPx()),
                                    size = Size(size.width, 14.dp.toPx())
                                )
                                // Center marble octagon island
                                drawCircle(
                                    color = octagonTint,
                                    radius = 16.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }

                            // 12 Interactive Plot Circles mapped directly from 3D coordinates!
                            FilamentSceneController.OASIS_12_PLOTS.forEachIndexed { idx, coords ->
                                // Map x in [-10..+10] -> [-132dp..+132dp], z in [-10..+6] -> [-40dp..+38dp]
                                val normX = (coords[0] / 10.5f).coerceIn(-1f, 1f)
                                val normZ = ((coords[1] + 2.0f) / 8.5f).coerceIn(-1f, 1f)
                                val planted = itemsBySlot[idx]
                                val isSelected = selectedSlot == idx

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = (normX * 130.dp.toPx()).roundToInt(),
                                                y = (normZ * 38.dp.toPx()).roundToInt()
                                            )
                                        }
                                        .size(if (isSelected) 30.dp else 26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                planted != null -> c.emeraldBrand
                                                isSelected -> c.amberSoft
                                                else -> c.card
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 2.2.dp else 1.2.dp,
                                            color = when {
                                                isSelected -> c.amberGold
                                                planted != null -> c.emeraldBrand
                                                availableSeeds > 0 -> c.emeraldBorder
                                                else -> c.border
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { selectedSlot = idx }
                                ) {
                                    Icon(
                                        imageVector = planted?.let { iconForSanctuaryType(it) } ?: Icons.Rounded.Add,
                                        contentDescription = "Oasis Plot ${idx + 1}",
                                        tint = when {
                                            planted != null -> c.onEmerald
                                            availableSeeds > 0 -> c.emeraldBrand
                                            else -> c.inkMuted
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val existingInSelected = itemsBySlot[selectedSlot]
                        val canPlantInSelected = existingInSelected != null || availableSeeds > 0

                        // 1-Tap Plant / Swap Picker for the Selected Plot (watches it visibly grow in 3D!)
                        AnimatedVisibility(visible = canPlantInSelected) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (existingInSelected != null) {
                                            "Plot #${selectedSlot + 1}: ${existingInSelected.label} (tap below to change)"
                                        } else {
                                            "Plot #${selectedSlot + 1}: Tap an item to plant & watch it grow!"
                                        },
                                        color = c.inkPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (existingInSelected != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Clear Plot",
                                            tint = c.inkSecondary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onClearSlot(selectedSlot) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SanctuaryItemType.entries.forEach { type ->
                                        val isCurrent = existingInSelected == type
                                        Surface(
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (isCurrent) c.emeraldBrand else c.surfaceSubtle,
                                            border = BorderStroke(1.dp, if (isCurrent) c.emeraldBrand else c.border),
                                            onClick = { onPlantAtSlot(selectedSlot, type) }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = iconForSanctuaryType(type),
                                                    contentDescription = null,
                                                    tint = if (isCurrent) c.onEmerald else c.emeraldBrand,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = shortLabelForType(type),
                                                    color = if (isCurrent) c.onEmerald else c.inkPrimary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        Button(
                            onClick = { onStartPlantGardenRun(RunMode.PLANT_GARDEN_33) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emeraldBrand,
                                contentColor = c.onEmerald
                            ),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "Earn +1 Oasis Seed · 33-Bead Run",
                                fontWeight = FontWeight.Bold,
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

private fun iconForSanctuaryType(type: SanctuaryItemType): ImageVector = when (type) {
    SanctuaryItemType.DATE_PALM, SanctuaryItemType.OLIVE_TREE, SanctuaryItemType.CYPRESS_TREE -> Icons.Rounded.Park
    SanctuaryItemType.TIERED_FOUNTAIN -> Icons.Rounded.WaterDrop
    SanctuaryItemType.BRASS_LANTERN -> Icons.Rounded.WbIncandescent
    SanctuaryItemType.FLOWER_BED -> Icons.Rounded.LocalFlorist
}

private fun shortLabelForType(type: SanctuaryItemType): String = when (type) {
    SanctuaryItemType.DATE_PALM -> "Date Palm"
    SanctuaryItemType.OLIVE_TREE -> "Olive Tree"
    SanctuaryItemType.CYPRESS_TREE -> "Cypress"
    SanctuaryItemType.TIERED_FOUNTAIN -> "Fountain"
    SanctuaryItemType.BRASS_LANTERN -> "Lantern"
    SanctuaryItemType.FLOWER_BED -> "Flowers"
}
