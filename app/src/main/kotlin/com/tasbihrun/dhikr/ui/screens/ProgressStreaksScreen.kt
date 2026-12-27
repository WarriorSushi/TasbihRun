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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.ui.theme.TasbihTheme
import java.time.LocalDate

@Composable
fun ProgressStreaksScreen(
    summary: DailyProgressSummary,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val today = LocalDate.now()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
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
                            text = "STORED PRIVATELY ON YOUR PHONE",
                            color = c.emeraldBrand,
                            fontSize = 11.sp,
                            letterSpacing = 1.3.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your Progress",
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = c.card,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(c.amberSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = c.amberGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${summary.currentStreakDays} Day${if (summary.currentStreakDays == 1) "" else "s"}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = c.inkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Current streak · Best: ${summary.longestStreakDays}d",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.inkSecondary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.emeraldSoft
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = c.emeraldBrand,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Private",
                                            color = c.emeraldBrand,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProgressStatPill("TODAY", "${summary.todayAdhkarCount}", Modifier.weight(1f))
                                ProgressStatPill("ALL TIME", "${summary.lifetimeTotalAdhkar}", Modifier.weight(1f))
                                ProgressStatPill("MY OASIS", "${summary.plantedItemsCount}", Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = c.card,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "MILESTONES",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkSecondary,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val milestones = listOf(
                                Triple("First Step", "33+ Beads", summary.lifetimeTotalAdhkar >= 33),
                                Triple("Dawn Traveler", "100+ Beads", summary.lifetimeTotalAdhkar >= 100),
                                Triple("Oasis Keeper", "3+ Planted", summary.plantedItemsCount >= 3),
                                Triple("3-Day Habit", "3d Streak", summary.longestStreakDays >= 3),
                                Triple("1,000 Beads", "1,000+ Total", summary.lifetimeTotalAdhkar >= 1000),
                                Triple("7-Day Peace", "7d Streak", summary.longestStreakDays >= 7)
                            )
                            for (r in 0 until 2) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = if (r == 0) 8.dp else 0.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (cIdx in 0 until 3) {
                                        val (title, sub, unlocked) = milestones[r * 3 + cIdx]
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (unlocked) c.emeraldSoft else c.surfaceSubtle,
                                            border = BorderStroke(
                                                1.dp,
                                                if (unlocked) c.emeraldBorder else c.border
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
                                                    tint = if (unlocked) c.emeraldBrand else c.inkMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = title,
                                                    color = if (unlocked) c.inkPrimary else c.inkMuted,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = sub,
                                                    color = if (unlocked) c.emeraldBrand else c.inkMuted,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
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

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = c.card,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "LAST 30 DAYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkSecondary,
                                letterSpacing = 1.2.sp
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
                                                    .background(if (active) c.emeraldBrand else c.surfaceSubtle)
                                                    .then(
                                                        if (isToday) {
                                                            Modifier.border(1.6.dp, c.amberGold, RoundedCornerShape(8.dp))
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${date.dayOfMonth}",
                                                    fontSize = 11.5.sp,
                                                    color = if (active) c.onEmerald else c.inkSecondary,
                                                    fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = c.card,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val maxPhraseCount = (summary.lifetimeByPhrase.values.maxOrNull() ?: 1).coerceAtLeast(1)
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "TOTALS BY PHRASE",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkSecondary,
                                letterSpacing = 1.2.sp
                            )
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
                                                color = c.inkPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = phrase.arabic,
                                                color = c.inkSecondary,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 13.5.sp
                                            )
                                        }
                                        Text(
                                            text = "$total",
                                            color = if (total > 0) c.emeraldBrand else c.inkMuted,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                    if (total > 0) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { barFrac.coerceAtLeast(0.03f) },
                                            color = c.emeraldBrand,
                                            trackColor = c.surfaceSubtle,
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
    val c = TasbihTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = c.surfaceSubtle,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(label, color = c.inkSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = c.inkPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}
