package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Check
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
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Clean, High-Contrast Solid Visual Guided First Run Coach:
 * - Zero muddy transparency; crisp solid warm-white chips + animated gesture guide!
 * - Teaches that sliding the bead faster makes the runner sprint faster toward the next golden globe!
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
            delay(3200L)
            onTourComplete()
        }
    }

    val infinite = rememberInfiniteTransition(label = "guidedTourAnim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1450, easing = LinearEasing), RepeatMode.Restart),
        label = "tourPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // BEAT 1: Solid crisp callout + animated upward thumb trail on the bead cord
        AnimatedVisibility(
            visible = beat == 1,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(
                    when (beadPosition) {
                        BeadPosition.BOTTOM_LEFT -> Alignment.BottomStart
                        BeadPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                        BeadPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    }
                )
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureCardWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.2.dp, AmberGold)
                ) {
                    Text(
                        text = "Slide bead up ↑ (fast = sprint)",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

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

                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                FajrGoldBright.copy(alpha = 0.85f * alpha),
                                Color.Transparent
                            ),
                            startY = curY,
                            endY = (curY + 52.dp.toPx()).coerceAtMost(size.height)
                        ),
                        start = Offset(cx, curY),
                        end = Offset(cx, (curY + 52.dp.toPx()).coerceAtMost(size.height)),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f * alpha),
                        radius = 13.dp.toPx(),
                        center = Offset(cx, curY),
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                }
            }
        }

        // BEAT 2: Horizontal lane-weave cue placed cleanly on lower walkway
        AnimatedVisibility(
            visible = beat == 2,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.96f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 48.dp,
                    start = if (beadPosition == BeadPosition.BOTTOM_LEFT) 88.dp else 12.dp,
                    end = if (beadPosition == BeadPosition.BOTTOM_RIGHT) 88.dp else 12.dp
                )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(
                    modifier = Modifier
                        .width(160.dp)
                        .height(44.dp)
                ) {
                    val cy = size.height * 0.58f
                    val leftX = 20.dp.toPx()
                    val rightX = size.width - 20.dp.toPx()
                    val arcPath = Path().apply {
                        moveTo(leftX, cy)
                        quadraticTo(size.width * 0.5f, cy - 14.dp.toPx(), rightX, cy)
                    }
                    drawPath(
                        path = arcPath,
                        color = Color.White.copy(alpha = 0.55f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    val u = (sin(animPhase * 2f * PI.toFloat()) * 0.5f + 0.5f)
                    val om = 1f - u
                    val px = om * om * leftX + 2f * om * u * (size.width * 0.5f) + u * u * rightX
                    val py = om * om * cy + 2f * om * u * (cy - 14.dp.toPx()) + u * u * cy

                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = Offset(px, py),
                        style = Stroke(2.2.dp.toPx())
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureCardWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, StoneBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Rounded.Swipe, null, tint = EmeraldBrand, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Swipe left or right to switch lanes",
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // BEAT 3: Brief solid confirmation pill
        AnimatedVisibility(
            visible = beat == 3,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureCardWhite,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, EmeraldBrand),
                modifier = Modifier.clickable { onTourComplete() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Great! Move at your own pace — you can never lose",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSoft
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Done",
                            tint = EmeraldBrand,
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
