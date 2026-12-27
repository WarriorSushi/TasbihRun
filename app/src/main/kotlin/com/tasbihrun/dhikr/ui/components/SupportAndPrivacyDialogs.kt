package com.tasbihrun.dhikr.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.ui.theme.TasbihTheme

const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/warriorsushi"
const val PRIVACY_POLICY_URL = "https://altcorp.in/tasbihrun/privacy.html"

fun openExternalUrlSafely(context: Context, url: String, label: String) {
    val opened = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    if (!opened) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
            Toast.makeText(context, "Link copied: $url", Toast.LENGTH_LONG).show()
        }
    }
}

fun openBuyMeACoffee(context: Context) {
    openExternalUrlSafely(context, BUY_ME_A_COFFEE_URL, "Support Tasbih Run")
}

fun openOnlinePrivacyPolicy(context: Context) {
    openExternalUrlSafely(context, PRIVACY_POLICY_URL, "Tasbih Run Privacy Policy")
}

/**
 * Classy, warm, 100% solid minimal support card for Settings and Home — includes both
 * optional "Buy Me a Coffee" AND a humble "Make Dua for Me" button side by side.
 */
@Composable
fun TastefulSupportCard(
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val context = LocalContext.current
    var showHumbleDuaNote by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.amberBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(c.amberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (showHumbleDuaNote) Icons.Rounded.Favorite else Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        tint = if (showHumbleDuaNote) c.emeraldBrand else c.amberGold,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showHumbleDuaNote) "A HUMBLE REQUEST" else "AD-FREE & INDEPENDENT",
                        color = if (showHumbleDuaNote) c.emeraldBrand else c.amberGold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (showHumbleDuaNote) "Remember Syed Irfan in Dua" else "Support Tasbih Run",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = showHumbleDuaNote,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "supportCardMode"
            ) { duaMode ->
                if (duaMode) {
                    Column {
                        Text(
                            text = "Assalamu Alaikum — please never feel any obligation to donate. If you’d simply like to make a brief, sincere dua for me (Syed Irfan) for forgiveness, peace, and goodness in this world and the Hereafter, that gift means more than anything.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            lineHeight = 19.5.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    showHumbleDuaNote = false
                                    Toast.makeText(
                                        context,
                                        "JazakAllahu Khairan — may Allah bless you in both worlds.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.emeraldBrand,
                                    contentColor = c.onEmerald
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text("I Made a Dua · Ameen", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = { showHumbleDuaNote = false },
                                border = BorderStroke(1.dp, c.border),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Back", color = c.inkPrimary, fontSize = 12.5.sp)
                            }
                        }
                    }
                } else {
                    Column {
                        Text(
                            text = "Every mode and oasis tree is 100% free with zero ads and zero tracking. If Tasbih Run brings calm to your day, an optional coffee or a sincere dua means the world.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSupportClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.amberGold,
                                    contentColor = c.onAmber
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(Icons.Rounded.LocalCafe, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Buy a Coffee", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { showHumbleDuaNote = true },
                                border = BorderStroke(1.dp, c.emeraldBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = c.emeraldBrand,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Make Dua for Me",
                                    color = c.emeraldBrand,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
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

/**
 * Respectful, warm, once-every-30-days appreciation popup:
 * Features side-by-side "Buy Me a Coffee" AND a humble "Make Dua for Me" request for Syed Irfan,
 * plus "Continue Enjoying Free".
 */
@Composable
fun MonthlySupportDialog(
    onSupportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    val context = LocalContext.current
    var showHumbleDuaView by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.modalScrim)
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.cardElevated,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            AnimatedContent(
                targetState = showHumbleDuaView,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "monthlyPopupDuaView"
            ) { isDuaView ->
                if (isDuaView) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(c.emeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = c.emeraldBrand,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "A HUMBLE REQUEST · NEVER AN OBLIGATION",
                            color = c.emeraldBrand,
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Remember Me in Your Dua",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Assalamu Alaikum — thank you from my heart for using Tasbih Run. You never need to donate anything. If you’d kindly remember me (Syed Irfan, the developer) in a humble dua for forgiveness, barakah, and peace in this world and the Hereafter, that means more to me than any coffee.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                Toast.makeText(
                                    context,
                                    "JazakAllahu Khairan — may Allah grant you goodness in both worlds.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emeraldBrand,
                                contentColor = c.onEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("I Made a Dua · Ameen", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = { showHumbleDuaView = false }) {
                            Text("Back", color = c.inkSecondary, fontSize = 13.sp)
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(c.amberSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalCafe,
                                contentDescription = null,
                                tint = c.amberGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "A QUIET MONTHLY NOTE",
                            color = c.amberGold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Still Ad-Free. Always Yours.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "We never charge for Tasbih Run — no ads, no subscriptions, and no locked modes. If this app has brought calm to your month, an optional coffee or a humble dua for the maker (Syed Irfan) in this world and the Hereafter is deeply appreciated.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Side-by-side Donate OR Humble Dua choice!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSupportClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.amberGold,
                                    contentColor = c.onAmber
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.LocalCafe, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Donate", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                            }

                            Button(
                                onClick = { showHumbleDuaView = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = c.emeraldBrand,
                                    contentColor = c.onEmerald
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Make Dua for Me", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, c.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text("Continue Enjoying Free", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Complete Offline In-App Privacy Policy Dialog matching https://altcorp.in/tasbihrun/privacy.html.
 */
@Composable
fun PrivacyPolicyDialog(
    onOpenOnlineClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TasbihTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.modalScrim)
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.cardElevated,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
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
                                .background(c.emeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = c.emeraldBrand,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "PRIVACY POLICY",
                                color = c.emeraldBrand,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tasbih Run · AltCorp",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.inkPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c.surfaceSubtle)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close Privacy Policy",
                            tint = c.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Last Updated: December 27, 2026",
                    color = c.emeraldBrand,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = c.divider)
                Spacer(modifier = Modifier.height(12.dp))

                PolicySectionBlock(
                    heading = "1. Ownership",
                    body = "Tasbih Run (“the App”) is owned and operated by Syed Irfan, a sole proprietorship operating under the trade name AltCorp."
                )
                PolicySectionBlock(
                    heading = "2. Zero Data Collection (100% Offline)",
                    body = "Tasbih Run does not collect, transmit, store on external servers, or share any personal information. The App does not request Android’s INTERNET permission, has no user accounts, and includes zero analytics, zero crash-reporting SDKs, and zero advertising SDKs."
                )
                PolicySectionBlock(
                    heading = "3. On-Device Local Storage",
                    body = "Your dhikr session counts, private daily streaks, Personal Sanctuary oasis items, and preferences are stored strictly locally on your device using Android Jetpack Room and DataStore. You can erase all local data at any time by clearing the App’s storage or uninstalling the App."
                )
                PolicySectionBlock(
                    heading = "4. Device Permissions",
                    body = "Tasbih Run requests only android.permission.VIBRATE solely to provide optional tactile tasbih bead haptic feedback, which can be toggled off anytime in Settings."
                )
                PolicySectionBlock(
                    heading = "5. Optional External Links",
                    body = "If you voluntarily tap “Buy Me a Coffee” (buymeacoffee.com/warriorsushi) or open the web version of this Privacy Policy (altcorp.in/tasbihrun/privacy.html), your device opens your external web browser, where that external website’s own privacy policy applies."
                )
                PolicySectionBlock(
                    heading = "6. Children’s Privacy",
                    body = "Because Tasbih Run operates completely offline and collects zero personal data from any user of any age, no personal information from children under 13 (or any age) is ever collected."
                )
                PolicySectionBlock(
                    heading = "7. Contact Us",
                    body = "Owner: Syed Irfan (Sole Proprietorship · Trade Name: AltCorp)\nContact Email: drsyedirfan93@gmail.com / pashaseenainc@gmail.com\nWeb Policy: https://altcorp.in/tasbihrun/privacy.html"
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenOnlineClick,
                    border = BorderStroke(1.dp, c.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = c.emeraldBrand,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Online at altcorp.in", color = c.inkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.emeraldBrand,
                        contentColor = c.onEmerald
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PolicySectionBlock(
    heading: String,
    body: String
) {
    val c = TasbihTheme.colors
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = heading,
            color = c.inkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            color = c.inkSecondary,
            fontSize = 12.5.sp,
            lineHeight = 18.5.sp
        )
    }
}
