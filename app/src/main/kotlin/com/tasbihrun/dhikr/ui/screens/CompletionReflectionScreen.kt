package com.tasbihrun.dhikr.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.RunCompletionSummary
import com.tasbihrun.dhikr.ui.theme.AlabasterBg
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.AmberSoft
import com.tasbihrun.dhikr.ui.theme.EmeraldBorder
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneDivider
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle

/**
 * Clean, Solid, Warm-Alabaster Completion Reflection Card.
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
        cardReveal.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        animatedCount.animateTo(summary.totalAdhkar.toFloat(), tween(800, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x880B101B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = PureCardWhite,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, StoneBorder),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(cardReveal.value)
                .scale(0.96f + 0.04f * cardReveal.value)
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
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AmberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TAQABBALALLAH",
                    color = EmeraldBrand,
                    fontSize = 11.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Session Complete",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = summary.mode.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReflectionMetricTile(
                        label = "BEADS COMPLETED",
                        value = "${animatedCount.value.toInt()}",
                        modifier = Modifier.weight(1f)
                    )
                    ReflectionMetricTile(
                        label = "MINDFUL TIME",
                        value = formatDuration(summary.durationSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (summary.phraseBreakdown.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AlabasterBg,
                        border = BorderStroke(1.dp, StoneBorder),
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
                                            color = InkPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = phrase.arabic,
                                            color = InkSecondary,
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    Text(
                                        text = "${count}×",
                                        color = EmeraldBrand,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                summary.newlyPlantedItem?.let { item ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Park,
                                contentDescription = null,
                                tint = EmeraldBrand,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "PLANTED IN MY OASIS",
                                    fontSize = 10.sp,
                                    letterSpacing = 1.2.sp,
                                    color = EmeraldBrand,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.label,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = item.description,
                                    color = InkSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = StoneDivider)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = summary.hadithReminder.textEnglish,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "— ${summary.hadithReminder.attribution}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onVisitSanctuary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBrand,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Spa, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Visit My Oasis", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunAgain,
                        border = BorderStroke(1.dp, StoneBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = EmeraldBrand, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Again", color = InkPrimary)
                    }

                    OutlinedButton(
                        onClick = onReturnHome,
                        border = BorderStroke(1.dp, StoneBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Home", color = InkPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onSupportClick) {
                    Icon(
                        Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ad-free forever · Buy the maker a coffee",
                        color = InkSecondary,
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
        color = StoneSurfaceSubtle,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(text = label, fontSize = 10.sp, letterSpacing = 1.0.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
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
