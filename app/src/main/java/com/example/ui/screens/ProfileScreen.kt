package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.bi
import com.example.data.computeRankProgress
import com.example.ui.OverlayScreen
import com.example.ui.components.FZCard
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.FlameHorizontalGradient
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VioletAccent

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    role: UserRole,
    missionsClaimableCount: Int = 0,
    chatUnreadCount: Int = 0,
    availableVouchersCount: Int = 0,
    luckySpendBdt: Long = 0L,
    onNavigateOverlay: (OverlayScreen) -> Unit,
    onLogout: () -> Unit,
    onShowToast: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val rankInfo = remember(profile) { computeRankProgress(profile) }
    val rankColor = Color(rankInfo.current.colorHex)

    val palette = FZTheme.palette
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.obsidian),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.navProfile, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            }
        }
        // Operator Dossier Card
        item {
            FZCard(
                borderColor = rankColor.copy(alpha = 0.55f),
                containerColor = palette.surface
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, rankColor, CircleShape)
                            .background(palette.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        FZLogoBadge(size = 48.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(profile?.ign.orEmpty().ifBlank { bi(bn, "FZ প্লেয়ার", "FZ Player") }, style = MaterialTheme.typography.headlineMedium, color = CreamWhite, modifier = Modifier.weight(1f, fill = false))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = rankColor.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, rankColor.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.MilitaryTech, null, tint = rankColor, modifier = Modifier.size(11.dp))
                                    Text(
                                        rankInfo.current.label(bn),
                                        style = FZTabularStyle.copy(fontSize = 10.sp, color = rankColor, fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("UID: ${profile?.ffUid.orEmpty()}", style = FZTabularStyle.copy(fontSize = 13.sp, color = LiveCyan))
                            IconButton(onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("FF UID", profile?.ffUid.orEmpty()))
                                onShowToast(bi(bn, "গেম UID কপি হয়েছে!", "Game UID copied!"))
                            }) {
                                Icon(Icons.Rounded.ContentCopy, s.copy, tint = MutedGray, modifier = Modifier.size(16.dp))
                            }
                            if ((profile?.dailyStreak ?: 0L) > 0L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(FlameOrange.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = FlameOrange, modifier = Modifier.size(12.dp))
                                    Text("${profile?.dailyStreak ?: 0}d", style = FZTabularStyle.copy(fontSize = 11.sp, color = MoltenGold))
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { onNavigateOverlay(OverlayScreen.Settings) },
                        modifier = Modifier.testTag("profile_edit_shortcut")
                    ) {
                        Icon(Icons.Rounded.Edit, bi(bn, "প্রোফাইল এডিট", "Edit profile"), tint = LiveCyan, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (rankInfo.next != null) bi(bn, "পরবর্তী র‍্যাংক: ${rankInfo.next.label(bn)} (${rankInfo.xpRemaining} XP বাকি)", "Next: ${rankInfo.next.label(bn)} (${rankInfo.xpRemaining} XP left)")
                        else bi(bn, "সর্বোচ্চ র‍্যাংক অর্জিত!", "Max Rank Achieved!"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                    Text("${rankInfo.xp} XP", style = FZTabularStyle.copy(fontSize = 11.sp, color = rankColor))
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(SlateElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rankInfo.progressToNext.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(FlameHorizontalGradient)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ProfileStat(s.matches, (profile?.matchesPlayed ?: 0L).toString(), LiveCyan)
                    ProfileStat(s.kills, (profile?.totalKills ?: 0L).toString(), FlameOrange)
                    ProfileStat(bi(bn, "বয়্যাহ", "Booyahs"), (profile?.totalBooyahs ?: 0L).toString(), MoltenGold)
                    ProfileStat(s.won, "৳${profile?.totalWon ?: 0L}", EmeraldGreen)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SlateElevated).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ProfileStat(bi(bn, "উইন রেট", "Win Rate"), "${profile?.winRatePercent ?: 0}%", EmeraldGreen)
                    ProfileStat(bi(bn, "গড় কিল", "Avg Kills"), String.format(Locale.US, "%.1f", profile?.avgKills ?: 0.0), FlameOrange)
                    ProfileStat("K/D", String.format(Locale.US, "%.2f", profile?.kdRatio ?: 0.0), LiveCyan)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Role-Gated Admin / Host Panel CTA
        if (role == UserRole.SUPER_ADMIN || role == UserRole.MATCH_HOST) {
            item {
                FZCard(
                    borderColor = MoltenGold.copy(alpha = 0.7f),
                    containerColor = Color(0xFF211A0E),
                    onClick = { onNavigateOverlay(OverlayScreen.AdminDashboard) },
                    modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MoltenGold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, null, tint = MoltenGold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (role == UserRole.SUPER_ADMIN) s.adminDashboard else s.hostPanel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MoltenGold
                            )
                            Text(
                                if (role == UserRole.SUPER_ADMIN) bi(bn, "সম্পূর্ণ নিয়ন্ত্রণ: পেমেন্ট, ইউজার, রুম ও অ্যানালিটিক্স", "Full control: Payments, Users, Rooms & Analytics")
                                else bi(bn, "রুম আইডি প্রকাশ ও স্কোরবোর্ড পরিচালনা করুন", "Manage Room IDs & enter match scoreboards"),
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamWhite.copy(alpha = 0.8f)
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // WhatsApp-Style E2EE Chat Hub & Official Admin Support
        item {
            FZCard(
                borderColor = EmeraldGreen.copy(alpha = 0.6f),
                containerColor = Color(0xFF0E1B16),
                onClick = { onNavigateOverlay(OverlayScreen.ChatHub()) },
                modifier = Modifier.fillMaxWidth().testTag("profile_chat_hub_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(EmeraldGreen.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MarkChatUnread, null, tint = EmeraldGreen)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                bi(bn, "এনক্রিপ্টেড চ্যাট ও সাপোর্ট", "E2EE Chats & Admin Support"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CreamWhite
                            )
                            Icon(Icons.Rounded.Lock, null, tint = EmeraldGreen, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            bi(bn, "UID সার্চ, গ্রুপ, ফটো, ভয়েস ও লাইভ অ্যাডমিন", "Search UID/IGN, Groups, Voice & Live Admin"),
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveCyan
                        )
                    }
                    if (chatUnreadCount > 0) {
                        Surface(shape = RoundedCornerShape(10.dp), color = palette.primary) {
                            Text(
                                "$chatUnreadCount NEW",
                                style = FZTabularStyle.copy(fontSize = 10.sp, color = CreamWhite, fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = EmeraldGreen, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Lucky Draw Side Arena Row
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlateSurface,
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clickable { onNavigateOverlay(OverlayScreen.LuckyDraw) }
                    .testTag("profile_lucky_draw_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MoltenGold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Casino, null, tint = MoltenGold, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bi(bn, "লাকি ড্র অ্যারেনা (ফ্রি ম্যাচ)", "Lucky Draw Arena (Free Passes)"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CreamWhite)
                        Text(
                            bi(bn, "৳$luckySpendBdt / ৳৫০০ মাইলস্টোন • র‍্যান্ডম স্পিন", "৳$luckySpendBdt played • ৳500+ Pass & Random Spins"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray,
                            maxLines = 1
                        )
                    }
                    if (availableVouchersCount > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = EmeraldGreen) {
                            Text(
                                "$availableVouchersCount PASS",
                                style = FZTabularStyle.copy(fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = MoltenGold, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Highlighted Missions & Rank Tier Row
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlateSurface,
                border = BorderStroke(1.dp, if (missionsClaimableCount > 0) MoltenGold.copy(alpha = 0.7f) else rankColor.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clickable { onNavigateOverlay(OverlayScreen.MissionsAndRank) }
                    .testTag("profile_missions_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MoltenGold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MilitaryTech, null, tint = MoltenGold, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bi(bn, "মিশন ও র‍্যাংক টিয়ার", "Missions & Rank Tiers"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CreamWhite)
                        Text(rankInfo.current.perk(bn), style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1)
                    }
                    if (missionsClaimableCount > 0) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MoltenGold) {
                            Text(
                                bi(bn, "$missionsClaimableCount ক্লেইম", "$missionsClaimableCount READY"),
                                style = FZTabularStyle.copy(fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = MoltenGold, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Menu Rows
        val items = listOf(
            Triple(s.seasonPass, Icons.Rounded.EmojiEvents, MoltenGold) to OverlayScreen.SeasonPass,
            Triple(s.leaderboard, Icons.Rounded.Leaderboard, LiveCyan) to OverlayScreen.Leaderboard,
            Triple(s.mySquad, Icons.Rounded.Groups, FlameOrange) to OverlayScreen.MySquad,
            Triple(s.dailyCheckIn, Icons.Rounded.CalendarMonth, EmeraldGreen) to OverlayScreen.DailyCheckIn,
            Triple(s.referEarn, Icons.Rounded.CardGiftcard, VioletAccent) to OverlayScreen.ReferEarn,
            Triple(s.supportRules, Icons.Rounded.SupportAgent, LiveCyan) to OverlayScreen.SupportRules,
            Triple(s.settings, Icons.Rounded.Settings, MutedGray) to OverlayScreen.Settings,
        )
        items.forEach { (meta, target) ->
            item {
                ProfileMenuRow(
                    title = meta.first,
                    icon = meta.second,
                    tint = meta.third,
                    onClick = { onNavigateOverlay(target) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            ProfileMenuRow(
                title = s.logout,
                icon = Icons.AutoMirrored.Rounded.Logout,
                tint = AlertRed,
                onClick = onLogout
            )
            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = FZTabularStyle.copy(fontSize = 18.sp, color = color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray)
    }
}

@Composable
private fun ProfileMenuRow(title: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth().height(56.dp).clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = CreamWhite, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = MutedGray, modifier = Modifier.size(14.dp))
        }
    }
}
