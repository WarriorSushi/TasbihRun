package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.BeadPosition
import kotlinx.coroutines.launch
import kotlin.math.pow

private class DepartingBeadAnim(
    val id: Long,
    val progress: Animatable<Float, *>
)

/**
 * Signature Tactile Physical Rosary / Tasbih Control on a Vertical Braided Silk Cord.
 *
 * Authentic rosary motion:
 * - Primary gesture: Push / slide / flick the resting bead upward along the golden cord.
 * - As the current bead moves up, the NEXT bead immediately eases in from the bottom of the screen!
 * - On release/flick (or optional tap), the moved bead eases out slowly and gracefully all the way
 *   upward off the top of the screen while the incoming bead eases smoothly into the resting detent —
 *   so TWO beads are clearly visible travelling on the rosary cord at the same time!
 */
@Composable
fun SingleBeadTasbihWidget(
    beadPosition: BeadPosition,
    beadMaterial: BeadMaterial,
    tapToAdvanceEnabled: Boolean,
    canAdvanceNow: () -> Boolean,
    cooldownFractionRemaining: () -> Float,
    onDragTick: (Float) -> Unit,
    onBeadAdvanced: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // 0f = resting detent on lower third; >0f = dragged upward; <0f = rising up from below bottom edge!
    val activeBeadOffset = remember { Animatable(0f) }
    // Independent departing beads gliding slowly upward off the top of the screen!
    val departingBeads = remember { mutableStateListOf<DepartingBeadAnim>() }
    val topPassFlash = remember { Animatable(0f) }

    var nextDepartId by remember { mutableIntStateOf(1) }
    var isAdvancingHandOff by remember { mutableIntStateOf(0) }
    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var lastDetentBucket by remember { mutableIntStateOf(0) }
    // Input buffer (~260ms): stores an early swipe so the instant recitation cooldown ends, the bead leaps seamlessly!
    var bufferedSwipeUptimeMs by remember { mutableLongStateOf(0L) }

    val maxTravelPx = with(density) { 150.dp.toPx() }
    val flickVelocityThreshold = with(density) { -420.dp.toPx() }
    val gentleEaseOut = remember { CubicBezierEasing(0.18f, 0.85f, 0.30f, 1.0f) }
    val gentleEaseIn = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "tasbihChevronPulse")
    val idleGlow by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chevronGlow"
    )

    fun launchBeadAdvance(startSlideFraction: Float) {
        if (isAdvancingHandOff != 0) return
        isAdvancingHandOff = 1
        onBeadAdvanced()

        // 1. Spawn the moved bead into the independent departing queue so it eases out SLOWLY all the way off-screen!
        val dep = DepartingBeadAnim(
            id = (nextDepartId++).toLong(),
            progress = Animatable(startSlideFraction.coerceAtLeast(0.05f))
        )
        departingBeads.add(dep)

        scope.launch {
            dep.progress.animateTo(
                targetValue = 1.0f, // 0f = restBeadY -> 1.0f = just ~56dp above the top cord chevron line, fading away cleanly!
                animationSpec = tween(durationMillis = 740, easing = gentleEaseOut)
            )
            departingBeads.remove(dep)
        }

        scope.launch {
            topPassFlash.snapTo(1f)
            topPassFlash.animateTo(0f, animationSpec = tween(durationMillis = 520))
        }

        // 2. Simultaneously ease the NEXT bead smoothly in from below the bottom edge of the screen!
        // Departing bead glides past the top line & fades smoothly right above it (never climbing to top screen border)
        // while the incoming bead rises from below -> TWO beads clearly visible together on the rosary cord!
        scope.launch {
            val startFromBottom = (-1.15f + startSlideFraction * 0.40f).coerceIn(-1.15f, -0.50f)
            activeBeadOffset.snapTo(startFromBottom)
            activeBeadOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 640, easing = gentleEaseIn)
            )
            isAdvancingHandOff = 0
        }
    }

    val containerAlignment = when (beadPosition) {
        BeadPosition.BOTTOM_LEFT -> Alignment.BottomStart
        BeadPosition.BOTTOM_CENTER -> Alignment.BottomCenter
        BeadPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentAlignment = containerAlignment
    ) {
        val velocityTracker = remember { VelocityTracker() }

        // Full-height non-clipped visual canvas so departing rosary beads visibly ease ALL the way off the top of the screen,
        // while keeping gesture hit-testing restricted cleanly to the lower rosary touch zone!
        Box(
            modifier = Modifier
                .width(108.dp)
                .fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val cx = size.width * 0.5f
                val cordTopY = size.height - 252.dp.toPx()
                val cordBottomY = size.height
                val restBeadY = size.height - 88.dp.toPx()
                val dragTravelPx = 152.dp.toPx()
                val beadRadius = 26.dp.toPx()
                // Departing bead fades cleanly right above the top chevron line (NEVER climbs to the top border of the screen!)
                val fadeExitEndY = cordTopY - 56.dp.toPx()

                // 1. Subtle ambient shadow behind the vertical braided golden rosary cord
                drawLine(
                    color = Color(0x55060913),
                    start = Offset(cx, cordTopY + 4.dp.toPx()),
                    end = Offset(cx, cordBottomY),
                    strokeWidth = 6.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // 2. Braided Golden Silk Vertical Cord (extending seamlessly down to bottom & fading softly upward!)
                val cordWidth = 3.4.dp.toPx()
                val cordFadeTop = (cordTopY - 120.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.28f to Color(0x88F3CF82),
                            0.42f to Color(0xFFF3CF82),
                            0.88f to Color(0xFFD6AA52),
                            1.00f to Color(0xFF9E752B)
                        ),
                        startY = cordFadeTop,
                        endY = cordBottomY
                    ),
                    topLeft = Offset(cx - cordWidth * 0.5f, cordFadeTop),
                    size = Size(cordWidth, cordBottomY - cordFadeTop),
                    cornerRadius = CornerRadius(cordWidth * 0.5f, cordWidth * 0.5f)
                )

                // Diagonal silk braid twist notches along the main lower cord
                val twistStep = 7.dp.toPx()
                var ty = cordTopY + 8.dp.toPx()
                while (ty < cordBottomY - 4.dp.toPx()) {
                    drawLine(
                        color = Color(0x4D4B3108),
                        start = Offset(cx - cordWidth * 0.45f, ty),
                        end = Offset(cx + cordWidth * 0.45f, ty + 2.5.dp.toPx()),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    ty += twistStep
                }

                // 3. Upward Glowing Golden Chevron (`⌃`) cue on the cord
                val chevronY = cordTopY - 2.dp.toPx()
                val chevronW = 11.dp.toPx()
                val chevronH = 8.dp.toPx()
                val flash = topPassFlash.value
                val glowAlpha = (0.45f * idleGlow + 0.55f * flash).coerceIn(0f, 1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFE599).copy(alpha = 0.45f * glowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(cx, chevronY + 3.dp.toPx()),
                        radius = 24.dp.toPx() * (1f + 0.45f * flash)
                    ),
                    radius = 24.dp.toPx() * (1f + 0.45f * flash),
                    center = Offset(cx, chevronY + 3.dp.toPx())
                )

                // Expanding tactile golden resonance ring when a bead clicks off the top detent!
                if (flash > 0.02f) {
                    val expand = 1f - flash
                    drawCircle(
                        color = Color(0xFFFFECB3).copy(alpha = 0.72f * flash),
                        radius = (12f + expand * 34f).dp.toPx(),
                        center = Offset(cx, chevronY + 2.dp.toPx()),
                        style = Stroke(width = (2.2f * flash).dp.toPx())
                    )
                }

                val chevronPath = Path().apply {
                    moveTo(cx - chevronW, chevronY + chevronH)
                    lineTo(cx, chevronY)
                    lineTo(cx + chevronW, chevronY + chevronH)
                }
                drawPath(
                    path = chevronPath,
                    color = Color(0xFFFFE8A6).copy(alpha = (0.72f + 0.28f * glowAlpha).coerceIn(0f, 1f)),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // 4. Draw Departing Beads gliding smoothly up the cord and fading away cleanly JUST AFTER the top line!
                for (dep in departingBeads) {
                    val p = dep.progress.value.coerceIn(0f, 1f)
                    val depY = restBeadY + (fadeExitEndY - restBeadY) * p
                    // Solid all the way up the cord, then smoothly fades out just past the top chevron line!
                    val depAlpha = when {
                        depY >= cordTopY + 6.dp.toPx() -> 1f
                        else -> ((depY - fadeExitEndY) / (cordTopY + 6.dp.toPx() - fadeExitEndY)).coerceIn(0f, 1f)
                    }
                    if (depAlpha > 0.01f) {
                        drawTactile3DBead(
                            cx = cx,
                            cy = depY,
                            radius = beadRadius * (1f - 0.08f * p),
                            material = beadMaterial,
                            alpha = depAlpha,
                            cooldownRemaining = 0f
                        )
                    }
                }

                // 5. While manually dragging upward, preview the NEXT rosary bead emerging smoothly from the bottom!
                val slide = activeBeadOffset.value
                if (isAdvancingHandOff == 0 && slide > 0.10f) {
                    val peekProgress = ((slide - 0.10f) / 0.85f).coerceIn(0f, 1f)
                    val nextY = (cordBottomY + beadRadius * 1.15f) - peekProgress * (cordBottomY - restBeadY + beadRadius * 0.45f)
                    drawTactile3DBead(
                        cx = cx,
                        cy = nextY,
                        radius = beadRadius * (0.90f + 0.10f * peekProgress),
                        material = beadMaterial,
                        alpha = (0.45f + 0.55f * peekProgress).coerceIn(0f, 1f),
                        cooldownRemaining = 0f
                    )
                }

                // 6. Draw the Active Resting / Incoming Bead easing smoothly in from below the bottom screen edge!
                val activeY = if (slide >= 0f) {
                    restBeadY - slide * dragTravelPx
                } else {
                    val riseT = (1f + slide / 1.18f).coerceIn(0f, 1f)
                    (cordBottomY + beadRadius * 1.4f) + (restBeadY - (cordBottomY + beadRadius * 1.4f)) * riseT
                }
                val activeAlpha = if (slide < 0f) {
                    (1f + slide / 1.18f).coerceIn(0.20f, 1f)
                } else {
                    1f
                }
                drawTactile3DBead(
                    cx = cx,
                    cy = activeY,
                    radius = beadRadius,
                    material = beadMaterial,
                    alpha = activeAlpha,
                    cooldownRemaining = if (slide >= -0.05f) cooldownFractionRemaining().coerceIn(0f, 1f) else 0f
                )
            }

            // Dedicated ergonomic lower touch hitbox (doesn't block the Pause button at the top-right!)
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(316.dp)
                    .semantics {
                        contentDescription = if (tapToAdvanceEnabled) {
                            "Tasbih Bead Control, swipe up or tap to advance dhikr"
                        } else {
                            "Tasbih Bead Control, swipe up to advance dhikr"
                        }
                        role = Role.Button
                    }
                    .pointerInput(tapToAdvanceEnabled) {
                        if (tapToAdvanceEnabled) {
                            detectTapGestures(
                                onTap = {
                                    if (isAdvancingHandOff == 0 && canAdvanceNow()) {
                                        launchBeadAdvance(startSlideFraction = 0.04f)
                                    } else if (isAdvancingHandOff == 0) {
                                        scope.launch {
                                            activeBeadOffset.animateTo(0.12f, tween(90))
                                            activeBeadOffset.animateTo(0f, spring(dampingRatio = 0.65f))
                                        }
                                    }
                                }
                            )
                        }
                    }
                    .pointerInput(maxTravelPx) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                rawDragPx = 0f
                                lastDetentBucket = 0
                                velocityTracker.resetTracking()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                if (isAdvancingHandOff != 0) return@detectVerticalDragGestures
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                rawDragPx = (rawDragPx - dragAmount).coerceAtLeast(-maxTravelPx * 0.10f)
                                val rawFraction = (rawDragPx / maxTravelPx).coerceIn(-0.08f, 1.15f)
                                val resisted = if (rawFraction >= 0f) {
                                    rawFraction.pow(0.86f).coerceAtMost(0.98f)
                                } else {
                                    rawFraction * 0.35f
                                }

                                val bucket = (resisted * 4f).toInt().coerceIn(0, 4)
                                if (bucket > lastDetentBucket) {
                                    lastDetentBucket = bucket
                                    onDragTick(resisted)
                                }

                                scope.launch {
                                    activeBeadOffset.snapTo(resisted)
                                }
                            },
                            onDragEnd = {
                                if (isAdvancingHandOff != 0) return@detectVerticalDragGestures
                                val vy = velocityTracker.calculateVelocity().y
                                val currentSlide = activeBeadOffset.value
                                val crossedThreshold = currentSlide >= 0.30f || (currentSlide >= 0.11f && vy < flickVelocityThreshold)

                                if (crossedThreshold && canAdvanceNow()) {
                                    bufferedSwipeUptimeMs = 0L
                                    launchBeadAdvance(startSlideFraction = (currentSlide * 0.62f).coerceIn(0.10f, 0.68f))
                                } else if (crossedThreshold) {
                                    // Subway Surfers / Temple Run input buffering: queue early swipe up to 280ms!
                                    val bufferStart = android.os.SystemClock.uptimeMillis()
                                    bufferedSwipeUptimeMs = bufferStart
                                    scope.launch {
                                        activeBeadOffset.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    scope.launch {
                                        var waited = 0L
                                        while (waited < 320L && bufferedSwipeUptimeMs == bufferStart) {
                                            if (isAdvancingHandOff == 0 && canAdvanceNow()) {
                                                bufferedSwipeUptimeMs = 0L
                                                launchBeadAdvance(startSlideFraction = 0.08f)
                                                break
                                            }
                                            kotlinx.coroutines.delay(24L)
                                            waited += 24L
                                        }
                                    }
                                } else {
                                    scope.launch {
                                        activeBeadOffset.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                if (isAdvancingHandOff == 0) {
                                    scope.launch {
                                        activeBeadOffset.animateTo(0f, spring(dampingRatio = 0.72f))
                                    }
                                }
                            }
                        )
                    }
            )
        }
    }
}

private fun DrawScope.drawTactile3DBead(
    cx: Float,
    cy: Float,
    radius: Float,
    material: BeadMaterial,
    alpha: Float,
    cooldownRemaining: Float
) {
    val primary = Color(material.primaryColorHex)
    val secondary = Color(material.secondaryColorHex)
    val highlight = Color(material.highlightColorHex)
    val capMetal = Color(material.capMetalHex)

    // Soft contact drop-shadow beneath the spherical bead
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x88050811).copy(alpha = 0.55f * alpha),
                Color.Transparent
            ),
            center = Offset(cx, cy + radius * 0.24f),
            radius = radius * 1.38f
        ),
        radius = radius * 1.38f,
        center = Offset(cx, cy + radius * 0.24f)
    )

    // Subtle breath-pacing golden arc around bead
    if (cooldownRemaining > 0.03f) {
        val readyProgress = 1f - cooldownRemaining
        drawArc(
            color = Color(0xFFE8C16D).copy(alpha = 0.45f * alpha),
            startAngle = -90f,
            sweepAngle = 360f * readyProgress,
            useCenter = false,
            topLeft = Offset(cx - radius * 1.18f, cy - radius * 1.18f),
            size = Size(radius * 2.36f, radius * 2.36f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Top & Bottom Sculpted Antique Brass End-Caps (Rondelles)
    val capWidth = radius * 0.56f
    val capHeight = radius * 0.24f
    val capBrush = Brush.horizontalGradient(
        colors = listOf(
            capMetal.copy(alpha = 0.75f * alpha),
            Color(0xFFFFF0BE).copy(alpha = alpha),
            capMetal.copy(alpha = 0.85f * alpha)
        ),
        startX = cx - capWidth * 0.5f,
        endX = cx + capWidth * 0.5f
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(cx - capWidth * 0.5f, cy - radius - capHeight * 0.55f),
        size = Size(capWidth, capHeight),
        cornerRadius = CornerRadius(capHeight * 0.5f, capHeight * 0.5f)
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(cx - capWidth * 0.5f, cy + radius - capHeight * 0.45f),
        size = Size(capWidth, capHeight),
        cornerRadius = CornerRadius(capHeight * 0.5f, capHeight * 0.5f)
    )

    // 3D Spherical PBR-like Shaded Bead Body
    val lightCenter = Offset(cx - radius * 0.32f, cy - radius * 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to highlight.copy(alpha = alpha),
                0.28f to primary.copy(alpha = alpha),
                0.76f to secondary.copy(alpha = alpha),
                1.00f to Color(
                    red = (secondary.red * 0.65f),
                    green = (secondary.green * 0.65f),
                    blue = (secondary.blue * 0.65f),
                    alpha = alpha
                )
            ),
            center = lightCenter,
            radius = radius * 1.45f
        ),
        radius = radius,
        center = Offset(cx, cy)
    )

    // Subtle olive-wood grain bands when OLIVE_WOOD is selected
    if (material == BeadMaterial.OLIVE_WOOD) {
        for (i in -2..2) {
            val gy = cy + i * radius * 0.27f
            val chord = kotlin.math.sqrt((radius * radius - (gy - cy) * (gy - cy)).coerceAtLeast(0f)) * 0.85f
            drawLine(
                color = Color(0x38281506).copy(alpha = 0.24f * alpha),
                start = Offset(cx - chord, gy),
                end = Offset(cx + chord, gy + radius * 0.06f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Warm internal subsurface / caustic glow for Amber & Jade
    if (material == BeadMaterial.WARM_AMBER || material == BeadMaterial.DARK_JADE_BRASS) {
        val causticColor = if (material == BeadMaterial.WARM_AMBER) Color(0xFFFFD875) else Color(0xFF4AD0A2)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    causticColor.copy(alpha = 0.34f * alpha),
                    Color.Transparent
                ),
                center = Offset(cx + radius * 0.22f, cy + radius * 0.26f),
                radius = radius * 0.72f
            ),
            radius = radius * 0.72f,
            center = Offset(cx + radius * 0.22f, cy + radius * 0.26f)
        )
    }

    // Crisp glossy specular highlight + delicate rim outline
    val specAlpha = when (material) {
        BeadMaterial.MATTE_OBSIDIAN -> 0.28f
        BeadMaterial.OLIVE_WOOD -> 0.38f
        else -> 0.72f
    } * alpha

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = specAlpha),
                Color.White.copy(alpha = specAlpha * 0.25f),
                Color.Transparent
            ),
            center = Offset(cx - radius * 0.34f, cy - radius * 0.36f),
            radius = radius * 0.38f
        ),
        radius = radius * 0.38f,
        center = Offset(cx - radius * 0.34f, cy - radius * 0.36f)
    )

    drawCircle(
        color = capMetal.copy(alpha = 0.38f * alpha),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 1.1.dp.toPx())
    )
}
