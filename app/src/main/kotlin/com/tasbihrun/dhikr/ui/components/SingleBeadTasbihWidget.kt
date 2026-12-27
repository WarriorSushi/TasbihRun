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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Departing bead animated in the exact same unified [cordUnits] space as the active & subsequent beads:
 * - u = 0.0f -> restBeadY
 * - u = 1.0f -> cordTopY (top golden chevron)
 * - u = 1.38f -> soft exit dissolve above the chevron
 */
private class DepartingCordBead(
    val id: Long,
    val cordU: Animatable<Float, *>
)

/**
 * Ultra-Smooth Continuous Silk-Cord Tasbih Bead Control:
 * - Uses one unified coordinate system (`1.0 cordUnit == dragTravelPx == 152.dp`) where the subsequent bead
 *   is physically coupled on the same silk cord exactly `1.0 cordUnit` behind the active bead (`u_next = u_active - 1.0f`).
 * - At the moment of completion/handoff, the departing bead continues from `u_handoff` and the subsequent bead
 *   becomes the new active bead at `u_handoff - 1.0f` — guaranteeing 0.00px position continuity and preserved velocity
 *   with zero 1-frame jumps, zero flicker, and zero touch lockout!
 */
private const val AUTO_COMMIT_CORD_U = 0.68f
private val DepartMomentumEasing = CubicBezierEasing(0.12f, 0.34f, 0.28f, 1.0f)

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
    onBeadAdvanced: (flickSpeedFactor: Float, handoffU: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Unified cord-unit coordinate of the active bead:
    // -1.0f = subsequent bead entry point below restBeadY
    //  0.0f = exact restBeadY
    // +1.0f = exact cordTopY (top chevron)
    var isFingerDragging by remember { mutableStateOf(false) }
    var fingerCordU by remember { mutableFloatStateOf(0f) }
    val settleAnimU = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val departingBeads = remember { mutableStateListOf<DepartingCordBead>() }
    val topPassFlash = remember { Animatable(0f) }

    var nextDepartId by remember { mutableIntStateOf(1) }
    var completedDuringCurrentGesture by remember { mutableStateOf(false) }
    var dragStartAnchorU by remember { mutableFloatStateOf(0f) }
    var rawDragDeltaPx by remember { mutableFloatStateOf(0f) }
    var bufferedSwipeUptimeMs by remember { mutableLongStateOf(0L) }
    var lastTapUptimeMs by remember { mutableLongStateOf(0L) }

    val dragTravelPx = with(density) { 152.dp.toPx() }
    val flickVelocityThreshold = with(density) { -360.dp.toPx() }
    val sprintFlickPxPerSec = with(density) { 1650.dp.toPx() }

    val infiniteTransition = rememberInfiniteTransition(label = "tasbihChevronPulse")
    val idleGlow by infiniteTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chevronGlow"
    )

    val liveActiveU = if (isFingerDragging) fingerCordU else settleAnimU.value

    fun triggerChevronPulse() {
        scope.launch {
            topPassFlash.snapTo(1f)
            topPassFlash.animateTo(0f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    /**
     * Seamless C0 + C1 continuous handoff:
     * 1. Current bead at [handoffU] becomes a [DepartingCordBead] at exact [handoffU] (0.00px jump!) and glides through 1.0 -> 1.38.
     * 2. The coupled subsequent bead (which was already drawn at [handoffU - 1.0f]!) becomes the new active bead at
     *    exact [handoffU - 1.0f] (0.00px jump!) and glides smoothly into rest (0.0f) via a critically-damped silk-cord spring!
     */
    fun handOffBeadAdvance(
        handoffU: Float,
        upwardVelocityPxPerSec: Float,
        flickSpeedFactor: Float,
        startNewGestureAnchor: Boolean
    ) {
        val clampedHandoffU = handoffU.coerceIn(-0.15f, 1.02f)
        val clampedSpeed = flickSpeedFactor.coerceIn(0.14f, 1.0f)
        val velCordUnitsPerSec = (upwardVelocityPxPerSec / dragTravelPx).coerceIn(1.4f, 9.5f)

        isFingerDragging = false
        settleJob?.cancel()

        if (startNewGestureAnchor) {
            onDragStart()
        }
        onBeadAdvanced(clampedSpeed, clampedHandoffU.coerceIn(0f, 1f))

        // 1. Departing bead continues seamlessly with preserved initial momentum from exact clampedHandoffU -> 1.36f!
        val dep = DepartingCordBead(
            id = (nextDepartId++).toLong(),
            cordU = Animatable(clampedHandoffU)
        )
        departingBeads.add(dep)
        var pulsedChevron = clampedHandoffU >= 0.98f
        if (pulsedChevron) {
            triggerChevronPulse()
        }

        scope.launch {
            val exitTargetU = 1.36f
            val distRemaining = (exitTargetU - clampedHandoffU).coerceAtLeast(0.10f)
            // Tuned so clampedHandoffU -> 1.00f (top chevron) takes ~155ms from 0.74f and ~265ms from a low flick,
            // matching the runner's exact athletic leap into the golden globe at curU == 1.00f!
            val baseDur = 210f + distRemaining * 270f - clampedSpeed * 55f
            val departDurationMs = baseDur.toInt().coerceIn(250, 480)
            dep.cordU.animateTo(
                targetValue = exitTargetU,
                animationSpec = tween(durationMillis = departDurationMs, easing = DepartMomentumEasing)
            ) {
                val curU = value
                onBeadCompletingProgress(curU.coerceIn(0f, 1f))
                if (!pulsedChevron && curU >= 0.96f) {
                    pulsedChevron = true
                    triggerChevronPulse()
                }
            }
            onBeadCompletingProgress(1.0f)
            departingBeads.remove(dep)
        }

        // 2. Subsequent bead seamlessly becomes the new active bead from its exact live position (clampedHandoffU - 1.0f) -> 0.0f!
        val exactSubsequentStartU = (clampedHandoffU - 1.0f).coerceIn(-1.0f, -0.04f)
        fingerCordU = exactSubsequentStartU
        settleJob = scope.launch {
            settleAnimU.snapTo(exactSubsequentStartU)
            settleAnimU.animateTo(
                targetValue = 0f,
                initialVelocity = velCordUnitsPerSec.coerceIn(1.2f, 4.2f),
                animationSpec = spring(
                    dampingRatio = 0.92f, // Critically damped silk cord: weighty, smooth, zero rubbery bounce!
                    stiffness = 290f
                )
            )
        }
    }

    // Safety watcher: if finger reaches the top commit zone while cooldown has a few ms remaining,
    // fire automatically the instant cooldown clears so a held top bead never stalls!
    LaunchedEffect(isFingerDragging, fingerCordU >= AUTO_COMMIT_CORD_U, completedDuringCurrentGesture) {
        if (isFingerDragging && !completedDuringCurrentGesture && fingerCordU >= AUTO_COMMIT_CORD_U) {
            while (isFingerDragging && !completedDuringCurrentGesture && fingerCordU >= AUTO_COMMIT_CORD_U) {
                if (canAdvanceNow()) {
                    completedDuringCurrentGesture = true
                    handOffBeadAdvance(
                        handoffU = fingerCordU,
                        upwardVelocityPxPerSec = dragTravelPx * 3.4f,
                        flickSpeedFactor = 0.62f,
                        startNewGestureAnchor = false
                    )
                    break
                }
                delay(16L)
            }
        }
    }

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
                val restBeadY = size.height - 96.dp.toPx() - extraLiftPx
                val cordTopY = restBeadY - dragTravelPx
                val cordBottomY = (restBeadY + dragTravelPx + 44.dp.toPx()).coerceAtMost(size.height)
                val beadRadius = 26.dp.toPx()

                fun cordUToScreenY(u: Float): Float = restBeadY - u * dragTravelPx

                fun cordUToAlpha(u: Float): Float = when {
                    u > 1.0f -> {
                        val t = (1f - ((u - 1.0f) / 0.38f)).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    }
                    u <= -0.96f -> 0f
                    u < -0.38f -> {
                        val t = ((u + 0.96f) / 0.58f).coerceIn(0f, 1f)
                        t * t * (3f - 2f * t)
                    }
                    else -> 1f
                }

                fun cordUToScale(u: Float): Float = when {
                    u > 1.0f -> (1f - 0.10f * ((u - 1.0f) / 0.38f).coerceIn(0f, 1f))
                    u < 0f -> (1f - 0.08f * (-u).coerceIn(0f, 1f))
                    else -> 1f
                }

                // Soft cord shadow
                drawLine(
                    color = Color(0x44060913),
                    start = Offset(cx, cordTopY + 4.dp.toPx()),
                    end = Offset(cx, (cordBottomY - 12.dp.toPx()).coerceAtLeast(cordTopY + 8.dp.toPx())),
                    strokeWidth = 5.6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Golden braided silk vertical cord (tapered fade at both top and bottom ends)
                val cordWidth = 3.4.dp.toPx()
                val cordFadeTop = (cordTopY - 104.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.24f to Color(0x88F3CF82),
                            0.40f to Color(0xFFF3CF82),
                            0.82f to Color(0xFFD6AA52),
                            0.94f to Color(0x889E752B),
                            1.00f to Color.Transparent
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
                        radius = (12f + expand * 28f).dp.toPx(),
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

                // 1. Departing beads gliding smoothly past the top chevron
                for (dep in departingBeads) {
                    val u = dep.cordU.value
                    val alpha = cordUToAlpha(u)
                    if (alpha > 0.01f) {
                        val cy = cordUToScreenY(u)
                        if (cy <= cordBottomY + beadRadius * 1.5f) {
                            drawTactile3DBead(
                                cx = cx,
                                cy = cy,
                                radius = beadRadius * cordUToScale(u),
                                material = beadMaterial,
                                alpha = alpha,
                                cooldownRemaining = 0f
                            )
                        }
                    }
                }

                // 2. Coupled subsequent bead on the exact same silk cord (u_subsequent = liveActiveU - 1.0f)!
                val subsequentU = liveActiveU - 1.0f
                val subsequentAlpha = cordUToAlpha(subsequentU)
                if (subsequentAlpha > 0.015f) {
                    val subCy = cordUToScreenY(subsequentU)
                    if (subCy <= cordBottomY + beadRadius * 1.4f) {
                        drawTactile3DBead(
                            cx = cx,
                            cy = subCy,
                            radius = beadRadius * cordUToScale(subsequentU),
                            material = beadMaterial,
                            alpha = subsequentAlpha,
                            cooldownRemaining = 0f
                        )
                    }
                }

                // 3. Primary active bead under the player's thumb
                val activeAlpha = cordUToAlpha(liveActiveU)
                if (activeAlpha > 0.01f) {
                    drawTactile3DBead(
                        cx = cx,
                        cy = cordUToScreenY(liveActiveU),
                        radius = beadRadius * cordUToScale(liveActiveU),
                        material = beadMaterial,
                        alpha = activeAlpha,
                        cooldownRemaining = if (liveActiveU >= -0.08f) cooldownFractionRemaining().coerceIn(0f, 1f) else 0f
                    )
                }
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
                                        dtTap < 360L -> 0.90f
                                        dtTap < 650L -> 0.68f
                                        else -> 0.48f
                                    }
                                    val currentU = if (isFingerDragging) fingerCordU else settleAnimU.value
                                    if (canAdvanceNow()) {
                                        handOffBeadAdvance(
                                            handoffU = currentU.coerceAtLeast(-0.08f),
                                            upwardVelocityPxPerSec = dragTravelPx * (3.2f + tapSpeedFactor * 2.2f),
                                            flickSpeedFactor = tapSpeedFactor,
                                            startNewGestureAnchor = true
                                        )
                                    } else {
                                        settleJob?.cancel()
                                        settleJob = scope.launch {
                                            settleAnimU.animateTo(0.10f, tween(75))
                                            settleAnimU.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 320f))
                                        }
                                    }
                                }
                            )
                        }
                    }
                    .pointerInput(dragTravelPx) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                completedDuringCurrentGesture = false
                                rawDragDeltaPx = 0f
                                velocityTracker.resetTracking()
                                settleJob?.cancel()
                                // Grab the bead cleanly from its exact current live coordinate (even mid-settle!)
                                val currentU = if (isFingerDragging) fingerCordU else settleAnimU.value
                                dragStartAnchorU = currentU.coerceIn(-0.35f, 0.45f)
                                fingerCordU = dragStartAnchorU
                                isFingerDragging = true
                                onDragStart()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                if (completedDuringCurrentGesture) return@detectVerticalDragGestures
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                rawDragDeltaPx += -dragAmount
                                val nextU = dragStartAnchorU + (rawDragDeltaPx / dragTravelPx)
                                val clampedU = if (nextU >= 0f) {
                                    nextU.coerceAtMost(1.0f)
                                } else {
                                    // Soft downward resistance below rest position
                                    (nextU * 0.32f).coerceAtLeast(-0.35f)
                                }

                                // Direct synchronous float assignment = zero coroutine jitter at 120Hz!
                                fingerCordU = clampedU

                                val instantVy = (-dragAmount * 60f / sprintFlickPxPerSec).coerceIn(0f, 1f)
                                onDragMotion(clampedU.coerceIn(0f, 1f), instantVy)

                                // Seamless automatic handoff as the bead enters the upper jump zone (74% up the cord)
                                // so over the final 74% -> 100% glide through the golden chevron, the runner leaps and
                                // hits the golden globe at the exact frame the bead reaches 100%!
                                if (clampedU >= AUTO_COMMIT_CORD_U && canAdvanceNow()) {
                                    completedDuringCurrentGesture = true
                                    val vyPxPerSec = abs(minOf(0f, velocityTracker.calculateVelocity().y))
                                    val speedFactor = (vyPxPerSec / sprintFlickPxPerSec).coerceIn(0.38f, 1.0f)
                                    handOffBeadAdvance(
                                        handoffU = clampedU,
                                        upwardVelocityPxPerSec = maxOf(vyPxPerSec, dragTravelPx * 3.4f),
                                        flickSpeedFactor = speedFactor,
                                        startNewGestureAnchor = false
                                    )
                                }
                            },
                            onDragEnd = {
                                if (completedDuringCurrentGesture) {
                                    completedDuringCurrentGesture = false
                                    return@detectVerticalDragGestures
                                }
                                val rawVy = velocityTracker.calculateVelocity().y
                                val upVelPxPerSec = abs(minOf(0f, rawVy))
                                val currentU = fingerCordU
                                isFingerDragging = false

                                val isUpwardFlick = currentU >= 0.10f && rawVy < flickVelocityThreshold
                                val reachedUpperHalf = currentU >= 0.38f
                                val crossedThreshold = reachedUpperHalf || isUpwardFlick
                                val flickSpeedFactor = (upVelPxPerSec / sprintFlickPxPerSec).coerceIn(0.24f, 1.0f)

                                if (crossedThreshold && canAdvanceNow()) {
                                    bufferedSwipeUptimeMs = 0L
                                    handOffBeadAdvance(
                                        handoffU = currentU,
                                        upwardVelocityPxPerSec = maxOf(upVelPxPerSec, dragTravelPx * 3.0f),
                                        flickSpeedFactor = flickSpeedFactor,
                                        startNewGestureAnchor = false
                                    )
                                } else if (crossedThreshold) {
                                    // Swipe arrived slightly before cooldown finished: settle smoothly & fire as soon as ready!
                                    val bufferStart = SystemClock.uptimeMillis()
                                    bufferedSwipeUptimeMs = bufferStart
                                    onDragReleasedIncomplete()
                                    settleJob?.cancel()
                                    settleJob = scope.launch {
                                        settleAnimU.snapTo(currentU)
                                        settleAnimU.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 300f)
                                        )
                                    }
                                    scope.launch {
                                        var waited = 0L
                                        while (waited < 320L && bufferedSwipeUptimeMs == bufferStart) {
                                            if (!isFingerDragging && canAdvanceNow()) {
                                                bufferedSwipeUptimeMs = 0L
                                                handOffBeadAdvance(
                                                    handoffU = settleAnimU.value.coerceAtLeast(0f),
                                                    upwardVelocityPxPerSec = dragTravelPx * 3.4f,
                                                    flickSpeedFactor = flickSpeedFactor,
                                                    startNewGestureAnchor = true
                                                )
                                                break
                                            }
                                            delay(16L)
                                            waited += 16L
                                        }
                                    }
                                } else {
                                    // Incomplete drag: glide smoothly back to rest from exact currentU (zero jump!)
                                    onDragReleasedIncomplete()
                                    settleJob?.cancel()
                                    settleJob = scope.launch {
                                        settleAnimU.snapTo(currentU)
                                        settleAnimU.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 280f)
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                completedDuringCurrentGesture = false
                                val currentU = fingerCordU
                                isFingerDragging = false
                                onDragReleasedIncomplete()
                                settleJob?.cancel()
                                settleJob = scope.launch {
                                    settleAnimU.snapTo(currentU)
                                    settleAnimU.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 280f))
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

    val capWidth = radius * 0.54f
    val capHeight = radius * 0.16f
    val capAlpha = (alpha * alpha).coerceIn(0f, 1f)
    val capBrush = Brush.horizontalGradient(
        colors = listOf(
            capMetal.copy(alpha = 0.75f * capAlpha),
            Color(0xFFFFF0BE).copy(alpha = capAlpha),
            capMetal.copy(alpha = 0.85f * capAlpha)
        ),
        startX = cx - capWidth * 0.5f,
        endX = cx + capWidth * 0.5f
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(cx - capWidth * 0.5f, cy - radius - capHeight * 0.72f),
        size = Size(capWidth, capHeight),
        cornerRadius = CornerRadius(capHeight * 0.5f, capHeight * 0.5f)
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(cx - capWidth * 0.5f, cy + radius - capHeight * 0.28f),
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
