package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.BeadPosition
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.theme.DawnApricot
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmerald
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassStrong
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * GOTY Visual-First 3-Slide Onboarding:
 * - Zero long paragraphs: teaches purely with motion, interactive Canvas animation, and crisp 2–4 word badges!
 * - Slide 1: Our Pure Promise (Zero Ads, Zero Paywalls, Zero Tracking, Zero Music — 100% Free Forever + warm note about optional Settings support).
 * - Slide 2: Live Animated Visual Stage (shows animated finger flicking bead -> leaping runner hitting bursting circular golden medallion, plus live interactive bead!).
 * - Slide 3: Open-Vista Live 3D Wayfarer & Bead Studio (reveals the live 3D traveler walking in the courtyard above while customizing Male/Female, 4 Robes, 5 Beads & Hand side) + "Start Guided First Run"!
 */
@Composable
fun OnboardingOverlay(
    currentSettings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit,
    onStartGuidedFirstRun: () -> Unit,
    onExploreCourtyard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSteps = 3
    var step by remember { mutableIntStateOf(0) }
    var demoHits by remember { mutableIntStateOf(0) }

    // On Step 2 (index 2: Live 3D Studio), lift the top scrim so the live 3D Traveler shines clearly in the upper viewport!
    val backdropAlpha by animateFloatAsState(
        targetValue = if (step == 2) 0.18f else 0.68f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "onboardingScrim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Consume background taps so touches outside the onboarding glass card never trigger underlying Home cards!
                detectTapGestures { }
            }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF060A18).copy(alpha = backdropAlpha * 0.65f),
                        0.40f to Color(0xFF060A18).copy(alpha = if (step == 2) 0.12f else backdropAlpha),
                        1.0f to Color(0xFF060A18).copy(alpha = 0.90f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Live 3D Vista callout pill floating at top when customizing in Step 3!
        if (step == 2) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xB30D152B),
                border = BorderStroke(0.8.dp, FajrGoldBorder),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = FajrGoldBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Live 3D Preview · Your Wayfarer",
                        color = FajrGoldBright,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = TwilightGlassStrong,
            border = BorderStroke(1.1.dp, FajrGoldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .align(if (step == 2) Alignment.BottomCenter else Alignment.Center)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Sleek top progress pills + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(totalSteps) { idx ->
                            val active = idx == step
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (active) 26.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> FajrGoldBright
                                            idx < step -> FajrGold.copy(alpha = 0.75f)
                                            else -> TravertineSubtle.copy(alpha = 0.28f)
                                        }
                                    )
                            )
                        }
                    }
                    TextButton(
                        onClick = onExploreCourtyard,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Skip", color = TravertineSubtle, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220)))
                            .togetherWith(slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160)))
                    },
                    label = "visualOnboardingStep",
                    modifier = Modifier.fillMaxWidth()
                ) { currentStep ->
                    when (currentStep) {
                        0 -> PurePromiseVisualStep()
                        1 -> AnimatedGameplayShowDontTellStep(
                            beadMaterial = currentSettings.beadMaterial,
                            demoHits = demoHits,
                            onInteractiveFlick = {
                                demoHits += 1
                                onPreviewBeadMaterial(currentSettings.beadMaterial)
                            }
                        )
                        else -> Live3DWayfarerStudioStep(
                            settings = currentSettings,
                            onLiveUpdateSettings = onLiveUpdateSettings,
                            onPreviewBeadMaterial = onPreviewBeadMaterial
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TwilightIndigoElevated,
                            border = BorderStroke(0.8.dp, FajrGoldBorder.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { step -= 1 }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, null, tint = FajrGoldBright, modifier = Modifier.size(18.dp))
                                Text("Back", color = TravertineIvory, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (step < totalSteps - 1) {
                                step += 1
                            } else {
                                onStartGuidedFirstRun()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FajrGold,
                            contentColor = TwilightIndigoDeep
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (step == totalSteps - 1) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Guided First Run", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        } else {
                            Text("Continue", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (step == totalSteps - 1) {
                    TextButton(
                        onClick = onExploreCourtyard,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "Or explore Courtyard menu first",
                            color = TravertineSubtle,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurePromiseVisualStep() {
    val infinite = rememberInfiniteTransition(label = "promiseHalo")
    val haloPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloPulse"
    )
    val starRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "starRot"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Animated Islamic Crescent & Rotating 8-Point Golden Filigree Emblem
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(FajrGoldBright.copy(alpha = 0.34f * haloPulse), Color.Transparent)
                    ),
                    radius = r * 1.25f * haloPulse,
                    center = Offset(cx, cy)
                )
                val starPath = Path()
                val pts = 8
                for (i in 0 until pts) {
                    val a1 = ((i * 45f + starRot) * PI / 180.0)
                    val a2 = (((i * 45f + 22.5f) + starRot) * PI / 180.0)
                    val x1 = (cx + cos(a1) * r).toFloat()
                    val y1 = (cy + sin(a1) * r).toFloat()
                    val x2 = (cx + cos(a2) * (r * 0.72f)).toFloat()
                    val y2 = (cy + sin(a2) * (r * 0.72f)).toFloat()
                    if (i == 0) starPath.moveTo(x1, y1) else starPath.lineTo(x1, y1)
                    starPath.lineTo(x2, y2)
                }
                starPath.close()
                drawPath(starPath, color = FajrGold.copy(alpha = 0.72f), style = Stroke(1.4.dp.toPx()))
            }
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = FajrGoldBright,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "ASSALAMU ALAIKUM",
            color = FajrGold,
            fontSize = 10.5.sp,
            letterSpacing = 2.2.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Tasbih Run",
            style = MaterialTheme.typography.headlineMedium,
            color = TravertineIvory,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "A peaceful 3D dhikr journey from twilight to dawn",
            style = MaterialTheme.typography.bodyMedium,
            color = TravertineSubtle,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2x2 Visual Promise Grid (Staggered entrance, crisp 2-word badges, ZERO long text!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VisualPromiseBadge(
                icon = Icons.Rounded.Block,
                title = "Zero Ads",
                caption = "No popups or banners",
                accent = FajrGoldBright,
                delayMs = 0,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.Rounded.LockOpen,
                title = "100% Free",
                caption = "Nothing locked ever",
                accent = OasisEmeraldLight,
                delayMs = 70,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VisualPromiseBadge(
                icon = Icons.Rounded.Shield,
                title = "Zero Tracking",
                caption = "100% offline & private",
                accent = FajrGoldBright,
                delayMs = 140,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.Rounded.VolumeOff,
                title = "Zero Music",
                caption = "Pure halal stone & water",
                accent = DawnApricot,
                delayMs = 210,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Classy, warm, non-intrusive 1-line note about optional donation in Settings
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x66172342),
            border = BorderStroke(0.7.dp, FajrGoldBorder.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = FajrGoldBright,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Enjoy completely free · Optional tip jar lives quietly in Settings",
                    color = TravertineIvory.copy(alpha = 0.90f),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun VisualPromiseBadge(
    icon: ImageVector,
    title: String,
    caption: String,
    accent: Color,
    delayMs: Int,
    modifier: Modifier = Modifier
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        reveal.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x99111A34),
        border = BorderStroke(0.85.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
            .alpha(reveal.value)
            .graphicsLayer {
                val s = 0.90f + 0.10f * reveal.value
                scaleX = s
                scaleY = s
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = TravertineIvory,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
            Text(
                text = caption,
                color = TravertineSubtle,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Slide 2: "Show, Don't Tell" — Live Animated Visual Gameplay Theater + Interactive Bead!
 * Visually animates the finger flicking the bead -> golden traveler leaping in an arc ->
 * hitting the circular golden medallion -> bursting into an Islamic starburst shockwave!
 */
@Composable
private fun AnimatedGameplayShowDontTellStep(
    beadMaterial: BeadMaterial,
    demoHits: Int,
    onInteractiveFlick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val userBeadAnim = remember { Animatable(0f) }
    val userLeapBurst = remember { Animatable(0f) }

    // Continuous auto-demonstration loop when user hasn't touched yet (pauses into user-driven mode on touch!)
    val infinite = rememberInfiniteTransition(label = "showDontTellLoop")
    val autoCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "autoCycle"
    )

    fun triggerInteractiveDemo() {
        onInteractiveFlick()
        scope.launch {
            userBeadAnim.snapTo(0f)
            userBeadAnim.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            userBeadAnim.snapTo(0f)
        }
        scope.launch {
            userLeapBurst.snapTo(0.01f)
            userLeapBurst.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
            userLeapBurst.snapTo(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (demoHits == 0) "WATCH OR TRY IT" else "MASHAALLAH · ${demoHits}× HIT!",
            color = if (demoHits > 0) OasisEmeraldLight else FajrGold,
            fontSize = 10.5.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Flick Bead · Leap Through Light",
            style = MaterialTheme.typography.headlineSmall,
            color = TravertineIvory,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Animated Visual Theater + Live Interactive Bead Side-by-Side!
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xD90A1124),
            border = BorderStroke(
                1.dp,
                if (demoHits > 0) OasisEmeraldLight.copy(alpha = 0.72f) else FajrGoldBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT 72%: Live Animated Visual Scene (Runner + Circular Medallion + Starburst Hit!)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF141E3E), Color(0xFF23294E), Color(0xFF161D34))
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val activeT = if (userLeapBurst.value > 0f) userLeapBurst.value else autoCycle

                        // Perspective golden marble lane lines converging toward dawn horizon
                        val horizonY = h * 0.34f
                        val vanishX = w * 0.48f
                        for (lane in -2..2) {
                            drawLine(
                                color = FajrGold.copy(alpha = 0.18f),
                                start = Offset(vanishX + lane * 8.dp.toPx(), horizonY),
                                end = Offset(vanishX + lane * 44.dp.toPx(), h),
                                strokeWidth = 1.1.dp.toPx()
                            )
                        }

                        // Crescent moon in mini twilight sky
                        drawCircle(
                            color = FajrGoldBright.copy(alpha = 0.80f),
                            radius = 9.dp.toPx(),
                            center = Offset(w * 0.82f, h * 0.20f)
                        )
                        drawCircle(
                            color = Color(0xFF162040),
                            radius = 8.dp.toPx(),
                            center = Offset(w * 0.82f + 4.dp.toPx(), h * 0.20f - 2.dp.toPx())
                        )

                        // Leap phase: 0.18..0.82 leaps runner in a smooth arc through the circular medallion at (w*0.50, h*0.42)!
                        val leapPhase = ((activeT - 0.16f) / 0.62f).coerceIn(0f, 1f)
                        val isAirborne = activeT in 0.16f..0.78f
                        val hitBurstT = ((activeT - 0.44f) / 0.44f).coerceIn(0f, 1f)

                        val medX = w * 0.52f
                        val medY = h * 0.40f
                        val medR = 20.dp.toPx()

                        // Circular Golden Medallion (shrinks/dissolves on hit, then reforms cleanly!)
                        val coinAlpha = when {
                            activeT < 0.44f -> 1f
                            activeT < 0.82f -> (1f - hitBurstT * 1.4f).coerceIn(0f, 1f)
                            else -> ((activeT - 0.82f) / 0.18f).coerceIn(0f, 1f)
                        }
                        if (coinAlpha > 0.02f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(FajrGoldBright.copy(alpha = 0.45f * coinAlpha), Color.Transparent),
                                    center = Offset(medX, medY),
                                    radius = medR * 1.85f
                                ),
                                radius = medR * 1.85f,
                                center = Offset(medX, medY)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFFFFF5C8), FajrGold, Color(0xFF8A5410)),
                                    center = Offset(medX - 4f, medY - 4f),
                                    radius = medR * 1.2f
                                ),
                                radius = medR * (0.9f + 0.1f * coinAlpha),
                                center = Offset(medX, medY),
                                alpha = coinAlpha
                            )
                            drawCircle(
                                color = Color(0xFFFFF4CC).copy(alpha = coinAlpha),
                                radius = medR * 0.72f,
                                center = Offset(medX, medY),
                                style = Stroke(1.6.dp.toPx())
                            )
                        }

                        // Satisfying Expanding 12-Ray Circular Starburst Shockwave Ring on Hit!
                        if (hitBurstT in 0.01f..0.99f) {
                            val ease = 1f - (1f - hitBurstT) * (1f - hitBurstT)
                            val fade = (1f - hitBurstT)
                            val ringR = medR * (0.9f + ease * 1.95f)
                            drawCircle(
                                color = FajrGoldBright.copy(alpha = 0.85f * fade),
                                radius = ringR,
                                center = Offset(medX, medY),
                                style = Stroke(width = (3.2f * fade).dp.toPx())
                            )
                            for (k in 0 until 12) {
                                val ang = (k / 12f) * 2f * PI.toFloat() + ease * 0.6f
                                val sx = medX + cos(ang) * (ringR * 1.08f)
                                val sy = medY + sin(ang) * (ringR * 1.08f)
                                drawCircle(
                                    color = Color(0xFFFFF7D6).copy(alpha = fade),
                                    radius = (3.2f * fade).dp.toPx(),
                                    center = Offset(sx, sy)
                                )
                            }
                        }

                        // Animated Cloaked Wayfarer leaping in a graceful golden arc!
                        val groundY = h * 0.78f
                        val arcLift = if (isAirborne) sin(leapPhase * PI.toFloat()) * (h * 0.34f) else 0f
                        val runnerX = w * 0.28f + (if (isAirborne) leapPhase * (w * 0.36f) else 0f)
                        val runnerY = groundY - arcLift

                        // Soft contact shadow on marble floor
                        drawOval(
                            color = Color(0x66040711),
                            topLeft = Offset(runnerX - 14.dp.toPx(), groundY + 10.dp.toPx()),
                            size = Size(28.dp.toPx(), 7.dp.toPx())
                        )

                        // Flowing golden-indigo cape & hood silhouette
                        val capePath = Path().apply {
                            moveTo(runnerX, runnerY - 12.dp.toPx())
                            lineTo(runnerX - 18.dp.toPx(), runnerY + 11.dp.toPx())
                            lineTo(runnerX + 8.dp.toPx(), runnerY + 13.dp.toPx())
                            close()
                        }
                        drawPath(capePath, color = Color(0xFF314D8C))
                        drawPath(capePath, color = FajrGoldBright, style = Stroke(1.3.dp.toPx()))
                        drawCircle(
                            color = TravertineIvory,
                            radius = 6.5.dp.toPx(),
                            center = Offset(runnerX + 1.dp.toPx(), runnerY - 15.dp.toPx())
                        )
                    }

                    // Minimal floating Arabic + transliteration caption in corner of stage
                    Text(
                        text = "سُبْحَانَ اللَّهِ",
                        color = FajrGoldBright,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // RIGHT 28%: Interactive Bead Cord with Animated Ghost-Thumb Guide!
                Box(
                    modifier = Modifier
                        .width(82.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x80172344))
                        .border(0.8.dp, FajrGoldBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { triggerInteractiveDemo() }
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (userBeadAnim.value - dragAmount / 110f).coerceIn(0f, 1f)
                                    scope.launch { userBeadAnim.snapTo(next) }
                                },
                                onDragEnd = {
                                    if (userBeadAnim.value > 0.22f) {
                                        triggerInteractiveDemo()
                                    } else {
                                        scope.launch { userBeadAnim.animateTo(0f, spring(dampingRatio = 0.7f)) }
                                    }
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val topY = 20.dp.toPx()
                        val botY = size.height - 26.dp.toPx()

                        // Golden silk cord
                        drawRoundRect(
                            color = FajrGold,
                            topLeft = Offset(cx - 1.8.dp.toPx(), topY),
                            size = Size(3.6.dp.toPx(), botY - topY + 18.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )

                        // Top chevron
                        val chev = Path().apply {
                            moveTo(cx - 8.dp.toPx(), topY + 8.dp.toPx())
                            lineTo(cx, topY)
                            lineTo(cx + 8.dp.toPx(), topY + 8.dp.toPx())
                        }
                        drawPath(
                            chev,
                            color = FajrGoldBright,
                            style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Bead moves either with user's live finger OR with the gentle auto-demo flick!
                        val autoFlick = if (demoHits == 0 && autoCycle < 0.34f) {
                            sin((autoCycle / 0.34f) * PI.toFloat()) * 0.72f
                        } else {
                            0f
                        }
                        val slide = maxOf(userBeadAnim.value, autoFlick)
                        val by = botY - slide * (botY - topY - 12.dp.toPx())
                        val r = 19.dp.toPx()

                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    Color(beadMaterial.highlightColorHex),
                                    Color(beadMaterial.primaryColorHex),
                                    Color(beadMaterial.secondaryColorHex)
                                ),
                                center = Offset(cx - r * 0.3f, by - r * 0.3f),
                                radius = r * 1.4f
                            ),
                            radius = r,
                            center = Offset(cx, by)
                        )
                        drawCircle(
                            color = Color(beadMaterial.capMetalHex),
                            radius = r,
                            center = Offset(cx, by),
                            style = Stroke(1.2.dp.toPx())
                        )

                        // Animated Ghost-Thumb ring gliding upward until user tries it!
                        if (demoHits == 0 && autoCycle < 0.42f) {
                            val gt = (autoCycle / 0.42f).coerceIn(0f, 1f)
                            val gy = botY + 6.dp.toPx() - gt * (botY - topY)
                            val ga = sin(gt * PI.toFloat()) * 0.85f
                            drawCircle(
                                color = Color.White.copy(alpha = ga),
                                radius = 12.dp.toPx(),
                                center = Offset(cx + 8.dp.toPx(), gy),
                                style = Stroke(2.dp.toPx())
                            )
                            drawCircle(
                                color = FajrGoldBright.copy(alpha = ga * 0.45f),
                                radius = 8.dp.toPx(),
                                center = Offset(cx + 8.dp.toPx(), gy)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3 Ultra-Crisp Visual Micro-Pills (3 words max each — zero paragraphs!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualCueMicroPill(
                icon = Icons.Rounded.TouchApp,
                label = "Flick or tap ↑",
                modifier = Modifier.weight(1f)
            )
            VisualCueMicroPill(
                icon = Icons.Rounded.Swipe,
                label = "Swipe lanes ↔",
                modifier = Modifier.weight(1f)
            )
            VisualCueMicroPill(
                icon = Icons.Rounded.AllInclusive,
                label = "Zero-fail flow",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VisualCueMicroPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x88131D3A),
        border = BorderStroke(0.7.dp, FajrGoldBorder.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = TravertineIvory,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Slide 3: Live 3D Wayfarer & Bead Studio!
 * Updates UserSettings live so the 3D Traveler walking in the upper courtyard viewport changes immediately!
 */
@Composable
private fun Live3DWayfarerStudioStep(
    settings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "CUSTOMIZE LIVE",
            color = FajrGold,
            fontSize = 10.5.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Your Wayfarer & Tasbih",
            style = MaterialTheme.typography.titleLarge,
            color = TravertineIvory
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Male / Female Silhouette Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                TravelerSilhouette.MALE_CLOAKED to "Male Wayfarer",
                TravelerSilhouette.FEMALE_MODEST_ABAYA to "Female Wayfarer"
            ).forEach { (sil, title) ->
                val selected = settings.travelerSilhouette == sil
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (selected) FajrGold else Color(0x99121B36),
                    border = BorderStroke(1.dp, if (selected) FajrGoldBright else FajrGoldBorder.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLiveUpdateSettings { it.copy(travelerSilhouette = sil) } }
                ) {
                    Text(
                        text = title,
                        color = if (selected) TwilightIndigoDeep else TravertineIvory,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. 4 Robe Color Swatches + 5 Tactile Bead Materials in clean visual rows
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Robe", color = TravertineSubtle, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RobePalette.entries.forEach { pal ->
                    val selected = settings.robePalette == pal
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 26.dp)
                            .clip(CircleShape)
                            .background(Color(pal.previewColorHex))
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) FajrGoldBright else FajrGold.copy(alpha = 0.55f),
                                shape = CircleShape
                            )
                            .clickable { onLiveUpdateSettings { it.copy(robePalette = pal) } }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bead", color = TravertineSubtle, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BeadMaterial.entries.forEach { mat ->
                    val selected = settings.beadMaterial == mat
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 26.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        Color(mat.highlightColorHex),
                                        Color(mat.primaryColorHex),
                                        Color(mat.secondaryColorHex)
                                    )
                                )
                            )
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) FajrGoldBright else Color(mat.capMetalHex),
                                shape = CircleShape
                            )
                            .clickable {
                                onLiveUpdateSettings { it.copy(beadMaterial = mat) }
                                onPreviewBeadMaterial(mat)
                            }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Thumb Cord Position (Left / Center / Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Thumb",
                color = TravertineSubtle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 6.dp)
            )
            BeadPosition.entries.forEach { pos ->
                FilterChip(
                    selected = settings.beadPosition == pos,
                    onClick = { onLiveUpdateSettings { it.copy(beadPosition = pos) } },
                    label = {
                        Text(
                            text = pos.label.removePrefix("Bottom-"),
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FajrGold,
                        selectedLabelColor = TwilightIndigoDeep,
                        containerColor = Color(0x66121B36),
                        labelColor = TravertineIvory
                    )
                )
            }
        }
    }
}
