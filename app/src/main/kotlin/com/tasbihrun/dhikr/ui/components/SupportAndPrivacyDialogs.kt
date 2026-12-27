package com.tasbihrun.dhikr.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbihrun.dhikr.ui.theme.AmberBorder
import com.tasbihrun.dhikr.ui.theme.AmberGold
import com.tasbihrun.dhikr.ui.theme.AmberSoft
import com.tasbihrun.dhikr.ui.theme.EmeraldBrand
import com.tasbihrun.dhikr.ui.theme.EmeraldSoft
import com.tasbihrun.dhikr.ui.theme.InkPrimary
import com.tasbihrun.dhikr.ui.theme.InkSecondary
import com.tasbihrun.dhikr.ui.theme.PureCardWhite
import com.tasbihrun.dhikr.ui.theme.StoneBorder
import com.tasbihrun.dhikr.ui.theme.StoneDivider
import com.tasbihrun.dhikr.ui.theme.StoneSurfaceSubtle

const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/warriorsushi"
const val PRIVACY_POLICY_URL = "https://altcorp.in/tasbihrun/privacy.html"

/**
 * Opens an external URL cleanly in the user's system browser without requiring
 * android.permission.INTERNET inside Tasbih Run itself.
 */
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
 * Classy, warm, 100% solid minimal support card for Settings and the bottom of Home.
 */
@Composable
fun TastefulSupportCard(
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardWhite,
        border = BorderStroke(1.dp, AmberBorder),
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
                        .background(AmberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AD-FREE & INDEPENDENT",
                        color = AmberGold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Support Tasbih Run",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Every session and oasis tree is 100% free with zero ads and zero tracking. If Tasbih Run brings calm to your day, an optional coffee helps support future updates.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Optional · Always free",
                    color = EmeraldBrand,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Button(
                    onClick = onSupportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Buy Me a Coffee",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

/**
 * Respectful, warm, once-every-30-days appreciation popup — clean solid card.
 */
@Composable
fun MonthlySupportDialog(
    onSupportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x880B101B))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardWhite,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, StoneBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AmberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "A QUIET MONTHLY NOTE",
                    color = AmberGold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Still Ad-Free. Always Yours.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "We never charge for Tasbih Run — no ads, no subscriptions, and no locked modes. If this app has brought calm to your month, an optional coffee helps keep independent development going.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onSupportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.LocalCafe, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buy Me a Coffee", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, StoneBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = EmeraldBrand,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Continue Enjoying Free", color = InkPrimary, fontSize = 13.5.sp)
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x880B101B))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardWhite,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, StoneBorder),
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
                                .background(EmeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = EmeraldBrand,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "PRIVACY POLICY",
                                color = EmeraldBrand,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tasbih Run · AltCorp",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(StoneSurfaceSubtle)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close Privacy Policy",
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Last Updated: December 27, 2026",
                    color = EmeraldBrand,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = StoneDivider)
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
                    border = BorderStroke(1.dp, StoneBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = EmeraldBrand,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Online at altcorp.in", color = InkPrimary, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBrand,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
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
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = heading,
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            color = InkSecondary,
            fontSize = 12.5.sp,
            lineHeight = 18.5.sp
        )
    }
}
