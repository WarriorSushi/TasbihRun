package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.RunCompletionSummary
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

/**
 * Calm Completion Reflection card displayed at the serene conclusion of a Sunnah Run.
 */
@Composable
fun CompletionReflectionScreen(
    summary: RunCompletionSummary,
    onVisitSanctuary: () -> Unit,
    onRunAgain: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedCount = remember { Animatable(0f) }
    val cardReveal = remember { Animatable(0f) }
    LaunchedEffect(summary.totalAdhkar) {
        cardReveal.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        animatedCount.animateTo(summary.totalAdhkar.toFloat(), tween(900, easing = FastOutSlowInEasing))
    }
    val auraTransition = rememberInfiniteTransition(label = "completionAura")
    val auraScale by auraTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auraScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xB80E1428),
                        Color(0xD8111A36),
                        Color(0xEC0E1428)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = TwilightGlassStrong,
            border = BorderStroke(1.dp, FajrGoldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(cardReveal.value)
                .scale(0.95f + 0.05f * cardReveal.value)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(auraScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(FajrGoldBright.copy(alpha = 0.45f), FajrGold.copy(alpha = 0.12f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(FajrGold.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = FajrGoldBright,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TAQABBALALLAH",
                    color = FajrGold,
                    fontSize = 11.sp,
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Remembrance Complete",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TravertineIvory,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = summary.mode.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TravertineSubtle
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Key Session Metrics Row with animated count-up odometer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReflectionMetricTile(
                        label = "TOTAL ADHKAR",
                        value = "${animatedCount.value.toInt()}",
                        modifier = Modifier.weight(1f)
                    )
                    ReflectionMetricTile(
                        label = "MINDFUL TIME",
                        value = formatDuration(summary.durationSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Phrase Breakdown
                if (summary.phraseBreakdown.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TwilightIndigoElevated.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.phraseBreakdown.forEach { (phrase, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = phrase.displayTitle,
                                            color = TravertineIvory,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = phrase.arabic,
                                            color = FajrGoldBright.copy(alpha = 0.85f),
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Text(
                                        text = "${count}×",
                                        color = FajrGoldBright,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Newly Planted Personal Sanctuary Item
                summary.newlyPlantedItem?.let { item ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OasisEmerald.copy(alpha = 0.28f),
                        border = BorderStroke(0.9.dp, OasisEmeraldLight.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Park,
                                contentDescription = null,
                                tint = OasisEmeraldLight,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "PLANTED IN YOUR SANCTUARY",
                                    fontSize = 10.sp,
                                    letterSpacing = 1.2.sp,
                                    color = OasisEmeraldLight,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.label,
                                    color = TravertineIvory,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = item.description,
                                    color = TravertineSubtle,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FajrGoldBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Authentic Hadith Reminder
                Text(
                    text = summary.hadithReminder.textEnglish,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = TravertineIvory.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "— ${summary.hadithReminder.attribution}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FajrGold
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onVisitSanctuary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FajrGold,
                        contentColor = TwilightIndigoDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Spa, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Visit Personal Sanctuary", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunAgain,
                        border = BorderStroke(1.dp, FajrGoldBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Again", color = TravertineIvory)
                    }

                    OutlinedButton(
                        onClick = onReturnHome,
                        border = BorderStroke(1.dp, FajrGoldBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = FajrGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Courtyard", color = TravertineIvory)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onSupportClick) {
                    Icon(
                        Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = FajrGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ad-free forever · Buy the maker a coffee",
                        color = TravertineSubtle,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ReflectionMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TwilightIndigoElevated.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(text = label, fontSize = 10.sp, letterSpacing = 1.1.sp, color = TravertineSubtle)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = FajrGoldBright
            )
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val mins = s / 60
    val rem = s % 60
    return if (mins > 0) "${mins}m ${rem}s" else "${rem}s"
}
