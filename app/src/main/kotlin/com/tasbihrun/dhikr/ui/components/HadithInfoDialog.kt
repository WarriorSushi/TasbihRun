package com.tasbihrun.dhikr.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.domain.AuthenticHadithRepository
import com.tasbihrun.dhikr.domain.DhikrPhrase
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
 * Serene, richly detailed Authentic Hadith & Meaning Popup.
 * Shows clear Arabic, transliteration, plain-language English meaning, reflection,
 * Sunnah timing, and verified Sahih al-Bukhari / Sahih Muslim narrations.
 */
@Composable
fun HadithInfoDialog(
    initialPhrase: DhikrPhrase,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPhrase by remember(initialPhrase) { mutableStateOf(initialPhrase) }
    var hadithIndex by remember(selectedPhrase) { mutableIntStateOf(0) }
    val hadiths = remember(selectedPhrase) {
        AuthenticHadithRepository.remindersForPhrase(selectedPhrase)
    }
    val currentHadith = hadiths[hadithIndex.coerceIn(0, hadiths.lastIndex)]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC8060A18))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = TwilightGlassStrong,
            border = BorderStroke(1.1.dp, FajrGoldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(FajrGold.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = FajrGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "MEANING & AUTHENTIC HADITH",
                                color = FajrGold,
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Sahih Sources",
                                color = TravertineIvory,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(TwilightIndigoElevated)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close Hadith & Meaning",
                            tint = TravertineIvory,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Dhikr Phrase Selector Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DhikrPhrase.entries.forEach { phrase ->
                        val active = phrase == selectedPhrase
                        FilterChip(
                            selected = active,
                            onClick = { selectedPhrase = phrase },
                            label = {
                                Text(
                                    text = phrase.displayTitle,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FajrGold,
                                selectedLabelColor = TwilightIndigoDeep,
                                containerColor = TwilightIndigoElevated.copy(alpha = 0.7f),
                                labelColor = TravertineIvory
                            ),
                            border = BorderStroke(
                                0.7.dp,
                                if (active) FajrGoldBright else FajrGoldBorder.copy(alpha = 0.35f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Highlighted Dhikr + Meaning Hero Card
                AnimatedContent(
                    targetState = selectedPhrase,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "hadithPhraseCard"
                ) { phrase ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xCC111933),
                        border = BorderStroke(0.9.dp, FajrGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x28F9DFA0), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Text(
                                text = phrase.arabic,
                                fontSize = 30.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = FajrGoldBright,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = phrase.transliteration,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp,
                                color = TravertineIvory,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = FajrGoldBorder.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "MEANING",
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OasisEmeraldLight
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = phrase.englishMeaning,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TravertineIvory,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )
                            if (phrase.reflection.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = phrase.reflection,
                                    fontSize = 13.sp,
                                    color = TravertineSubtle,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 19.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OasisEmerald.copy(alpha = 0.25f),
                                border = BorderStroke(0.7.dp, OasisEmeraldLight.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = OasisEmeraldLight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = phrase.whenToRecite,
                                        fontSize = 11.sp,
                                        color = TravertineIvory.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Verified Authentic Hadith Card with Prev/Next switcher
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TwilightIndigoElevated.copy(alpha = 0.85f),
                    border = BorderStroke(0.9.dp, FajrGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = FajrGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (currentHadith.title.isNotBlank()) currentHadith.title else "Authentic Narration",
                                    color = FajrGoldBright,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            if (hadiths.size > 1) {
                                Text(
                                    text = "${hadithIndex + 1} / ${hadiths.size}",
                                    color = TravertineSubtle,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (currentHadith.virtueHighlight.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = OasisEmeraldLight,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = currentHadith.virtueHighlight,
                                    color = OasisEmeraldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedContent(
                            targetState = currentHadith,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "hadithText"
                        ) { h ->
                            Column {
                                Text(
                                    text = h.textEnglish,
                                    color = TravertineIvory.copy(alpha = 0.95f),
                                    fontStyle = FontStyle.Italic,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "— ${h.attribution}",
                                    color = FajrGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (hadiths.size > 1) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x66101830),
                                    modifier = Modifier.clickable {
                                        hadithIndex = if (hadithIndex > 0) hadithIndex - 1 else hadiths.lastIndex
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, null, tint = FajrGoldBright, modifier = Modifier.size(16.dp))
                                        Text("Previous", color = TravertineIvory, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x66101830),
                                    modifier = Modifier.clickable {
                                        hadithIndex = (hadithIndex + 1) % hadiths.size
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Next Hadith", color = TravertineIvory, fontSize = 12.sp)
                                        Icon(Icons.Rounded.ChevronRight, null, tint = FajrGoldBright, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FajrGold,
                        contentColor = TwilightIndigoDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Continue in Peace", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All narrations are sourced strictly offline from Sahih al-Bukhari & Sahih Muslim.",
                    color = TravertineSubtle.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
