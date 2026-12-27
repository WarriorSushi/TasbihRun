package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PersonPinCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbIncandescent
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.ConstructedOasisTile
import com.tasbihrun.dhikr.domain.OasisGridCell
import com.tasbihrun.dhikr.domain.OasisGroundType
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Expandable, Walkable, Zoomed-Out 3D My Oasis Screen:
 * - Prominent Oasis Seed Balance badge + helpful prompt when balance is 0 ("Do a run to earn more seeds").
 * - Build Marble Flooring or Lush Garden Grass anywhere across the surrounding 13x13 desert sand grid!
 * - Plant Date Palms, Olive Trees, Cypress, Fountains, Lanterns & Flowers on any constructed tile and watch them sprout live in 3D.
 * - Collapsible Oasis Garden Map + Tactile 360-degree Virtual Walk Joystick so you can walk freely across every area
 *   you have constructed (Courtyard, Marble Flooring, and Garden Grass) while stopping cleanly at unbuilt desert sand!
 */
@Composable
fun SanctuaryHudOverlay(
    plantedItems: List<PlantedSanctuaryItem>,
    constructedTiles: List<ConstructedOasisTile> = emptyList(),
    totalEarnedSeeds: Int = 5,
    debugSeedOverride: Int? = null,
    playerWorldX: Float = 0f,
    playerWorldZ: Float = 3.8f,
    sandBoundaryToastTrigger: Long = 0L,
    atmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN,
    onSelectAtmosphere: (SanctuaryAtmosphere) -> Unit = {},
    onBuildGroundAtCell: (OasisGridCell, OasisGroundType) -> Unit = { _, _ -> },
    onRemoveGroundAtCell: (OasisGridCell) -> Unit = {},
    onPlantAtCell: (OasisGridCell, SanctuaryItemType) -> Unit = { _, _ -> },
    onClearPropAtCell: (OasisGridCell) -> Unit = {},
    onJoystickChanged: (Float, Float) -> Unit = { _, _ -> },
    onZoomOasis: (Float) -> Unit = {},
    onStartPlantGardenRun: (RunMode) -> Unit,
    onOpenHadith: () -> Unit = {},
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val density = LocalDensity.current

    DisposableEffect(Unit) {
        onDispose { onJoystickChanged(0f, 0f) }
    }

    val groundByCell = remember(constructedTiles) {
        constructedTiles.associate { it.cell to it.groundType }
    }
    val propsByCell = remember(plantedItems, groundByCell) {
        val map = LinkedHashMap<OasisGridCell, SanctuaryItemType>()
        plantedItems.forEach { item ->
            val cell = OasisGridCell.fromSlotIndex(item.slotIndex)
            if (cell.isStarterCourtyard || groundByCell.containsKey(cell)) {
                map[cell] = item.itemType
            }
        }
        map
    }

    val spentSeeds = groundByCell.size + propsByCell.size
    val availableSeeds = debugSeedOverride ?: (totalEarnedSeeds - spentSeeds).coerceAtLeast(0)

    var selectedCell by remember { mutableStateOf(OasisGridCell(1, 1)) }
    var mapExpanded by remember { mutableStateOf(true) }
    var showNoSeedsPrompt by remember { mutableStateOf(false) }
    var showSandBoundaryHint by remember { mutableStateOf(false) }

    LaunchedEffect(sandBoundaryToastTrigger) {
        if (sandBoundaryToastTrigger > 0L) {
            showSandBoundaryHint = true
            kotlinx.coroutines.delay(2400L)
            showSandBoundaryHint = false
        }
    }

    val playerCell = remember(playerWorldX, playerWorldZ) {
        OasisGridCell(
            (playerWorldX / OasisGridCell.CELL_SIZE_METERS).roundToInt().coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS),
            (playerWorldZ / OasisGridCell.CELL_SIZE_METERS).roundToInt().coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS)
        )
    }

    fun isCellBuilt(cell: OasisGridCell): Boolean =
        cell.isStarterCourtyard || groundByCell.containsKey(cell)

    fun isAdjacentToBuilt(cell: OasisGridCell): Boolean {
        if (isCellBuilt(cell)) return false
        return isCellBuilt(OasisGridCell(cell.gx + 1, cell.gz)) ||
            isCellBuilt(OasisGridCell(cell.gx - 1, cell.gz)) ||
            isCellBuilt(OasisGridCell(cell.gx, cell.gz + 1)) ||
            isCellBuilt(OasisGridCell(cell.gx, cell.gz - 1))
    }

    val mapHScroll = rememberScrollState()
    val mapVScroll = rememberScrollState()
    LaunchedEffect(Unit) {
        // Center the 13x13 grid map right on the central starter courtyard on initial open!
        val cellStepPx = with(density) { 36.dp.toPx() }
        val centerScrollX = (cellStepPx * 3.2f).roundToInt().coerceAtLeast(0)
        val centerScrollY = (cellStepPx * 4.0f).roundToInt().coerceAtLeast(0)
        mapHScroll.scrollTo(centerScrollX)
        mapVScroll.scrollTo(centerScrollY)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Header: Clear Oasis Seed Balance + Zoom Controls + Lighting Mood Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Prominent Title + Clear Seed Balance Pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.card,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.2.dp, if (availableSeeds > 0) c.emeraldBorder else c.amberBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = if (availableSeeds > 0) c.emeraldBrand else c.amberGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "My Oasis",
                                        color = c.inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (availableSeeds > 0) c.emeraldSoft else c.amberSoft
                                    ) {
                                        Text(
                                            text = "Balance: $availableSeeds Seed${if (availableSeeds == 1) "" else "s"}",
                                            color = if (availableSeeds > 0) c.emeraldBrand else c.amberGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${propsByCell.size} planted · ${groundByCell.size} sand tiles built",
                                    color = c.inkSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }

                    // Zoom Out / Zoom In + Hadith Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = c.card,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, c.border),
                            onClick = { onZoomOasis(1.18f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomOut,
                                    contentDescription = "Zoom Out Oasis",
                                    tint = c.inkPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = c.card,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, c.border),
                            onClick = { onZoomOasis(0.84f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Zoom In Oasis",
                                    tint = c.inkPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = c.card,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, c.border),
                            onClick = onOpenHadith,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "Hadith & Meaning",
                                    tint = c.emeraldBrand,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SanctuaryAtmosphere.entries.forEach { atm ->
                        MorphingChoiceChip(
                            label = atm.label,
                            selected = atm == atmosphere,
                            activeBg = c.emeraldBrand,
                            activeText = c.onEmerald,
                            onClick = { onSelectAtmosphere(atm) }
                        )
                    }
                }

                // Gentle Walk-Boundary Hint if player walks to the edge of constructed Marble/Grass
                AnimatedVisibility(
                    visible = showSandBoundaryHint,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.95f),
                    exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.95f),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.amberSoft,
                        border = BorderStroke(1.dp, c.amberBorder),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "Build Marble or Grass on the sand to walk further!",
                            color = c.inkPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 2. Virtual Walk Joystick + Collapsible Expandable Oasis Map & 1-Tap Builder + Bottom Nav
            Column(modifier = Modifier.fillMaxWidth()) {
                // Floating Virtual Walk Joystick Row right above the Collapsible Map Sheet!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.Bottom
                ) {
                    OasisVirtualWalkJoystick(
                        compact = mapExpanded,
                        onJoystickChanged = onJoystickChanged
                    )
                }

                // Collapsible Oasis Garden Map & Sand-Expansion Builder Card
                val chevronDeg by animateFloatAsState(
                    targetValue = if (mapExpanded) 0f else 180f,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
                    label = "oasisCollapseChevron"
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = c.card,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                        // Collapsible Header Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { mapExpanded = !mapExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.GridOn,
                                    contentDescription = null,
                                    tint = c.emeraldBrand,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (mapExpanded) "Oasis Map & Builder" else "Expand Map to Build & Plant",
                                    color = c.inkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (availableSeeds > 0) c.emeraldSoft else c.amberSoft
                                ) {
                                    Text(
                                        text = "$availableSeeds Seed${if (availableSeeds == 1) "" else "s"}",
                                        color = if (availableSeeds > 0) c.emeraldBrand else c.amberGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.surfaceSubtle,
                                    border = BorderStroke(1.dp, c.border)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (mapExpanded) "Collapse" else "Open",
                                            color = c.inkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (mapExpanded) "Collapse Oasis Map" else "Expand Oasis Map",
                                            tint = c.inkPrimary,
                                            modifier = Modifier
                                                .size(17.dp)
                                                .graphicsLayer { rotationZ = chevronDeg }
                                        )
                                    }
                                }
                            }
                        }

                        // Collapsible Body: Scrollable 13x13 Sand-Expansion Map + 1-Tap Ground/Tree Builder
                        AnimatedVisibility(
                            visible = mapExpanded,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                // Scrollable 13x13 Expandable Oasis Grid (Starter Courtyard + Outer Desert Sand!)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(138.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (c.isDark) Color(0xFF231D14) else Color(0xFFEBD9B4))
                                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .horizontalScroll(mapHScroll)
                                            .verticalScroll(mapVScroll)
                                            .padding(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (gz in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                for (gx in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS) {
                                                    val cell = OasisGridCell(gx, gz)
                                                    val builtGround = groundByCell[cell]
                                                    val plantedProp = propsByCell[cell]
                                                    val built = cell.isStarterCourtyard || builtGround != null
                                                    val frontierSand = isAdjacentToBuilt(cell)
                                                    val isSel = cell == selectedCell
                                                    val hasPlayer = cell == playerCell

                                                    val tileFill = when {
                                                        cell.isWaterChannelInStarter -> if (c.isDark) Color(0xFF1F6B7A) else Color(0xFF7ACFD8)
                                                        cell.isCentralPavilion -> if (c.isDark) Color(0xFF3E4E66) else Color(0xFFDCCFA8)
                                                        builtGround == OasisGroundType.GARDEN_GRASS -> if (c.isDark) Color(0xFF1E5C3A) else Color(0xFF56AE67)
                                                        built -> if (c.isDark) Color(0xFF2E3A4E) else Color(0xFFF7F2E7)
                                                        frontierSand -> if (c.isDark) Color(0xFF362B1A) else Color(0xFFE3C892)
                                                        else -> if (c.isDark) Color(0xFF292115) else Color(0xFFDDC089)
                                                    }
                                                    val borderW by animateDpAsState(
                                                        targetValue = if (isSel) 2.4.dp else 1.dp,
                                                        animationSpec = tween(150),
                                                        label = "tileBorderW"
                                                    )
                                                    val borderColor = when {
                                                        isSel -> c.amberGold
                                                        builtGround == OasisGroundType.GARDEN_GRASS -> c.emeraldBrand
                                                        built -> c.border
                                                        frontierSand -> c.amberBorder
                                                        else -> Color.Transparent
                                                    }

                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(tileFill)
                                                            .border(borderW, borderColor, RoundedCornerShape(8.dp))
                                                            .semantics {
                                                                contentDescription = "Oasis Tile $gx,$gz"
                                                            }
                                                            .clickable {
                                                                if (!cell.isWaterChannelInStarter && !cell.isCentralPavilion) {
                                                                    selectedCell = cell
                                                                }
                                                            }
                                                    ) {
                                                        when {
                                                            plantedProp != null -> {
                                                                Icon(
                                                                    imageVector = iconForSanctuaryType(plantedProp),
                                                                    contentDescription = plantedProp.label,
                                                                    tint = if (builtGround == OasisGroundType.GARDEN_GRASS) Color.White else c.emeraldBrand,
                                                                    modifier = Modifier.size(17.dp)
                                                                )
                                                            }
                                                            hasPlayer -> {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.PersonPinCircle,
                                                                    contentDescription = "Your Traveler",
                                                                    tint = c.amberGold,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            frontierSand -> {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Add,
                                                                    contentDescription = "Build on Sand",
                                                                    tint = if (c.isDark) Color(0xFFF0C466) else Color(0xFF8C6318),
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                            built && !cell.isWaterChannelInStarter && !cell.isCentralPavilion -> {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Add,
                                                                    contentDescription = "Plant Here",
                                                                    tint = if (builtGround == OasisGroundType.GARDEN_GRASS) Color.White.copy(alpha = 0.85f) else c.emeraldBrand.copy(alpha = 0.65f),
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                val selGround = groundByCell[selectedCell]
                                val selBuilt = selectedCell.isStarterCourtyard || selGround != null
                                val selProp = propsByCell[selectedCell]

                                if (!selBuilt) {
                                    // Unbuilt Desert Sand Tile Selected: Build Marble Flooring OR Lush Garden Grass!
                                    Text(
                                        text = "Desert Sand Tile · Build ground to walk & plant (1 Seed)",
                                        color = c.inkPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.surfaceSubtle,
                                            border = BorderStroke(1.2.dp, c.amberBorder),
                                            onClick = {
                                                if (availableSeeds > 0) {
                                                    onBuildGroundAtCell(selectedCell, OasisGroundType.MARBLE_FLOOR)
                                                } else {
                                                    showNoSeedsPrompt = true
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.GridOn,
                                                    contentDescription = null,
                                                    tint = c.amberGold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Marble Floor",
                                                    color = c.inkPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.emeraldSoft,
                                            border = BorderStroke(1.2.dp, c.emeraldBorder),
                                            onClick = {
                                                if (availableSeeds > 0) {
                                                    onBuildGroundAtCell(selectedCell, OasisGroundType.GARDEN_GRASS)
                                                } else {
                                                    showNoSeedsPrompt = true
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Grass,
                                                    contentDescription = null,
                                                    tint = c.emeraldBrand,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Garden Grass",
                                                    color = c.emeraldBrand,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Constructed Tile Selected: 1-Tap Plant / Swap Trees, Fountains, Lanterns, Flowers!
                                    val groundTitle = when {
                                        selectedCell.isStarterCourtyard -> "Courtyard Plot"
                                        selGround == OasisGroundType.GARDEN_GRASS -> "Garden Grass Tile"
                                        else -> "Marble Floor Tile"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (selProp != null) {
                                                "$groundTitle: ${selProp.label}"
                                            } else {
                                                "$groundTitle · Tap below to plant (1 Seed)"
                                            },
                                            color = c.inkPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            // If outer sand tile, allow switching Marble <-> Grass free of charge!
                                            if (!selectedCell.isStarterCourtyard && selGround != null) {
                                                val swapTarget = if (selGround == OasisGroundType.MARBLE_FLOOR) {
                                                    OasisGroundType.GARDEN_GRASS
                                                } else {
                                                    OasisGroundType.MARBLE_FLOOR
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = c.surfaceSubtle,
                                                    border = BorderStroke(1.dp, c.border),
                                                    onClick = { onBuildGroundAtCell(selectedCell, swapTarget) }
                                                ) {
                                                    Text(
                                                        text = "To ${if (swapTarget == OasisGroundType.GARDEN_GRASS) "Grass" else "Marble"}",
                                                        color = c.inkSecondary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (selProp != null || !selectedCell.isStarterCourtyard) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove & Refund Seed",
                                                    tint = c.inkSecondary,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clickable {
                                                            if (selProp != null) {
                                                                onClearPropAtCell(selectedCell)
                                                            } else if (!selectedCell.isStarterCourtyard) {
                                                                onRemoveGroundAtCell(selectedCell)
                                                            }
                                                        }
                                                )
                                            }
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
                                            val isCurrent = selProp == type
                                            val chipCorner by animateDpAsState(
                                                targetValue = if (isCurrent) 16.dp else 11.dp,
                                                animationSpec = tween(160),
                                                label = "plantChipCorner"
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(chipCorner),
                                                color = if (isCurrent) c.emeraldBrand else c.surfaceSubtle,
                                                border = BorderStroke(
                                                    if (isCurrent) 1.8.dp else 1.dp,
                                                    if (isCurrent) c.emeraldBrand else c.border
                                                ),
                                                onClick = {
                                                    // Free swap if tile already has an item; costs 1 seed if empty!
                                                    if (selProp != null || availableSeeds > 0) {
                                                        onPlantAtCell(selectedCell, type)
                                                    } else {
                                                        showNoSeedsPrompt = true
                                                    }
                                                }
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
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Button(
                                    onClick = { onStartPlantGardenRun(RunMode.PLANT_GARDEN_33) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.emeraldBrand,
                                        contentColor = c.onEmerald
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Earn +1 Oasis Seed · 33-Bead Run",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                AndalusianBottomNavBar(
                    current = AppDestination.PERSONAL_SANCTUARY,
                    onNavigate = onNavigate
                )
            }
        }

        // Clear, Friendly "No Balance Seeds Left" Modal Prompt when trying to plant/build with 0 seeds!
        AnimatedVisibility(
            visible = showNoSeedsPrompt,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.96f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.modalScrim)
                    .clickable { showNoSeedsPrompt = false }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.cardElevated,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.2.dp, c.amberBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(c.amberSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = c.amberGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Balance Seeds Left",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You do not have any balance seeds right now. Complete a Dhikr run to earn more seeds and keep planting and expanding your Oasis!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.5.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                showNoSeedsPrompt = false
                                onStartPlantGardenRun(RunMode.PLANT_GARDEN_33)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emeraldBrand,
                                contentColor = c.onEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Do a 33-Bead Run (+1 Seed)", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showNoSeedsPrompt = false },
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text("Close", color = c.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactile 360-degree Virtual Thumb Joystick for walking freely across constructed Courtyard, Marble, and Grass tiles.
 */
@Composable
private fun OasisVirtualWalkJoystick(
    compact: Boolean,
    onJoystickChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val density = LocalDensity.current
    val outerSizeDp = if (compact) 84.dp else 112.dp
    val maxRadiusPx = with(density) { (if (compact) 28.dp else 38.dp).toPx() }
    var knobOffsetX by remember { mutableFloatStateOf(0f) }
    var knobOffsetY by remember { mutableFloatStateOf(0f) }
    val isDragging = abs(knobOffsetX) > 1f || abs(knobOffsetY) > 1f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = c.card,
            border = BorderStroke(1.dp, if (isDragging) c.emeraldBrand else c.border),
            shadowElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenWith,
                    contentDescription = null,
                    tint = c.emeraldBrand,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Walk",
                    color = c.inkPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(outerSizeDp)
                .semantics { contentDescription = "Oasis Walk Joystick" }
                .pointerInput(maxRadiusPx) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nx = knobOffsetX + dragAmount.x
                            val ny = knobOffsetY + dragAmount.y
                            val dist = sqrt(nx * nx + ny * ny)
                            if (dist > maxRadiusPx && dist > 0.001f) {
                                val s = maxRadiusPx / dist
                                knobOffsetX = nx * s
                                knobOffsetY = ny * s
                            } else {
                                knobOffsetX = nx
                                knobOffsetY = ny
                            }
                            // Screen +Y is downward, so invert Y so dragging UP walks forward!
                            onJoystickChanged(
                                (knobOffsetX / maxRadiusPx).coerceIn(-1f, 1f),
                                (-knobOffsetY / maxRadiusPx).coerceIn(-1f, 1f)
                            )
                        },
                        onDragEnd = {
                            knobOffsetX = 0f
                            knobOffsetY = 0f
                            onJoystickChanged(0f, 0f)
                        },
                        onDragCancel = {
                            knobOffsetX = 0f
                            knobOffsetY = 0f
                            onJoystickChanged(0f, 0f)
                        }
                    )
                }
        ) {
            val ringCol = if (isDragging) c.emeraldBrand else c.amberGold.copy(alpha = 0.78f)
            val padBg = if (c.isDark) Color(0xCC131B26) else Color(0xDDFBF8F1)
            val knobPrimary = c.emeraldBrand
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = size.minDimension * 0.47f
                drawCircle(color = padBg, radius = outerR, center = center)
                drawCircle(
                    color = ringCol,
                    radius = outerR,
                    center = center,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = if (isDragging) null else PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                    )
                )
                // Subtle compass crosshairs
                val tick = outerR * 0.65f
                drawLine(ringCol.copy(alpha = 0.25f), Offset(center.x - tick, center.y), Offset(center.x + tick, center.y), 1.2.dp.toPx())
                drawLine(ringCol.copy(alpha = 0.25f), Offset(center.x, center.y - tick), Offset(center.x, center.y + tick), 1.2.dp.toPx())

                val knobCenter = Offset(center.x + knobOffsetX, center.y + knobOffsetY)
                val knobR = size.minDimension * 0.21f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            knobPrimary.copy(alpha = 0.96f),
                            knobPrimary.copy(alpha = 0.78f)
                        ),
                        center = Offset(knobCenter.x - knobR * 0.25f, knobCenter.y - knobR * 0.25f),
                        radius = knobR * 1.4f
                    ),
                    radius = knobR,
                    center = knobCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = knobR,
                    center = knobCenter,
                    style = Stroke(width = 1.6.dp.toPx())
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
