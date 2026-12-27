package com.tasbihrun.dhikr.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.ui.theme.FajrGold
import com.tasbihrun.dhikr.ui.theme.FajrGoldBorder
import com.tasbihrun.dhikr.ui.theme.FajrGoldBright
import com.tasbihrun.dhikr.ui.theme.OasisEmerald
import com.tasbihrun.dhikr.ui.theme.OasisEmeraldLight
import com.tasbihrun.dhikr.ui.theme.TravertineIvory
import com.tasbihrun.dhikr.ui.theme.TravertineSubtle
import com.tasbihrun.dhikr.ui.theme.TwilightGlassCard
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoDeep
import com.tasbihrun.dhikr.ui.theme.TwilightIndigoElevated
import java.time.LocalDate

/**
 * 100% Private Offline Progress & Streaks Screen (zero public leaderboards to preserve sincerity).
 */
@Composable
fun ProgressStreaksScreen(
    summary: DailyProgressSummary,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xDC0E1428), Color(0xF20E1428))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "PRIVATE RECORD · 100% OFFLINE",
                            color = FajrGold,
                            fontSize = 11.sp,
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Progress & Streaks",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TravertineIvory
                        )
                    }
                }

                // Private Streak Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = TwilightGlassCard,
                        border = BorderStroke(1.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = FajrGoldBright,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${summary.currentStreakDays} Day${if (summary.currentStreakDays == 1) "" else "s"}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = FajrGoldBright
                                        )
                                        Text(
                                            text = "Current Quiet Streak · Best: ${summary.longestStreakDays}d",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TravertineSubtle
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TwilightIndigoElevated
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = OasisEmeraldLight,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Private", color = OasisEmeraldLight, fontSize = 11.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProgressStatPill("TODAY", "${summary.todayAdhkarCount}", Modifier.weight(1f))
                                ProgressStatPill("LIFETIME", "${summary.lifetimeTotalAdhkar}", Modifier.weight(1f))
                                ProgressStatPill("OASIS", "${summary.plantedItemsCount}", Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Private Mindful Milestones Grid (100% Offline, Zero Public Leaderboards!)
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TwilightGlassCard,
                        border = BorderStroke(0.9.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "QUIET MILESTONES",
                                style = MaterialTheme.typography.labelSmall,
                                color = FajrGold,
                                letterSpacing = 1.5.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val milestones = listOf(
                                Triple("First Step", "33+ Adhkar", summary.lifetimeTotalAdhkar >= 33),
                                Triple("Dawn Wayfarer", "100+ Adhkar", summary.lifetimeTotalAdhkar >= 100),
                                Triple("Oasis Keeper", "3+ Gifts", summary.plantedItemsCount >= 3),
                                Triple("3-Day Rhythm", "3d Streak", summary.longestStreakDays >= 3),
                                Triple("1,000 Noor", "1,000+ Adhkar", summary.lifetimeTotalAdhkar >= 1000),
                                Triple("7-Day Peace", "7d Streak", summary.longestStreakDays >= 7)
                            )
                            for (r in 0 until 2) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = if (r == 0) 8.dp else 0.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until 3) {
                                        val (title, sub, unlocked) = milestones[r * 3 + c]
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (unlocked) OasisEmerald.copy(alpha = 0.30f) else TwilightIndigoElevated.copy(alpha = 0.45f),
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (unlocked) FajrGoldBright.copy(alpha = 0.72f) else Color(0x28A9B2C9)
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Spa,
                                                    contentDescription = null,
                                                    tint = if (unlocked) FajrGoldBright else TravertineSubtle.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = title,
                                                    color = if (unlocked) TravertineIvory else TravertineSubtle.copy(alpha = 0.65f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = sub,
                                                    color = if (unlocked) OasisEmeraldLight else TravertineSubtle.copy(alpha = 0.5f),
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 30-Day Quiet Calendar Grid (5 rows x 6 columns)
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TwilightGlassCard,
                        border = BorderStroke(0.9.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "LAST 30 DAYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = FajrGold,
                                letterSpacing = 1.5.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val startDate = today.minusDays(29)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (row in 0 until 5) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (col in 0 until 6) {
                                            val dayOffset = row * 6 + col
                                            val date = startDate.plusDays(dayOffset.toLong())
                                            val active = summary.activeEpochDaysLast30.contains(date.toEpochDay())
                                            val isToday = date == today
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1.25f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when {
                                                            active -> OasisEmerald
                                                            else -> TwilightIndigoElevated.copy(alpha = 0.65f)
                                                        }
                                                    )
                                                    .then(
                                                        if (isToday) {
                                                            Modifier.border(1.2.dp, FajrGoldBright, RoundedCornerShape(8.dp))
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${date.dayOfMonth}",
                                                    fontSize = 11.sp,
                                                    color = if (active) TravertineIvory else TravertineSubtle,
                                                    fontWeight = if (active || isToday) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Lifetime Totals by Dhikr Phrase
                item {
                    Text(
                        text = "LIFETIME TOTALS BY DHIKR",
                        style = MaterialTheme.typography.labelSmall,
                        color = FajrGold,
                        letterSpacing = 1.5.sp
                    )
                }

                item {
                    val maxPhraseCount = (summary.lifetimeByPhrase.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TwilightGlassCard,
                        border = BorderStroke(0.9.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DhikrPhrase.entries.forEach { phrase ->
                                val total = summary.lifetimeByPhrase[phrase] ?: 0
                                val barFrac = (total.toFloat() / maxPhraseCount.toFloat()).coerceIn(0f, 1f)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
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
                                            text = "$total",
                                            color = if (total > 0) FajrGoldBright else TravertineSubtle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    if (total > 0) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { barFrac.coerceAtLeast(0.03f) },
                                            color = FajrGold,
                                            trackColor = TwilightIndigoElevated,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AndalusianBottomNavBar(
                current = AppDestination.PROGRESS_STREAKS,
                onNavigate = onNavigate
            )
        }
    }
}

@Composable
private fun ProgressStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TwilightIndigoElevated.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(label, color = TravertineSubtle, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = TravertineIvory, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}
