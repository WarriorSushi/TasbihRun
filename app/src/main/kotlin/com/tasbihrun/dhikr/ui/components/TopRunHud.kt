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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.ActiveRunSnapshot
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.WorldZone
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmerald
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassStrong
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep
import kotlinx.coroutines.delay

/**
 * GOTY-grade serene active-run HUD:
 * - Top-Left: Clear Home button (opens calm Save & Go Home sheet if adhkar > 0)
 * - Top-Center: Filigree counter + Arabic + Transliteration + CLEAR English Meaning pill + Zone & Flow badges
 * - Top-Right: Authentic Hadith Info button (book icon) + Pause button
 * - Dynamic Zone transition toast & Milestone celebration banners (33 / 66 / 100)
 * - Calm Pause modal with Resume, Hadith & Meaning, End & Reflect, Restart, and Return Home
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
    val pulseScale = remember { Animatable(1f) }
    val glowPulse = remember { Animatable(0f) }
    val hitShockwave = remember { Animatable(0f) }
    var milestoneBannerText by remember { mutableStateOf<String?>(null) }
    var zoneToastText by remember { mutableStateOf<String?>(null) }
    var lastAnnouncedZone by remember { mutableStateOf(snapshot.currentZone) }

    LaunchedEffect(medallionHitPulseId) {
        if (medallionHitPulseId > 0L) {
            hitShockwave.snapTo(0.01f)
            hitShockwave.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
            hitShockwave.snapTo(0f)
        }
    }

    LaunchedEffect(snapshot.currentZone) {
        if (snapshot.currentZone != lastAnnouncedZone) {
            lastAnnouncedZone = snapshot.currentZone
            zoneToastText = when (snapshot.currentZone) {
                WorldZone.ZONE_1_TWILIGHT_COURTYARD -> "Twilight Reflecting Courtyard"
                WorldZone.ZONE_2_GARDEN_CLOISTER -> "Entering Garden & Fountain Cloister"
                WorldZone.ZONE_3_DESERT_BRIDGE -> "Entering Desert Arch Causeway"
                WorldZone.ZONE_4_DAWN_OASIS -> "Entering Golden Dawn Oasis"
            }
            delay(2600L)
            zoneToastText = null
        }
    }

    LaunchedEffect(snapshot.totalCount) {
        if (snapshot.totalCount > 0) {
            pulseScale.snapTo(1.06f)
            pulseScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
            glowPulse.snapTo(1f)
            glowPulse.animateTo(0f, tween(420, easing = FastOutSlowInEasing))

            val mod = snapshot.totalCount % 100
            if (mod == 33 || mod == 66 || (snapshot.totalCount > 0 && mod == 0)) {
                milestoneBannerText = when (mod) {
                    33 -> "33 Complete · SubhanAllah"
                    66 -> "66 Complete · Alhamdulillah"
                    else -> "${snapshot.totalCount} Adhkar · MashaAllah"
                }
                delay(2400L)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Symmetrical Top Row: [Home] — [Centered Filigree Counter] — [Pause]
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x96111830),
                    border = BorderStroke(0.85.dp, FajrGoldBorder.copy(alpha = 0.78f)),
                    onClick = onHomeClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Return to Home",
                            tint = FajrGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Perfectly centered filigree counter banner
                val glowAlpha = (0.76f + 0.24f * glowPulse.value).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .scale(pulseScale.value)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x78101730),
                                    Color(0x9C131B38),
                                    Color(0x78101730),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val cx = w * 0.5f
                        val cy = h * 0.5f
                        val lineBrush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                FajrGoldBright.copy(alpha = 0.80f * glowAlpha),
                                FajrGold.copy(alpha = 0.92f * glowAlpha),
                                FajrGoldBright.copy(alpha = 0.80f * glowAlpha),
                                Color.Transparent
                            )
                        )
                        val insetX = w * 0.06f
                        val strokeW = (0.9f + 0.45f * glowPulse.value).dp.toPx()

                        drawLine(lineBrush, Offset(insetX, 1.dp.toPx()), Offset(cx - 8.dp.toPx(), 1.dp.toPx()), strokeWidth = strokeW)
                        drawLine(lineBrush, Offset(cx + 8.dp.toPx(), 1.dp.toPx()), Offset(w - insetX, 1.dp.toPx()), strokeWidth = strokeW)
                        drawLine(lineBrush, Offset(insetX, h - 1.dp.toPx()), Offset(cx - 8.dp.toPx(), h - 1.dp.toPx()), strokeWidth = strokeW)
                        drawLine(lineBrush, Offset(cx + 8.dp.toPx(), h - 1.dp.toPx()), Offset(w - insetX, h - 1.dp.toPx()), strokeWidth = strokeW)

                        val progW = (w - 2f * insetX) * animatedProgress.coerceIn(0.02f, 1f)
                        drawLine(
                            color = FajrGoldBright.copy(alpha = 0.96f),
                            start = Offset(insetX, h - 1.dp.toPx()),
                            end = Offset(insetX + progW, h - 1.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )

                        fun drawDiamond(dx: Float, dy: Float, r: Float) {
                            val p = Path().apply {
                                moveTo(dx, dy - r)
                                lineTo(dx + r, dy)
                                lineTo(dx, dy + r)
                                lineTo(dx - r, dy)
                                close()
                            }
                            drawPath(p, color = FajrGoldBright.copy(alpha = 0.92f * glowAlpha))
                        }
                        val dR = 3.5.dp.toPx()
                        drawDiamond(cx, 1.dp.toPx(), dR)
                        drawDiamond(cx, h - 1.dp.toPx(), dR)
                        drawDiamond(insetX, cy, dR)
                        drawDiamond(w - insetX, cy, dR)

                        // Satisfying Golden Circular Hit Ripple Ring expanding from the counter when a medallion bursts!
                        val hw = hitShockwave.value
                        if (hw in 0.01f..0.99f) {
                            val fade = (1f - hw) * (1f - hw)
                            val rx = (h * 0.6f) + hw * (w * 0.44f)
                            drawCircle(
                                color = FajrGoldBright.copy(alpha = 0.65f * fade),
                                radius = rx * 0.48f,
                                center = Offset(cx, cy),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (2.4f * fade).dp.toPx())
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(FajrGoldBright.copy(alpha = 0.28f * fade), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = rx * 0.55f
                                ),
                                radius = rx * 0.55f,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            val displayNum = if (snapshot.stageTarget != null) snapshot.stageCount else snapshot.totalCount
                            AnimatedContent(
                                targetState = displayNum,
                                transitionSpec = {
                                    (slideInVertically(tween(200)) { it / 2 } + fadeIn(tween(160)))
                                        .togetherWith(slideOutVertically(tween(160)) { -it / 2 } + fadeOut(tween(140)))
                                },
                                label = "beadOdometer"
                            ) { count ->
                                Text(
                                    text = "$count",
                                    color = TravertineIvory,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif
                                )
                            }
                            if (snapshot.stageTarget != null) {
                                Text(
                                    text = " / ${snapshot.stageTarget}",
                                    color = TravertineIvory.copy(alpha = 0.88f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Serif
                                )
                            }

                            Spacer(modifier = Modifier.width(7.dp))
                            val labelText = when (medallionScript) {
                                MedallionScript.ARABIC_ONLY -> snapshot.currentDhikr.arabic
                                else -> snapshot.currentDhikr.displayTitle
                            }
                            Text(
                                text = labelText,
                                color = FajrGoldBright,
                                fontSize = if (medallionScript == MedallionScript.ARABIC_ONLY) 17.sp else 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Serif,
                                maxLines = 1
                            )
                        }

                        if (medallionScript == MedallionScript.ARABIC_AND_TRANSLITERATION) {
                            Text(
                                text = snapshot.currentDhikr.arabic,
                                color = TravertineIvory.copy(alpha = 0.94f),
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Serif
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0x96111830),
                    border = BorderStroke(0.85.dp, FajrGoldBorder.copy(alpha = 0.78f)),
                    onClick = onPauseClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause Run",
                            tint = FajrGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Centered Row 2: Clear Meaning Card + Dedicated Authentic Hadith Button Pill + Flow/Zone Badges
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 62.dp, start = 14.dp, end = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    if (showEnglishMeaning) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xA80D152B),
                            border = BorderStroke(0.7.dp, FajrGoldBorder.copy(alpha = 0.50f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = "“${snapshot.currentDhikr.englishMeaning}”",
                                color = TravertineIvory.copy(alpha = 0.96f),
                                fontSize = 11.5.sp,
                                fontStyle = FontStyle.Italic,
                                fontFamily = FontFamily.Serif,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Prominent, unmistakable Authentic Hadith Button right beside the Meaning!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xB8162344),
                        border = BorderStroke(0.9.dp, FajrGold.copy(alpha = 0.72f)),
                        onClick = onOpenHadithClick
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = "Open Hadith and Meaning",
                                tint = FajrGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hadith",
                                color = FajrGoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Subtle Stage dots + Flow streak & Noor orbs badge row
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (snapshot.totalStages > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(snapshot.totalStages) { idx ->
                                val active = idx == snapshot.stageIndex
                                val done = idx < snapshot.stageIndex
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> FajrGoldBright
                                                done -> FajrGold.copy(alpha = 0.72f)
                                                else -> TravertineIvory.copy(alpha = 0.35f)
                                            }
                                        )
                                )
                            }
                        }
                    }

                    if (flowStreak >= 3) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OasisEmerald.copy(alpha = 0.45f),
                            border = BorderStroke(0.7.dp, OasisEmeraldLight.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "✦ Flow ×$flowStreak",
                                color = FajrGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (noorOrbsCollected > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x661E2B4E),
                            border = BorderStroke(0.6.dp, FajrGoldBorder.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "✧ $noorOrbsCollected",
                                color = FajrGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Gentle Zone Transition Toast
                AnimatedVisibility(
                    visible = zoneToastText != null && milestoneBannerText == null,
                    enter = fadeIn(tween(340)) + slideInVertically(tween(340)) { -it / 3 },
                    exit = fadeOut(tween(420)),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC121B36),
                        border = BorderStroke(0.8.dp, FajrGoldBorder)
                    ) {
                        Text(
                            text = zoneToastText.orEmpty(),
                            color = FajrGoldBright,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }

                // Serene Milestone Shimmer Pill (at 33, 66, 100)
                AnimatedVisibility(
                    visible = milestoneBannerText != null,
                    enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(420)) + scaleOut(targetScale = 0.94f),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xDD182342),
                        border = BorderStroke(1.dp, FajrGoldBright.copy(alpha = 0.85f))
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
                                text = milestoneBannerText.orEmpty(),
                                color = FajrGoldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Serif
                            )
                        }
                    }
                }
            }

            // Subtle first-run bottom-left swipe hint before first bead (hidden when GuidedFirstRunCoach is active!)
            if (snapshot.totalCount == 0 && !snapshot.isPaused && !showHomeConfirm && !isGuidedTourActive) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x880E162B),
                    border = BorderStroke(0.7.dp, FajrGoldBorder.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "↑ Flick bead · ↔ Weave lanes",
                            color = FajrGoldBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Calm Home Confirmation Sheet when tapping Home mid-run with progress > 0
        AnimatedVisibility(
            visible = showHomeConfirm,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA080D1C)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TwilightGlassStrong,
                    border = BorderStroke(1.dp, FajrGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Icon(Icons.Rounded.Home, null, tint = FajrGoldBright, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Return to Courtyard?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TravertineIvory
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You have recited ${snapshot.totalCount} adhkar in this run.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TravertineSubtle,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { onConfirmGoHome(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FajrGold,
                                contentColor = TwilightIndigoDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Save Progress & Go Home", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDismissHomeConfirm,
                            border = BorderStroke(1.dp, FajrGoldBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text("Keep Running", color = TravertineIvory)
                        }
                        TextButton(onClick = { onConfirmGoHome(false) }) {
                            Text("Leave Without Saving", color = TravertineSubtle, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Calm Pause Overlay (now includes Hadith & Meaning AND Return to Courtyard Home!)
        AnimatedVisibility(
            visible = snapshot.isPaused && !showHomeConfirm,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xA60A0F20)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TwilightGlassStrong,
                    border = BorderStroke(1.dp, FajrGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Take a Quiet Breath",
                            style = MaterialTheme.typography.headlineSmall,
                            color = FajrGoldBright
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${snapshot.mode.title} · ${snapshot.totalCount} adhkar recited",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TravertineSubtle,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "“${snapshot.currentDhikr.englishMeaning}”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = OasisEmeraldLight,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onResumeClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FajrGold,
                                contentColor = TwilightIndigoDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Resume Remembrance", fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onOpenHadithClick,
                            border = BorderStroke(1.dp, OasisEmeraldLight.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = OasisEmeraldLight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Meaning & Authentic Hadith", color = TravertineIvory)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = onEndAndReflectClick,
                            border = BorderStroke(1.dp, FajrGoldBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("End & Reflect", color = TravertineIvory)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestartClick,
                                border = BorderStroke(1.dp, Color(0x44A9B2C9)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TravertineSubtle, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Restart", color = TravertineSubtle, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = onHomeClick,
                                border = BorderStroke(1.dp, FajrGoldBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Home", color = TravertineIvory, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
