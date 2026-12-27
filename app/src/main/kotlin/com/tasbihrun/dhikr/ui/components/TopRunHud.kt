package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.ActiveRunSnapshot
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import kotlinx.coroutines.delay

/**
 * Clean, High-Contrast Gameplay HUD (Light & Dark Mode + Live UI Scale):
 * - Top Central Card gives 100% full width to the Dhikr phrase & English meaning (with smooth marquee).
 * - Directly BELOW the central card sits a crisp, bold, larger Counter Pill (`28 / 100`) so both
 *   the phrase and the bead counter are effortless to read at a glance!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopRunHud(
    snapshot: ActiveRunSnapshot,
    medallionScript: MedallionScript,
    showEnglishMeaning: Boolean,
    uiScale: Float = 1.08f,
    flowStreak: Int,
    noorOrbsCollected: Int,
    medallionHitPulseId: Long = 0L,
    isGuidedTourActive: Boolean = false,
    heroTitleFlightActive: Boolean = false,
    onPhraseCardBoundsChanged: (Rect) -> Unit = {},
    showHomeConfirm: Boolean,
    onHomeClick: () -> Unit,
    onDismissHomeConfirm: () -> Unit,
    onConfirmGoHome: (saveProgress: Boolean) -> Unit,
    onOpenHadithClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onEndAndReflectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val scale = uiScale.coerceIn(0.85f, 1.45f)
    val hitBorderFlash = remember { Animatable(0f) }
    var milestoneBannerText by remember { mutableStateOf<String?>(null) }
    var zoneToastText by remember { mutableStateOf<String?>(null) }
    var lastAnnouncedZone by remember { mutableStateOf(snapshot.currentZone) }

    LaunchedEffect(medallionHitPulseId) {
        if (medallionHitPulseId > 0L) {
            hitBorderFlash.snapTo(1f)
            hitBorderFlash.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(snapshot.currentZone) {
        if (snapshot.currentZone != lastAnnouncedZone) {
            lastAnnouncedZone = snapshot.currentZone
            zoneToastText = snapshot.currentZone.title
            delay(2200L)
            zoneToastText = null
        }
    }

    LaunchedEffect(snapshot.totalCount) {
        if (snapshot.totalCount > 0) {
            val mod = snapshot.totalCount % 100
            if (mod == 33 || mod == 66 || mod == 0) {
                milestoneBannerText = "${snapshot.totalCount} Completed · MashaAllah"
                delay(2200L)
                milestoneBannerText = null
            }
        }
    }

    val rawBarProgress = when {
        snapshot.stageTarget != null && snapshot.stageTarget > 0 ->
            (snapshot.stageCount.toFloat() / snapshot.stageTarget.toFloat()).coerceIn(0f, 1f)
        snapshot.totalTarget != null && snapshot.totalTarget > 0 ->
            (snapshot.totalCount.toFloat() / snapshot.totalTarget.toFloat()).coerceIn(0f, 1f)
        else -> snapshot.worldProgress.coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawBarProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "journeyProgress"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // 1. Top Row: [Home Circle] [Sleek Compact Central Phrase Card] [Hadith] [Pause]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border),
                    onClick = onHomeClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Home",
                            tint = c.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                val flash = hitBorderFlash.value
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(
                        width = if (flash > 0.05f) 2.0.dp else 1.dp,
                        color = if (flash > 0.05f) c.amberGold else c.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { coords ->
                            onPhraseCardBoundsChanged(coords.boundsInRoot())
                        }
                        .alpha(if (heroTitleFlightActive) 0f else 1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = snapshot.currentDhikr.displayTitle,
                            color = c.emeraldBrand,
                            fontSize = (14.5f * scale).sp,
                            lineHeight = (17.5f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    repeatDelayMillis = 900,
                                    initialDelayMillis = 450,
                                    velocity = 34.dp
                                )
                        )

                        if (showEnglishMeaning) {
                            Text(
                                text = snapshot.currentDhikr.englishMeaning,
                                color = c.inkSecondary,
                                fontSize = (10.8f * scale.coerceAtMost(1.22f)).sp,
                                lineHeight = (13.5f * scale.coerceAtMost(1.22f)).sp,
                                fontWeight = if (c.isDark) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1200,
                                        initialDelayMillis = 700,
                                        velocity = 28.dp
                                    )
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border),
                    onClick = onOpenHadithClick,
                    modifier = Modifier.size(40.dp)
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

                Surface(
                    shape = CircleShape,
                    color = c.card,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, c.border),
                    onClick = onPauseClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = c.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. Thicker Dark Green Capsule Progress Bar BELOW the Card and ABOVE the Counter Pill!
            if (snapshot.totalTarget != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val fillFrac = if (rawBarProgress <= 0.001f && animatedProgress <= 0.005f) {
                    0f
                } else {
                    animatedProgress.coerceIn(0.035f, 1f)
                }
                val trackBg = if (c.isDark) Color(0xDD131C27) else Color(0xEFF2EEE4)
                val trackBorder = if (c.isDark) Color(0xFF235C47) else Color(0x5517543E)
                val darkGreenGradient = Brush.horizontalGradient(
                    colors = if (c.isDark) {
                        listOf(
                            Color(0xFF104C38),
                            Color(0xFF186A4E),
                            Color(0xFF238463)
                        )
                    } else {
                        listOf(
                            Color(0xFF0C3D2D),
                            Color(0xFF145841),
                            Color(0xFF1D6F53)
                        )
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(trackBg)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, trackBorder),
                        modifier = Modifier.fillMaxSize()
                    ) {}
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFrac)
                            .height(9.dp)
                            .clip(CircleShape)
                            .background(darkGreenGradient)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.2.dp)
                                .align(Alignment.TopCenter)
                                .background(Color.White.copy(alpha = 0.22f))
                        )
                    }
                }
            }

            // 3. Larger, Bold Counter Badge Directly BELOW the Dark Green Progress Bar (`15 / 33`)!
            Spacer(modifier = Modifier.height(5.dp))
            val flash = hitBorderFlash.value
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.card,
                shadowElevation = 3.dp,
                border = BorderStroke(
                    width = if (flash > 0.05f) 1.8.dp else 1.dp,
                    color = if (flash > 0.05f) c.amberGold else c.border
                )
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
                ) {
                    val displayNum = if (snapshot.stageTarget != null) snapshot.stageCount else snapshot.totalCount
                    AnimatedContent(
                        targetState = displayNum,
                        transitionSpec = {
                            (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(140)))
                                .togetherWith(slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(120)))
                        },
                        label = "beadOdometerLarge"
                    ) { count ->
                        Text(
                            text = "$count",
                            color = c.inkPrimary,
                            fontSize = (22f * scale.coerceAtMost(1.32f)).sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (snapshot.stageTarget != null) {
                        Text(
                            text = " / ${snapshot.stageTarget}",
                            color = c.inkSecondary,
                            fontSize = (15f * scale.coerceAtMost(1.28f)).sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 1.5.dp)
                        )
                    } else {
                        Text(
                            text = " beads",
                            color = c.inkSecondary,
                            fontSize = (13.5f * scale.coerceAtMost(1.25f)).sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }

            // 3. Brief Zone / Milestone Toast
            val toastLabel = milestoneBannerText ?: zoneToastText
            AnimatedVisibility(
                visible = toastLabel != null,
                enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(300)) + scaleOut(targetScale = 0.96f),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (milestoneBannerText != null) c.amberSoft else c.card,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, if (milestoneBannerText != null) c.amberBorder else c.border)
                ) {
                    Text(
                        text = toastLabel.orEmpty(),
                        color = c.inkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Solid Home Confirmation Dialog
        AnimatedVisibility(
            visible = showHomeConfirm,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.modalScrim),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.cardElevated,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Go Back to Home?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You have completed ${snapshot.totalCount} beads so far.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { onConfirmGoHome(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emeraldBrand,
                                contentColor = c.onEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Save & Go Home", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDismissHomeConfirm,
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Keep Going", color = c.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { onConfirmGoHome(false) }) {
                            Text("Discard This Run", color = c.inkSecondary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // Solid Pause Modal
        AnimatedVisibility(
            visible = snapshot.isPaused && !showHomeConfirm,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.modalScrim),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = c.cardElevated,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Paused",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${snapshot.mode.title} · ${snapshot.totalCount} beads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.emeraldSoft,
                            border = BorderStroke(1.dp, c.emeraldBorder)
                        ) {
                            Text(
                                text = "“${snapshot.currentDhikr.englishMeaning}”",
                                color = c.emeraldBrand,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onResumeClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emeraldBrand,
                                contentColor = c.onEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onOpenHadithClick,
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = c.emeraldBrand, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Meaning & Hadith", color = c.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onEndAndReflectClick,
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.amberGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Finish & Save Progress", color = c.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestartClick,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Restart", color = c.inkSecondary, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = onHomeClick,
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = c.inkPrimary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Home", color = c.inkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
