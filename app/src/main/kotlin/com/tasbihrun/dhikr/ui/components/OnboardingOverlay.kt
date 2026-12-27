package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppThemeMode
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Real 3D Engine-Driven 4-Step Interactive Onboarding (Light & Dark Mode):
 * - Leaves the upper ~48% of the screen completely open to the LIVE 3D GOOGLE FILAMENT WORLD!
 * - Step 0: Our Promise (Zero Ads, 100% Free, Offline & Private, Zero Music + Light/Dark toggle).
 * - Step 1: Choose Traveler (Male/Female & Robe Color) + Choose Scene & Animated 3D Weather/Season
 *           (Rain, Winter Snow, Spring Petals, Windy, Summer Day, Starlit Night, live in 3D above!).
 * - Step 2: Live 3D Hovering Card & Font Size Slider (watch the real 3D card & counter scale live!).
 * - Step 3: Real 3D Mocap Running & High-Jump Tutorial (watch your real 3D Wayfarer sprint & leap
 *           into real 3D golden globes above, and try flicking the live bead & swiping lanes!).
 */
@Composable
fun OnboardingOverlay(
    step: Int,
    onStepChange: (Int) -> Unit,
    currentSettings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit,
    onDemoFlickBead: (Float) -> Unit,
    onDemoSwipeLane: (Int) -> Unit,
    onStartGuidedFirstRun: () -> Unit,
    onExploreCourtyard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val totalSteps = 4
    var demoHits by remember { mutableIntStateOf(0) }
    var laneDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Upper ~48% Live 3D Interactive Viewport Zone (supports real lane swiping on Step 3!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .align(Alignment.TopCenter)
                .pointerInput(step) {
                    if (step == 3) {
                        detectHorizontalDragGestures(
                            onDragStart = { laneDragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                laneDragAccum += dragAmount
                                if (laneDragAccum > 56f) {
                                    onDemoSwipeLane(1)
                                    laneDragAccum = 0f
                                } else if (laneDragAccum < -56f) {
                                    onDemoSwipeLane(-1)
                                    laneDragAccum = 0f
                                }
                            }
                        )
                    } else {
                        detectTapGestures { }
                    }
                }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Top bar over the live 3D showcase: Live 3D Stage Badge + Instant Light/Dark Mode Toggle!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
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
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = c.emeraldBrand,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (step) {
                                0 -> "Tasbih Run · Live 3D"
                                1 -> "${currentSettings.preferredEnvironment.label} · ${currentSettings.weatherMood.label}"
                                2 -> "Live Card Size · ${(currentSettings.uiAndCardScale * 100).toInt()}%"
                                else -> if (demoHits == 0) "Live 3D Tutorial · Try Bead Below!" else "MashaAllah · ${demoHits}× Jump!"
                            },
                            color = c.inkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Instant Light / Dark Mode Switch Pill right at the top of Onboarding!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border),
                    onClick = {
                        val nextTheme = if (c.isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                        onLiveUpdateSettings { it.copy(themeMode = nextTheme) }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (c.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Dark or Light Mode",
                            tint = c.amberGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (c.isDark) "Dark" else "Light",
                            color = c.inkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // On Step 2 (Size Preview), show a live-scaling Top Counter Badge preview too!
            if (step == 2) {
                val s = currentSettings.uiAndCardScale.coerceIn(0.85f, 1.45f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 44.dp)
                ) {
                    Text(
                        text = "28 / 100",
                        color = c.inkPrimary,
                        fontSize = (19f * s.coerceAtMost(1.32f)).sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom Solid Onboarding Sheet (100% crisp high-contrast Light or Dark surface!)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = c.card,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Progress Dots + Skip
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
                                    .width(if (active) 24.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> c.emeraldBrand
                                            idx < step -> c.emeraldBrand.copy(alpha = 0.45f)
                                            else -> c.border
                                        }
                                    )
                            )
                        }
                    }
                    TextButton(
                        onClick = onExploreCourtyard,
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Skip", color = c.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                    label = "live3DOnboardingStep",
                    modifier = Modifier.fillMaxWidth()
                ) { currentStep ->
                    when (currentStep) {
                        0 -> PurePromiseVisualStep()
                        1 -> TravelerWorldAndWeatherStep(
                            settings = currentSettings,
                            onLiveUpdateSettings = onLiveUpdateSettings
                        )
                        2 -> LiveCardAndFontScaleStep(
                            settings = currentSettings,
                            onLiveUpdateSettings = onLiveUpdateSettings,
                            onPreviewBeadMaterial = onPreviewBeadMaterial
                        )
                        else -> Real3DJumpAndBeadTutorialStep(
                            beadMaterial = currentSettings.beadMaterial,
                            demoHits = demoHits,
                            onFlickBead = { speedFactor ->
                                demoHits += 1
                                onDemoFlickBead(speedFactor)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { onStepChange(step - 1) },
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, null, tint = c.inkPrimary, modifier = Modifier.size(18.dp))
                            Text("Back", color = c.inkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            if (step < totalSteps - 1) {
                                onStepChange(step + 1)
                            } else {
                                onStartGuidedFirstRun()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.emeraldBrand,
                            contentColor = c.onEmerald
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        if (step == totalSteps - 1) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Guided First Run", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        } else {
                            Text("Continue", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PurePromiseVisualStep() {
    val c = TasbihTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "ASSALAMU ALAIKUM",
            color = c.emeraldBrand,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Welcome to Tasbih Run",
            style = MaterialTheme.typography.titleLarge,
            color = c.inkPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "A peaceful 3D dhikr companion: simple, private, and free.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.inkSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualPromiseBadge(
                icon = Icons.Rounded.Block,
                title = "No Ads",
                caption = "Zero popups ever",
                bg = c.emeraldSoft,
                border = c.emeraldBorder,
                accent = c.emeraldBrand,
                delayMs = 0,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.Rounded.LockOpen,
                title = "100% Free",
                caption = "Nothing locked",
                bg = c.amberSoft,
                border = c.amberBorder,
                accent = c.amberGold,
                delayMs = 50,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualPromiseBadge(
                icon = Icons.Rounded.Shield,
                title = "100% Private",
                caption = "Offline · No tracking",
                bg = c.bg,
                border = c.border,
                accent = c.emeraldBrand,
                delayMs = 100,
                modifier = Modifier.weight(1f)
            )
            VisualPromiseBadge(
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                title = "No Music",
                caption = "Natural water & bead",
                bg = c.bg,
                border = c.border,
                accent = c.amberGold,
                delayMs = 150,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = c.amberSoft,
            border = BorderStroke(1.dp, c.amberBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = c.amberGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Enjoy free · Optional support & dua live quietly in Settings",
                    color = c.inkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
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
    val c = TasbihTheme.colors
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        reveal.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(c.card),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    color = c.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                Text(
                    text = caption,
                    color = c.inkSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}

/**
 * Step 1: Traveler (Male/Female & Robe) + Choose Scene & Realistic Animated 3D Weather/Season!
 * Every tap immediately transforms the real 3D Filament viewport above!
 */
@Composable
private fun TravelerWorldAndWeatherStep(
    settings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    val c = TasbihTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "WATCH LIVE IN 3D ABOVE",
            color = c.emeraldBrand,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Traveler, World & Weather",
            style = MaterialTheme.typography.titleLarge,
            color = c.inkPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Male / Female + 4 Robe Color Circles on one crisp row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TravelerSilhouette.MALE_CLOAKED to "Male",
                    TravelerSilhouette.FEMALE_MODEST_ABAYA to "Female"
                ).forEach { (sil, label) ->
                    val sel = settings.travelerSilhouette == sil
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (sel) c.emeraldBrand else c.surfaceSubtle,
                        border = BorderStroke(1.dp, if (sel) c.emeraldBrand else c.border),
                        onClick = { onLiveUpdateSettings { it.copy(travelerSilhouette = sil) } }
                    ) {
                        Text(
                            text = label,
                            color = if (sel) c.onEmerald else c.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                RobePalette.entries.forEach { pal ->
                    val selected = settings.robePalette == pal
                    Box(
                        modifier = Modifier
                            .size(if (selected) 27.dp else 23.dp)
                            .clip(CircleShape)
                            .background(Color(pal.previewColorHex))
                            .border(
                                width = if (selected) 2.4.dp else 1.dp,
                                color = if (selected) c.amberGold else c.border,
                                shape = CircleShape
                            )
                            .clickable { onLiveUpdateSettings { it.copy(robePalette = pal) } }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Choose Scene (All Scenes, Open Desert, Courtyard, Meadow, Palm Oasis)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Scene", color = c.inkSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(54.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RunEnvironmentChoice.entries.forEach { env ->
                    val sel = settings.preferredEnvironment == env
                    FilterChip(
                        selected = sel,
                        onClick = { onLiveUpdateSettings { it.copy(preferredEnvironment = env) } },
                        label = { Text(env.label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.emeraldBrand,
                            selectedLabelColor = c.onEmerald,
                            containerColor = c.surfaceSubtle,
                            labelColor = c.inkPrimary
                        ),
                        border = null
                    )
                }
            }
        }

        // Choose Weather / Season / Day-Night (Twilight->Dawn, Summer Day, Clear Night, Rainy, Windy, Spring, Winter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mood", color = c.inkSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(54.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RunWeatherMood.entries.forEach { mood ->
                    val sel = settings.weatherMood == mood
                    FilterChip(
                        selected = sel,
                        onClick = { onLiveUpdateSettings { it.copy(weatherMood = mood) } },
                        label = { Text(mood.label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.amberGold,
                            selectedLabelColor = c.onAmber,
                            containerColor = c.surfaceSubtle,
                            labelColor = c.inkPrimary
                        ),
                        border = null
                    )
                }
            }
        }
    }
}

/**
 * Step 2: Comfortable Card & Font Size Slider (Live-scales the real 3D hovering card above!) + Bead Style!
 */
@Composable
private fun LiveCardAndFontScaleStep(
    settings: UserSettings,
    onLiveUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewBeadMaterial: (BeadMaterial) -> Unit
) {
    val c = TasbihTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "SLIDE & WATCH THE 3D CARD ABOVE",
            color = c.emeraldBrand,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Comfortable Reading Size",
            style = MaterialTheme.typography.titleLarge,
            color = c.inkPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("A", color = c.inkSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Slider(
                value = settings.uiAndCardScale,
                onValueChange = { v -> onLiveUpdateSettings { it.copy(uiAndCardScale = v) } },
                valueRange = 0.85f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = c.emeraldBrand,
                    activeTrackColor = c.emeraldBrand,
                    inactiveTrackColor = c.surfaceSubtle
                ),
                modifier = Modifier.weight(1f)
            )
            Text("A", color = c.inkPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }

        Text(
            text = "Size: ${(settings.uiAndCardScale * 100).toInt()}% · Adjustable anytime in Settings",
            color = c.inkSecondary,
            fontSize = 11.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5 Tactile Bead Materials with Live Click Sound Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bead Style", color = c.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                color = if (selected) c.emeraldBrand else Color(mat.capMetalHex),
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
    }
}

/**
 * Step 3: Real 3D Mocap Running & High-Jump Tutorial!
 * The real 3D Filament viewport above runs & leaps automatically AND responds immediately
 * when the user slides/taps the tactile Tasbih Bead right here!
 */
@Composable
private fun Real3DJumpAndBeadTutorialStep(
    beadMaterial: BeadMaterial,
    demoHits: Int,
    onFlickBead: (Float) -> Unit
) {
    val c = TasbihTheme.colors
    val scope = rememberCoroutineScope()
    val beadAnim = remember { Animatable(0f) }

    fun fireFlick(speedFactor: Float) {
        onFlickBead(speedFactor)
        scope.launch {
            beadAnim.snapTo(0.15f)
            beadAnim.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
            beadAnim.snapTo(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "REAL 3D GAMEPLAY · TRY IT LIVE",
            color = c.amberGold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Slide Bead Up to Run & Jump",
            style = MaterialTheme.typography.titleLarge,
            color = c.inkPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: 3 crisp visual cues explaining the real 3D runner above
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CueRowPill(icon = Icons.Rounded.TouchApp, text = "Slide bead up to move & hit globes")
                CueRowPill(icon = Icons.Rounded.Speed, text = "Release early to pause right in place")
                CueRowPill(icon = Icons.Rounded.Swipe, text = "Swipe 3D view left or right for lanes")
            }

            // Right: Live Tactile Tasbih Bead connected directly to the real 3D runner above!
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.bg)
                    .border(1.5.dp, c.emeraldBorder, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { fireFlick(0.68f) }
                    }
                    .pointerInput(Unit) {
                        var lastDragAmt = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                lastDragAmt = -dragAmount
                                val next = (beadAnim.value - dragAmount / 85f).coerceIn(0f, 1f)
                                scope.launch { beadAnim.snapTo(next) }
                            },
                            onDragEnd = {
                                if (beadAnim.value > 0.18f) {
                                    val speed = (lastDragAmt / 28f).coerceIn(0.35f, 1.0f)
                                    fireFlick(speed)
                                } else {
                                    scope.launch { beadAnim.animateTo(0f, spring(dampingRatio = 0.7f)) }
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val topY = 14.dp.toPx()
                    val botY = size.height - 22.dp.toPx()

                    drawRoundRect(
                        color = Color(0xFFD69B2E),
                        topLeft = Offset(cx - 1.8.dp.toPx(), topY),
                        size = Size(3.6.dp.toPx(), botY - topY + 14.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )

                    val chev = Path().apply {
                        moveTo(cx - 7.dp.toPx(), topY + 7.dp.toPx())
                        lineTo(cx, topY)
                        lineTo(cx + 7.dp.toPx(), topY + 7.dp.toPx())
                    }
                    drawPath(
                        chev,
                        color = c.emeraldBrand,
                        style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val by = botY - beadAnim.value * (botY - topY - 10.dp.toPx())
                    val r = 17.dp.toPx()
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
}

@Composable
private fun CueRowPill(icon: ImageVector, text: String) {
    val c = TasbihTheme.colors
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = c.surfaceSubtle,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = c.emeraldBrand, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = text,
                color = c.inkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
