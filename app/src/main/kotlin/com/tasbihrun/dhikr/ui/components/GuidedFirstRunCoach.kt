package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.BeadPosition
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmerald
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Interactive 3-Beat Visual Guided First Run Coach floating non-intrusively over live gameplay.
 * Teaches purely through animated luminous gesture cues (zero text overload, zero blocking modals!):
 * - Beat 1 (beadCount == 0): Animated luminous ghost-thumb gliding UP the actual tasbih bead cord.
 * - Beat 2 (beadCount in 1..2 & !hasSwipedLane): Animated horizontal glowing wave teaching 3-lane weaving.
 * - Beat 3 (after lane swipe or beadCount == 3): Brief 3.4s serene highlight of Hadith & zero-fail pace, then completes!
 */
@Composable
fun GuidedFirstRunCoach(
    active: Boolean,
    beadCount: Int,
    hasSwipedLane: Boolean,
    beadPosition: BeadPosition,
    onTourComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!active) return

    val beat = when {
        beadCount == 0 -> 1
        !hasSwipedLane && beadCount < 3 -> 2
        else -> 3
    }

    LaunchedEffect(beat) {
        if (beat == 3) {
            delay(3600L)
            onTourComplete()
        }
    }

    val infinite = rememberInfiniteTransition(label = "guidedTourAnim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "tourPhase"
    )
    val softPulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tourPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // BEAT 1: Animated Ghost-Thumb Gliding Upward right beside the actual Tasbih Bead Cord!
        AnimatedVisibility(
            visible = beat == 1,
            enter = fadeIn(tween(280)),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(
                    when (beadPosition) {
                        BeadPosition.BOTTOM_LEFT -> Alignment.BottomStart
                        BeadPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                        BeadPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    }
                )
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xD9101935),
                    border = BorderStroke(1.dp, FajrGoldBright.copy(alpha = softPulse))
                ) {
                    Text(
                        text = "Slide or tap bead ↑",
                        color = FajrGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Non-touch-intercepting animated luminous thumb trail right over the cord!
                Canvas(
                    modifier = Modifier
                        .width(96.dp)
                        .height(210.dp)
                ) {
                    val cx = size.width * 0.5f + 16.dp.toPx()
                    val startY = size.height - 34.dp.toPx()
                    val endY = 26.dp.toPx()
                    val t = animPhase
                    val curY = startY + (endY - startY) * t
                    val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f)

                    // Luminous trailing comet line
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                FajrGoldBright.copy(alpha = 0.85f * alpha),
                                Color.Transparent
                            ),
                            startY = curY,
                            endY = (curY + 56.dp.toPx()).coerceAtMost(size.height)
                        ),
                        start = Offset(cx, curY),
                        end = Offset(cx, (curY + 56.dp.toPx()).coerceAtMost(size.height)),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Glowing ghost-thumb ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.90f * alpha),
                        radius = 14.dp.toPx(),
                        center = Offset(cx, curY),
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                    drawCircle(
                        color = FajrGoldBright.copy(alpha = 0.45f * alpha),
                        radius = 9.dp.toPx(),
                        center = Offset(cx, curY)
                    )
                }
            }
        }

        // BEAT 2: Animated Horizontal Glowing Arc on the foreground marble lanes (never overlapping the runner or medallion!)
        AnimatedVisibility(
            visible = beat == 2,
            enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 52.dp,
                    start = if (beadPosition == BeadPosition.BOTTOM_LEFT) 88.dp else 12.dp,
                    end = if (beadPosition == BeadPosition.BOTTOM_RIGHT) 88.dp else 12.dp
                )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(
                    modifier = Modifier
                        .width(180.dp)
                        .height(54.dp)
                ) {
                    val cy = size.height * 0.55f
                    val leftX = 24.dp.toPx()
                    val rightX = size.width - 24.dp.toPx()
                    val arcPath = Path().apply {
                        moveTo(leftX, cy)
                        quadraticTo(size.width * 0.5f, cy - 18.dp.toPx(), rightX, cy)
                    }
                    drawPath(
                        path = arcPath,
                        color = FajrGold.copy(alpha = 0.40f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Sweeping luminous finger orb gliding smoothly left <-> right along the arc
                    val wave = (sin(animPhase * 2f * PI.toFloat()) * 0.5f + 0.5f)
                    val u = wave
                    val oneMinus = 1f - u
                    val px = oneMinus * oneMinus * leftX + 2f * oneMinus * u * (size.width * 0.5f) + u * u * rightX
                    val py = oneMinus * oneMinus * cy + 2f * oneMinus * u * (cy - 18.dp.toPx()) + u * u * cy

                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(FajrGoldBright, Color.Transparent),
                            center = Offset(px, py),
                            radius = 20.dp.toPx()
                        ),
                        radius = 20.dp.toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(px, py),
                        style = Stroke(2.2.dp.toPx())
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xD9101935),
                    border = BorderStroke(1.dp, OasisEmeraldLight.copy(alpha = 0.78f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Rounded.Swipe, null, tint = OasisEmeraldLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Swipe ↔ to weave lanes",
                            color = TravertineIvory,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // BEAT 3: Brief Celebratory Completion Pill ("Zero fail · Tap Hadith anytime")
        AnimatedVisibility(
            visible = beat == 3,
            enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(360)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 126.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xE6132040),
                border = BorderStroke(1.dp, FajrGoldBright.copy(alpha = 0.85f)),
                modifier = Modifier.clickable { onTourComplete() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = FajrGoldBright, modifier = Modifier.size(15.dp))
                    Text(
                        text = "You’re in flow · Tap Hadith anytime",
                        color = TravertineIvory,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OasisEmerald.copy(alpha = 0.55f)
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Dismiss Tour",
                            tint = OasisEmeraldLight,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
