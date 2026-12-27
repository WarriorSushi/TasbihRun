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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.ActiveRunSnapshot
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.WorldZone
import com.tasbihrun.dhikr.ui.theme.AmberBorder
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.AmberSoft
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle
import kotlinx.coroutines.delay

/**
 * Clean, Minimal, Solid Gameplay HUD:
 * - Zero cluttered filigree lines or stacked floating badges!
 * - Because the crisp hovering card connected to each 3D golden globe already displays the
 *   Arabic & English phrase right in front of the runner, the top bar stays calm, solid, and effortless:
 *   [Solid Home Circle]  —  [Solid Warm-White Counter Pill + Progress Bar]  —  [Hadith] [Pause]
 */
@Composable
fun TopRunHud(
    snapshot: ActiveRunSnapshot,
    medallionScript: MedallionScript,
    showEnglishMeaning: Boolean,
    flowStreak: Int,
    noorOrbsCollected: Int,
    medallionHitPulseId: Long = 0L,
    isGuidedTourActive: Boolean = false,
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

    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.worldProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "journeyProgress"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Minimal, High-Contrast Solid Top Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Solid Home Button
                Surface(
                    shape = CircleShape,
                    color = PureCardWhite,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, StoneBorder),
                    onClick = onHomeClick,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Home",
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Clean Solid Center Counter Pill with Smooth Horizontal Marquee for Long Dhikr Names!
                val flash = hitBorderFlash.value
                @OptIn(ExperimentalFoundationApi::class)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PureCardWhite,
                    shadowElevation = 3.dp,
                    border = BorderStroke(
                        width = if (flash > 0.05f) 1.8.dp else 1.dp,
                        color = if (flash > 0.05f) AmberGold else StoneBorder
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StoneSurfaceSubtle
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    val displayNum = if (snapshot.stageTarget != null) snapshot.stageCount else snapshot.totalCount
                                    AnimatedContent(
                                        targetState = displayNum,
                                        transitionSpec = {
                                            (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(140)))
                                                .togetherWith(slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(120)))
                                        },
                                        label = "beadOdometer"
                                    ) { count ->
                                        Text(
                                            text = "$count",
                                            color = InkPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (snapshot.stageTarget != null) {
                                        Text(
                                            text = "/${snapshot.stageTarget}",
                                            color = InkSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snapshot.currentDhikr.displayTitle,
                                    color = EmeraldBrand,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            repeatDelayMillis = 900,
                                            initialDelayMillis = 450,
                                            velocity = 34.dp
                                        )
                                )
                            }
                        }

                        if (showEnglishMeaning) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = snapshot.currentDhikr.englishMeaning,
                                color = InkSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1200,
                                        initialDelayMillis = 800,
                                        velocity = 28.dp
                                    )
                            )
                        }

                        if (snapshot.totalTarget != null) {
                            Spacer(modifier = Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { animatedProgress.coerceAtLeast(0.03f) },
                                color = EmeraldBrand,
                                trackColor = StoneSurfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }

                // Clean Hadith Book Button
                Surface(
                    shape = CircleShape,
                    color = PureCardWhite,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, StoneBorder),
                    onClick = onOpenHadithClick,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = "Hadith & Meaning",
                            tint = EmeraldBrand,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Clean Solid Pause Button
                Surface(
                    shape = CircleShape,
                    color = PureCardWhite,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, StoneBorder),
                    onClick = onPauseClick,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Brief Zone / Milestone Toast (100% solid crisp pill, disappears cleanly!)
            val toastLabel = milestoneBannerText ?: zoneToastText
            AnimatedVisibility(
                visible = toastLabel != null,
                enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(300)) + scaleOut(targetScale = 0.96f),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (milestoneBannerText != null) AmberSoft else PureCardWhite,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, if (milestoneBannerText != null) AmberBorder else StoneBorder)
                ) {
                    Text(
                        text = toastLabel.orEmpty(),
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Solid, Clean Home Confirmation Dialog
        AnimatedVisibility(
            visible = showHomeConfirm,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x880B101B)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PureCardWhite,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, StoneBorder),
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
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You have completed ${snapshot.totalCount} beads so far.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { onConfirmGoHome(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBrand,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Save & Go Home", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDismissHomeConfirm,
                            border = BorderStroke(1.dp, StoneBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Keep Going", color = InkPrimary)
                        }
                        TextButton(onClick = { onConfirmGoHome(false) }) {
                            Text("Discard This Run", color = InkSecondary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // Solid, Clean Pause Modal
        AnimatedVisibility(
            visible = snapshot.isPaused && !showHomeConfirm,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x880B101B)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PureCardWhite,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, StoneBorder),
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
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${snapshot.mode.title} · ${snapshot.totalCount} beads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldSoft
                        ) {
                            Text(
                                text = "“${snapshot.currentDhikr.englishMeaning}”",
                                color = EmeraldBrand,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onResumeClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBrand,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume", fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onOpenHadithClick,
                            border = BorderStroke(1.dp, StoneBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = EmeraldBrand, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Meaning & Hadith", color = InkPrimary)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onEndAndReflectClick,
                            border = BorderStroke(1.dp, StoneBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Finish & Save Progress", color = InkPrimary)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestartClick,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Restart", color = InkSecondary, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = onHomeClick,
                                border = BorderStroke(1.dp, StoneBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Home", color = InkPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
