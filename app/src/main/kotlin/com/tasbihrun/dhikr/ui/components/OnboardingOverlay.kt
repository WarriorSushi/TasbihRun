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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.tasbihrun.dhikr.ui.theme.AlabasterBg
import com.tasbihrun.dhikr.ui.theme.AmberBorder
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.AmberSoft
import com.tasbihrun.dhikr.ui.theme.EmeraldBorder
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean, Solid, Minimal 3-Slide Visual Onboarding:
 * - 100% Solid PureCardWhite surface (zero muddy transparency, effortless for anyone to read).
 * - Slide 1: Our Promise (No Ads, 100% Free, Offline & Private, No Music + quiet note about optional Settings tip jar).
 * - Slide 2: Interactive Visual Stage illustrating bead flick -> runner physically sprinting toward the
 *   3D Golden Globe with its connected hovering Arabic/English word card!
 * - Slide 3: Open-Window Live 3D Traveler & Bead Picker + "Start Guided First Run".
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

    val backdropAlpha by animateFloatAsState(
        targetValue = if (step == 2) 0.14f else 0.62f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "onboardingScrim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF070C18).copy(alpha = backdropAlpha * 0.55f),
                        0.38f to Color(0xFF070C18).copy(alpha = if (step == 2) 0.08f else backdropAlpha),
                        1.0f to Color(0xFF070C18).copy(alpha = 0.78f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (step == 2) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureCardWhite,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, StoneBorder),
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
                        tint = EmeraldBrand,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Live 3D Preview · Your Traveler",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = PureCardWhite,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, StoneBorder),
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
                // Progress pills + Skip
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
                                    .height(6.dp)
                                    .width(if (active) 26.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> EmeraldBrand
                                            idx < step -> EmeraldBrand.copy(alpha = 0.45f)
                                            else -> StoneBorder
                                        }
                                    )
                            )
                        }
                    }
                    TextButton(
                        onClick = onExploreCourtyard,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Skip", color = InkSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140)))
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            border = BorderStroke(1.dp, StoneBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                            Text("Back", color = InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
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
                            containerColor = EmeraldBrand,
                            contentColor = Color.White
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
                            text = "Or go to Home menu first",
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurePromiseVisualStep() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(EmeraldSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = EmeraldBrand,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "ASSALAMU ALAIKUM",
            color = EmeraldBrand,
            fontSize = 10.5.sp,
            letterSpacing = 1.8.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Welcome to Tasbih Run",
            style = MaterialTheme.typography.headlineSmall,
            color = InkPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "A calm 3D dhikr companion — simple, private, and free.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VisualPromiseBadge(
                icon = Icons.Rounded.Block,
                title = "No Ads",
                caption = "Zero popups or banners",
                bg = EmeraldSoft,
                border = EmeraldBorder,
                accent = EmeraldBrand,
                delayMs = 0,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.Rounded.LockOpen,
                title = "100% Free",
                caption = "Nothing locked ever",
                bg = AmberSoft,
                border = AmberBorder,
                accent = AmberGold,
                delayMs = 60,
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
                title = "100% Private",
                caption = "Offline · Zero tracking",
                bg = AlabasterBg,
                border = StoneBorder,
                accent = EmeraldBrand,
                delayMs = 120,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.Rounded.VolumeOff,
                title = "No Music",
                caption = "Natural water & bead click",
                bg = AlabasterBg,
                border = StoneBorder,
                accent = AmberGold,
                delayMs = 180,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AmberSoft,
            border = BorderStroke(1.dp, AmberBorder),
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
                    tint = AmberGold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Completely free · Optional tip jar lives quietly in Settings",
                    color = InkPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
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
    bg: Color,
    border: Color,
    accent: Color,
    delayMs: Int,
    modifier: Modifier = Modifier
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        reveal.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .alpha(reveal.value)
            .graphicsLayer {
                val s = 0.92f + 0.08f * reveal.value
                scaleX = s
                scaleY = s
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(PureCardWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
            Text(
                text = caption,
                color = InkSecondary,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Slide 2: Interactive Animated Visual Theater + Live Bead!
 * Visually shows your runner sprinting toward the 3D Golden Globe with its thin stem
 * and clean white hovering Arabic/English word card above it!
 */
@Composable
private fun AnimatedGameplayShowDontTellStep(
    beadMaterial: BeadMaterial,
    demoHits: Int,
    onInteractiveFlick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val userBeadAnim = remember { Animatable(0f) }
    val userRunBurst = remember { Animatable(0f) }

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
            userBeadAnim.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            userBeadAnim.snapTo(0f)
        }
        scope.launch {
            userRunBurst.snapTo(0.01f)
            userRunBurst.animateTo(1f, tween(740, easing = FastOutSlowInEasing))
            userRunBurst.snapTo(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (demoHits == 0) "HOW IT WORKS · TRY THE BEAD" else "GREAT! · ${demoHits}× COLLECTED",
            color = if (demoHits > 0) EmeraldBrand else AmberGold,
            fontSize = 10.5.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Slide Bead · Run to the Golden Globe",
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AlabasterBg,
            border = BorderStroke(
                1.dp,
                if (demoHits > 0) EmeraldBrand else StoneBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: Animated Visual Stage (Runner sprinting toward Golden Globe + Stem + Hovering Word Card!)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A2849), Color(0xFF23385D), Color(0xFF2A3B4C))
                            )
                        )
                ) {
                    val activeT = if (userRunBurst.value > 0f) userRunBurst.value else autoCycle
                    val hitBurstT = ((activeT - 0.56f) / 0.36f).coerceIn(0f, 1f)
                    val cardAlpha = when {
                        activeT < 0.56f -> 1f
                        activeT < 0.84f -> (1f - hitBurstT * 1.4f).coerceIn(0f, 1f)
                        else -> ((activeT - 0.84f) / 0.16f).coerceIn(0f, 1f)
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Flanking rippling water strips on left & right of marble walkway
                        drawRect(
                            color = Color(0xFF1D6B78),
                            topLeft = Offset(0f, h * 0.42f),
                            size = Size(w * 0.16f, h * 0.58f)
                        )
                        drawRect(
                            color = Color(0xFF1D6B78),
                            topLeft = Offset(w * 0.84f, h * 0.42f),
                            size = Size(w * 0.16f, h * 0.58f)
                        )

                        // Perspective walkway lines
                        for (lane in -1..1) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.18f),
                                start = Offset(w * 0.5f + lane * 10.dp.toPx(), h * 0.40f),
                                end = Offset(w * 0.5f + lane * 42.dp.toPx(), h),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Golden Globe + Thin Vertical Stem connecting up to the Hovering Card!
                        val globeX = w * 0.62f
                        val globeY = h * 0.56f
                        val globeR = 9.5.dp.toPx()

                        if (cardAlpha > 0.03f) {
                            // Thin golden line connecting card to globe
                            drawLine(
                                color = FajrGoldBright.copy(alpha = cardAlpha),
                                start = Offset(globeX, h * 0.34f),
                                end = Offset(globeX, globeY - globeR),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            // Tiny 3D Golden Globe
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFFFFF4C2), FajrGold, Color(0xFF8C5610)),
                                    center = Offset(globeX - 3f, globeY - 3f),
                                    radius = globeR * 1.3f
                                ),
                                radius = globeR,
                                center = Offset(globeX, globeY),
                                alpha = cardAlpha
                            )
                        }

                        // Clean Golden Ring & 8 Sparks when Globe is hit!
                        if (hitBurstT in 0.01f..0.99f) {
                            val fade = 1f - hitBurstT
                            val ringR = globeR * (1f + hitBurstT * 2.4f)
                            drawCircle(
                                color = FajrGoldBright.copy(alpha = 0.85f * fade),
                                radius = ringR,
                                center = Offset(globeX, globeY),
                                style = Stroke(width = (2.4f * fade).dp.toPx())
                            )
                            for (k in 0 until 8) {
                                val ang = (k / 8f) * 2f * PI.toFloat()
                                drawCircle(
                                    color = Color(0xFFFFF4CC).copy(alpha = fade),
                                    radius = (2.4f * fade).dp.toPx(),
                                    center = Offset(globeX + cos(ang) * ringR * 1.15f, globeY + sin(ang) * ringR * 1.15f)
                                )
                            }
                        }

                        // Runner physically running forward along the walkway toward the Golden Globe!
                        val runPhase = ((activeT - 0.10f) / 0.52f).coerceIn(0f, 1f)
                        val runnerX = w * 0.22f + runPhase * (globeX - w * 0.22f)
                        val leapLift = if (runPhase > 0.62f) sin(((runPhase - 0.62f) / 0.38f) * PI.toFloat()) * 16.dp.toPx() else 0f
                        val groundY = h * 0.77f
                        val runnerY = groundY - leapLift

                        drawOval(
                            color = Color(0x55040812),
                            topLeft = Offset(runnerX - 11.dp.toPx(), groundY + 9.dp.toPx()),
                            size = Size(22.dp.toPx(), 5.dp.toPx())
                        )

                        val capePath = Path().apply {
                            moveTo(runnerX, runnerY - 11.dp.toPx())
                            lineTo(runnerX - 15.dp.toPx(), runnerY + 10.dp.toPx())
                            lineTo(runnerX + 7.dp.toPx(), runnerY + 11.dp.toPx())
                            close()
                        }
                        drawPath(capePath, color = Color(0xFF1F6E58))
                        drawPath(capePath, color = FajrGoldBright, style = Stroke(1.2.dp.toPx()))
                        drawCircle(
                            color = PureCardWhite,
                            radius = 5.5.dp.toPx(),
                            center = Offset(runnerX + 1.dp.toPx(), runnerY - 14.dp.toPx())
                        )
                    }

                    // Mini Solid White Hovering Word Card right above the thin line & golden globe!
                    if (cardAlpha > 0.05f) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureCardWhite,
                            border = BorderStroke(1.dp, AmberGold),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 14.dp, end = 22.dp)
                                .alpha(cardAlpha)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "سُبْحَانَ اللَّهِ",
                                    color = InkPrimary,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "SubhanAllah",
                                    color = EmeraldBrand,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // RIGHT: Live Interactive Tasbih Bead Cord!
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureCardWhite)
                        .border(1.dp, StoneBorder, RoundedCornerShape(14.dp))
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
                                    if (userBeadAnim.value > 0.20f) {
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
                        val topY = 18.dp.toPx()
                        val botY = size.height - 26.dp.toPx()

                        drawRoundRect(
                            color = AmberGold,
                            topLeft = Offset(cx - 1.8.dp.toPx(), topY),
                            size = Size(3.6.dp.toPx(), botY - topY + 16.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )

                        val chev = Path().apply {
                            moveTo(cx - 7.dp.toPx(), topY + 7.dp.toPx())
                            lineTo(cx, topY)
                            lineTo(cx + 7.dp.toPx(), topY + 7.dp.toPx())
                        }
                        drawPath(
                            chev,
                            color = EmeraldBrand,
                            style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        val autoFlick = if (demoHits == 0 && autoCycle < 0.34f) {
                            sin((autoCycle / 0.34f) * PI.toFloat()) * 0.72f
                        } else {
                            0f
                        }
                        val slide = maxOf(userBeadAnim.value, autoFlick)
                        val by = botY - slide * (botY - topY - 12.dp.toPx())
                        val r = 18.dp.toPx()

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
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualCueMicroPill(
                icon = Icons.Rounded.TouchApp,
                label = "Slide bead up ↑",
                modifier = Modifier.weight(1f)
            )
            VisualCueMicroPill(
                icon = Icons.Rounded.Speed,
                label = "Fast = Sprint",
                modifier = Modifier.weight(1f)
            )
            VisualCueMicroPill(
                icon = Icons.Rounded.Swipe,
                label = "Swipe lanes ↔",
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
        color = StoneSurfaceSubtle,
        border = BorderStroke(1.dp, StoneBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldBrand, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = InkPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Live3DWayfarerStudioStep(
    settings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "CHOOSE YOUR STYLE",
            color = EmeraldBrand,
            fontSize = 10.5.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Your Traveler & Tasbih",
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                TravelerSilhouette.MALE_CLOAKED to "Male Traveler",
                TravelerSilhouette.FEMALE_MODEST_ABAYA to "Female Traveler"
            ).forEach { (sil, title) ->
                val selected = settings.travelerSilhouette == sil
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (selected) EmeraldBrand else StoneSurfaceSubtle,
                    border = BorderStroke(1.dp, if (selected) EmeraldBrand else StoneBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLiveUpdateSettings { it.copy(travelerSilhouette = sil) } }
                ) {
                    Text(
                        text = title,
                        color = if (selected) Color.White else InkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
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
            Text("Robe Color", color = InkSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RobePalette.entries.forEach { pal ->
                    val selected = settings.robePalette == pal
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 26.dp)
                            .clip(CircleShape)
                            .background(Color(pal.previewColorHex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) AmberGold else StoneBorder,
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
            Text("Bead Style", color = InkSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) EmeraldBrand else Color(mat.capMetalHex),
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Thumb Side",
                color = InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 4.dp)
            )
            BeadPosition.entries.forEach { pos ->
                val selected = settings.beadPosition == pos
                FilterChip(
                    selected = selected,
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
                        selectedContainerColor = EmeraldBrand,
                        selectedLabelColor = Color.White,
                        containerColor = StoneSurfaceSubtle,
                        labelColor = InkPrimary
                    ),
                    border = null
                )
            }
        }
    }
}
