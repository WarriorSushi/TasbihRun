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
import androidx.compose.ui.BiasAlignment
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
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun GuidedFirstRunCoach(
    active: Boolean,
    beadCount: Int,
    hasSwipedLane: Boolean,
    beadPosition: BeadPosition,
    beadHorizontalBias: Float = beadPosition.defaultHorizontalBias,
    beadVerticalOffset: Float = 0.38f,
    onTourComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!active) return
    val c = TasbihTheme.colors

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

    val extraLiftDp = (48f + beadVerticalOffset.coerceIn(0f, 1f) * 180f).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedVisibility(
            visible = beat == 1,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(BiasAlignment(beadHorizontalBias.coerceIn(0.08f, 0.92f) * 2f - 1f, 1f))
                .padding(horizontal = 14.dp)
                .padding(bottom = extraLiftDp + 22.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.card,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.2.dp, c.amberGold)
                ) {
                    Text(
                        text = "Slide bead up to move toward globe",
                        color = c.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .width(96.dp)
                        .height(190.dp)
                ) {
                    val cx = size.width * 0.5f + 16.dp.toPx()
                    val startY = size.height - 24.dp.toPx()
                    val endY = 22.dp.toPx()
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

        AnimatedVisibility(
            visible = beat == 2,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.96f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.card,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, c.border)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Swipe, null, tint = c.emeraldBrand, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Swipe left or right to switch lanes",
                            color = c.inkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = beat == 3,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 112.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.card,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, c.emeraldBrand),
                modifier = Modifier.clickable { onTourComplete() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Great! Move at your own pace, you can never lose",
                        color = c.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.emeraldSoft
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Done",
                            tint = c.emeraldBrand,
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
