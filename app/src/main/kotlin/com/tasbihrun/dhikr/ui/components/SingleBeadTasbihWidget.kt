package com.tasbihrun.dhikr.ui.components

import android.os.SystemClock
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
import androidx.compose.ui.BiasAlignment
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

private class DepartingBeadAnim(
    val id: Long,
    val progress: Animatable<Float, *>
)

/**
 * Tactile Single-Bead Tasbih Cord with 1:1 Relative Runner Coupling:
 * - Moving the bead from its starting rest position (0.0) up toward the top chevron (1.0) moves the 3D runner
 *   proportionally toward the upcoming golden globe.
 * - When the bead reaches the final point at the top (1.0), the runner hits the golden globe!
 * - If the user moves the bead partway and releases/lowers it back down without completing,
 *   the bead returns to rest while the runner stops right where they are (never sliding backward).
 */
@Composable
fun SingleBeadTasbihWidget(
    beadPosition: BeadPosition,
    beadHorizontalBias: Float = beadPosition.defaultHorizontalBias,
    beadVerticalOffset: Float = 0.38f,
    beadMaterial: BeadMaterial,
    tapToAdvanceEnabled: Boolean,
    canAdvanceNow: () -> Boolean,
    cooldownFractionRemaining: () -> Float,
    onDragStart: () -> Unit = {},
    onDragMotion: (fraction: Float, velocityNorm: Float) -> Unit,
    onDragReleasedIncomplete: () -> Unit = {},
    onBeadCompletingProgress: (fraction: Float) -> Unit = {},
    onBeadAdvanced: (flickSpeedFactor: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val activeBeadOffset = remember { Animatable(0f) }
    val departingBeads = remember { mutableStateListOf<DepartingBeadAnim>() }
    val topPassFlash = remember { Animatable(0f) }

    var nextDepartId by remember { mutableIntStateOf(1) }
    var isAdvancingHandOff by remember { mutableIntStateOf(0) }
    var completedDuringCurrentGesture by remember { mutableIntStateOf(0) }
    var rawDragPx by remember { mutableFloatStateOf(0f) }
    var lastDetentBucket by remember { mutableIntStateOf(0) }
    var bufferedSwipeUptimeMs by remember { mutableLongStateOf(0L) }
    var lastTapUptimeMs by remember { mutableLongStateOf(0L) }

    val maxTravelPx = with(density) { 148.dp.toPx() }
    val flickVelocityThreshold = with(density) { -380.dp.toPx() }
    val sprintFlickPxPerSec = with(density) { 1650.dp.toPx() }
    val gentleEaseOut = remember { CubicBezierEasing(0.18f, 0.85f, 0.30f, 1.0f) }
    val gentleEaseIn = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "tasbihChevronPulse")
    val idleGlow by infiniteTransition.animateFloat(
        initialValue = 0.60f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chevronGlow"
    )

    fun launchBeadAdvance(startSlideFraction: Float, flickSpeedFactor: Float, startNewGestureAnchor: Boolean = false) {
        if (isAdvancingHandOff != 0) return
        isAdvancingHandOff = 1
        val clampedSpeed = flickSpeedFactor.coerceIn(0.10f, 1.0f)
        if (startNewGestureAnchor) {
            onDragStart()
        }
        onBeadAdvanced(clampedSpeed)

        // Smooth, unhurried tactile bead depart & next-bead rise matching natural human stride cadence!
        val remainingFrac = (1.0f - startSlideFraction.coerceIn(0f, 1f)).coerceIn(0.08f, 1.0f)
        val toGoalMs = (240 + (remainingFrac * (300 - clampedSpeed * 130)).toInt()).coerceIn(220, 520)
        val arriveMs = (480 - (clampedSpeed * 160).toInt()).coerceIn(300, 500)

        val dep = DepartingBeadAnim(
            id = (nextDepartId++).toLong(),
            progress = Animatable(startSlideFraction.coerceIn(0.03f, 0.99f))
        )
        departingBeads.add(dep)

        scope.launch {
            // Phase 1: Reach the exact top chevron final point (0.86 of dep trajectory corresponds to cordTopY = 1.0 of drag!)
            dep.progress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = toGoalMs, easing = gentleEaseOut)
            ) {
                onBeadCompletingProgress(value.coerceIn(0f, 1f))
            }
            onBeadCompletingProgress(1.0f)
            departingBeads.remove(dep)
        }

        scope.launch {
            topPassFlash.snapTo(1f)
            topPassFlash.animateTo(0f, animationSpec = tween(durationMillis = 440))
        }

        scope.launch {
            val startFromBottom = (-1.12f + startSlideFraction * 0.40f).coerceIn(-1.12f, -0.48f)
            activeBeadOffset.snapTo(startFromBottom)
            activeBeadOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = arriveMs, easing = gentleEaseIn)
            )
            isAdvancingHandOff = 0
        }
    }

    // Continuous 2D placement: horizontal bias (0.06..0.94) + comfortable elevated vertical offset (0..1)!
    val clampedX = beadHorizontalBias.coerceIn(0.06f, 0.94f)
    val clampedY = beadVerticalOffset.coerceIn(0f, 1f)
    val containerAlignment = BiasAlignment(
        horizontalBias = clampedX * 2f - 1f,
        verticalBias = 1f
    )
    val extraBottomLiftDp = (48f + clampedY * 180f).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentAlignment = containerAlignment
    ) {
        val velocityTracker = remember { VelocityTracker() }

        Box(
            modifier = Modifier
                .width(108.dp)
                .fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val extraLiftPx = extraBottomLiftDp.toPx()
                val cordTopY = size.height - 256.dp.toPx() - extraLiftPx
                val cordBottomY = size.height
                val restBeadY = size.height - 96.dp.toPx() - extraLiftPx
                val dragTravelPx = 148.dp.toPx()
                val beadRadius = 26.dp.toPx()
                val fadeExitEndY = cordTopY - 54.dp.toPx()

                // Soft cord shadow
                drawLine(
                    color = Color(0x55060913),
                    start = Offset(cx, cordTopY + 4.dp.toPx()),
                    end = Offset(cx, cordBottomY),
                    strokeWidth = 6.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Golden braided silk vertical cord
                val cordWidth = 3.4.dp.toPx()
                val cordFadeTop = (cordTopY - 110.dp.toPx()).coerceAtLeast(0f)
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

                val chevronY = cordTopY - 2.dp.toPx()
                val chevronW = 11.dp.toPx()
                val chevronH = 8.dp.toPx()
                val flash = topPassFlash.value
                val glowAlpha = (0.50f * idleGlow + 0.50f * flash).coerceIn(0f, 1f)

                if (flash > 0.02f) {
                    val expand = 1f - flash
                    drawCircle(
                        color = Color(0xFFFFECB3).copy(alpha = 0.72f * flash),
                        radius = (12f + expand * 30f).dp.toPx(),
                        center = Offset(cx, chevronY + 2.dp.toPx()),
                        style = Stroke(width = (2.0f * flash).dp.toPx())
                    )
                }

                val chevronPath = Path().apply {
                    moveTo(cx - chevronW, chevronY + chevronH)
                    lineTo(cx, chevronY)
                    lineTo(cx + chevronW, chevronY + chevronH)
                }
                drawPath(
                    path = chevronPath,
                    color = Color(0xFFFFE8A6).copy(alpha = (0.76f + 0.24f * glowAlpha).coerceIn(0f, 1f)),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                for (dep in departingBeads) {
                    val p = dep.progress.value.coerceIn(0f, 1f)
                    val depY = restBeadY + (fadeExitEndY - restBeadY) * p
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

            Box(
                modifier = Modifier
                    .padding(bottom = extraBottomLiftDp)
                    .width(108.dp)
                    .height(324.dp)
                    .semantics {
                        contentDescription = "Tasbih Bead Control, slide up fast to sprint or gently to jog"
                        role = Role.Button
                    }
                    .pointerInput(tapToAdvanceEnabled) {
                        if (tapToAdvanceEnabled) {
                            detectTapGestures(
                                onTap = {
                                    val nowTap = SystemClock.uptimeMillis()
                                    val dtTap = (nowTap - lastTapUptimeMs).coerceAtLeast(1L)
                                    lastTapUptimeMs = nowTap
                                    val tapSpeedFactor = when {
                                        dtTap < 360L -> 0.92f
                                        dtTap < 650L -> 0.72f
                                        else -> 0.48f
                                    }
                                    if (isAdvancingHandOff == 0 && canAdvanceNow()) {
                                        launchBeadAdvance(
                                            startSlideFraction = 0.04f,
                                            flickSpeedFactor = tapSpeedFactor,
                                            startNewGestureAnchor = true
                                        )
                                    } else if (isAdvancingHandOff == 0) {
                                        scope.launch {
                                            activeBeadOffset.animateTo(0.12f, tween(80))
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
                                completedDuringCurrentGesture = 0
                                velocityTracker.resetTracking()
                                if (isAdvancingHandOff == 0) {
                                    onDragStart()
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                if (isAdvancingHandOff != 0 || completedDuringCurrentGesture != 0) return@detectVerticalDragGestures
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                rawDragPx = (rawDragPx - dragAmount).coerceIn(-maxTravelPx * 0.08f, maxTravelPx * 1.06f)
                                val rawFraction = (rawDragPx / maxTravelPx).coerceIn(-0.06f, 1.02f)
                                val linearFraction = if (rawFraction >= 0f) {
                                    rawFraction.coerceIn(0f, 1.0f)
                                } else {
                                    rawFraction * 0.30f
                                }

                                val instantVy = (-dragAmount * 60f / sprintFlickPxPerSec).coerceIn(0f, 1f)
                                val bucket = (linearFraction * 4f).toInt().coerceIn(0, 4)
                                if (bucket > lastDetentBucket) {
                                    lastDetentBucket = bucket
                                }
                                // Continuous 1:1 update every drag frame so the runner moves proportionally with the bead!
                                onDragMotion(linearFraction.coerceAtLeast(0f), instantVy)

                                // Seamlessly launch into the jump the moment a steady slide reaches 78% up the cord
                                // (matching the exact point where the grounded runner reaches the takeoff mark — zero dead-stop!)
                                if (linearFraction >= 0.78f && canAdvanceNow()) {
                                    completedDuringCurrentGesture = 1
                                    val vy = velocityTracker.calculateVelocity().y
                                    val speedFactor = (abs(minOf(0f, vy)) / sprintFlickPxPerSec).coerceIn(0.35f, 1.0f)
                                    launchBeadAdvance(
                                        startSlideFraction = linearFraction.coerceIn(0.76f, 0.94f),
                                        flickSpeedFactor = speedFactor,
                                        startNewGestureAnchor = false
                                    )
                                } else {
                                    scope.launch {
                                        activeBeadOffset.snapTo(linearFraction)
                                    }
                                }
                            },
                            onDragEnd = {
                                if (completedDuringCurrentGesture != 0 || isAdvancingHandOff != 0) {
                                    completedDuringCurrentGesture = 0
                                    return@detectVerticalDragGestures
                                }
                                val vy = velocityTracker.calculateVelocity().y
                                val currentSlide = activeBeadOffset.value
                                // Responsive, natural completion: either slid halfway up (>= 0.48) OR flicked upward!
                                // If moved partway (< 0.48) and lowered/released back down, the runner gently brakes to a grounded stop!
                                val isUpwardFlick = currentSlide >= 0.12f && vy < flickVelocityThreshold
                                val reachedUpperHalf = currentSlide >= 0.48f
                                val crossedThreshold = reachedUpperHalf || isUpwardFlick
                                val flickSpeedFactor = (abs(minOf(0f, vy)) / sprintFlickPxPerSec).coerceIn(0.24f, 1.0f)

                                if (crossedThreshold && canAdvanceNow()) {
                                    bufferedSwipeUptimeMs = 0L
                                    launchBeadAdvance(
                                        startSlideFraction = currentSlide.coerceIn(0.08f, 0.96f),
                                        flickSpeedFactor = flickSpeedFactor,
                                        startNewGestureAnchor = false
                                    )
                                } else if (crossedThreshold) {
                                    val bufferStart = SystemClock.uptimeMillis()
                                    bufferedSwipeUptimeMs = bufferStart
                                    onDragReleasedIncomplete()
                                    scope.launch {
                                        activeBeadOffset.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    scope.launch {
                                        var waited = 0L
                                        while (waited < 320L && bufferedSwipeUptimeMs == bufferStart) {
                                            if (isAdvancingHandOff == 0 && canAdvanceNow()) {
                                                bufferedSwipeUptimeMs = 0L
                                                launchBeadAdvance(
                                                    startSlideFraction = 0.08f,
                                                    flickSpeedFactor = flickSpeedFactor,
                                                    startNewGestureAnchor = true
                                                )
                                                break
                                            }
                                            delay(20L)
                                            waited += 20L
                                        }
                                    }
                                } else {
                                    // Incomplete drag! Bead returns smoothly down to rest while runner stops right where they are!
                                    onDragReleasedIncomplete()
                                    scope.launch {
                                        activeBeadOffset.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.76f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                completedDuringCurrentGesture = 0
                                if (isAdvancingHandOff == 0) {
                                    onDragReleasedIncomplete()
                                    scope.launch {
                                        activeBeadOffset.animateTo(0f, spring(dampingRatio = 0.76f))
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

    if (cooldownRemaining > 0.03f) {
        val readyProgress = 1f - cooldownRemaining
        drawArc(
            color = Color(0xFFE8C16D).copy(alpha = 0.55f * alpha),
            startAngle = -90f,
            sweepAngle = 360f * readyProgress,
            useCenter = false,
            topLeft = Offset(cx - radius * 1.18f, cy - radius * 1.18f),
            size = Size(radius * 2.36f, radius * 2.36f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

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

    if (material == BeadMaterial.OLIVE_WOOD) {
        for (i in -2..2) {
            val gy = cy + i * radius * 0.27f
            val chord = sqrt((radius * radius - (gy - cy) * (gy - cy)).coerceAtLeast(0f)) * 0.85f
            drawLine(
                color = Color(0x38281506).copy(alpha = 0.24f * alpha),
                start = Offset(cx - chord, gy),
                end = Offset(cx + chord, gy + radius * 0.06f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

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
