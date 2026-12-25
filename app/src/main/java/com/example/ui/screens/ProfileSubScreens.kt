package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.ClanWar
import com.example.data.FXAudioEngine
import com.example.data.Guild
import com.example.data.LeaderboardEntry
import com.example.data.LocalAppStrings
import com.example.data.ReferralRecord
import com.example.data.SfxMode
import com.example.data.SfxType
import com.example.data.Ticket
import com.example.data.UserPrefs
import com.example.data.UserProfile
import com.example.data.bi
import com.example.data.localizedTicketStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.FZPullRefreshBox
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PlayerStatsModal
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.BkashPink
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.paletteFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val s = LocalAppStrings.current
    val palette = FZTheme.palette
    BackHandler { onBack() }
    Column(modifier = Modifier.fillMaxSize().background(palette.obsidian)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = palette.textPrimary)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
            LanguageTogglePill(isBangla = s.isBangla, onToggle = onToggleLanguage)
        }
        content()
    }
}

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    guilds: List<Guild> = emptyList(),
    seasonMode: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    var boardTab by remember { mutableStateOf("PLAYERS") }
    var metric by remember { mutableStateOf(if (seasonMode) "SEASON" else "EARNINGS") }
    var modeFilter by remember { mutableStateOf("ALL") }
    var selectedPlayer by remember { mutableStateOf<Pair<LeaderboardEntry, Int>?>(null) }
    val modeChips = remember(bn) {
        listOf(
            "ALL" to bi(bn, "সব মোড", "All Modes"),
            "BR_SOLO" to bi(bn, "বিআর সলো", "BR Solo"),
            "BR_DUO" to bi(bn, "বিআর ডুও", "BR Duo"),
            "BR_SQUAD" to bi(bn, "বিআর স্কোয়াড", "BR Squad"),
            "CLASH_SQUAD" to bi(bn, "ক্ল্যাশ স্কোয়াড", "Clash Squad"),
            "LONE_WOLF" to bi(bn, "লোন উলফ", "Lone Wolf"),
            "CHALLENGE" to bi(bn, "চ্যালেঞ্জ", "Challenges")
        )
    }
    val filteredEntries = remember(entries, modeFilter) {
        if (modeFilter == "ALL") entries
        else entries.filter {
            it.matchesForMode(modeFilter) > 0L ||
                it.earningsForMode(modeFilter) > 0L ||
                it.killsForMode(modeFilter) > 0L
        }
    }
    val sorted = remember(filteredEntries, metric, modeFilter) {
        when (metric) {
            "KILLS" -> filteredEntries.sortedByDescending { it.killsForMode(modeFilter) }
            "BOOYAHS" -> filteredEntries.sortedByDescending { it.booyahsForMode(modeFilter) }
            "SEASON" -> filteredEntries.sortedByDescending { it.seasonPoints }
            else -> filteredEntries.sortedByDescending { it.earningsForMode(modeFilter) }
        }
    }
    val sortedClans = remember(guilds) {
        guilds.sortedWith(compareByDescending<Guild> { it.warPoints }.thenByDescending { it.wins })
    }
    SubScreenScaffold(if (seasonMode) s.seasonPass else s.leaderboard, onBack, onToggleLanguage) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (seasonMode) {
                FZCard(borderColor = MoltenGold.copy(alpha = 0.6f)) {
                    Text(bi(bn, "সিজন 4 • মাসিক টপ-10 বোনাস পুল", "SEASON 4 • MONTHLY TOP-10 BONUS POOL"), style = MaterialTheme.typography.titleMedium, color = MoltenGold)
                    Text(bi(bn, "মাসিক রিসেটে শীর্ষ 10 জন প্লেয়ার স্বয়ংক্রিয়ভাবে অতিরিক্ত বোনাস পান।", "Top 10 players earn extra BDT bonus automatically on monthly reset."), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                }
                Spacer(Modifier.height(10.dp))
            }
            // Solo Players / Clans toggle
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "PLAYERS" to bi(bn, "সলো প্লেয়ার", "Solo Players"),
                    "CLANS" to bi(bn, "ক্ল্যান র‍্যাংকিং (${sortedClans.size})", "Clans (${sortedClans.size})")
                ).forEach { (key, lbl) ->
                    val sel = boardTab == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) LiveCyan.copy(alpha = 0.22f) else SlateSurface,
                        border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                        modifier = Modifier.weight(1f).height(42.dp).clickable { boardTab = key }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(lbl, style = MaterialTheme.typography.labelLarge.copy(color = if (sel) LiveCyan else MutedGray, fontSize = 12.sp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            if (boardTab == "CLANS") {
                FZPullRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                    if (sortedClans.isEmpty()) {
                        EmptyStateView(
                            bi(bn, "এখনো কোনো ক্ল্যান নেই", "No Clans Ranked Yet"),
                            bi(bn, "স্কোয়াড তৈরি করে ক্ল্যান ওয়ার খেললেই র‍্যাংকিংয়ে উঠে যাবেন।", "Create a squad and win Clan Wars to climb the rankings."),
                            icon = Icons.Rounded.Groups
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(sortedClans, key = { _, g -> g.id }) { idx, g ->
                                val rankColor = when (idx) {
                                    0 -> MoltenGold
                                    1 -> Color(0xFFD0D5DD)
                                    2 -> Color(0xFFCD7F32)
                                    else -> MutedGray
                                }
                                FZCard(borderColor = if (idx < 3) rankColor.copy(alpha = 0.55f) else SlateBorder) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${idx + 1}", style = FZTabularStyle.copy(fontSize = 18.sp, color = rankColor), modifier = Modifier.width(38.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${g.name} [${g.tag}]", style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                                            Text(
                                                "${g.wins}W • ${g.losses}L • WR ${g.winRatePercent}% • ${g.members.size + 1}P",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedGray
                                            )
                                        }
                                        Text("${g.warPoints} PTS", style = FZTabularStyle.copy(fontSize = 16.sp, color = EmeraldGreen))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(modeChips) { (key, label) ->
                        val sel = modeFilter == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) LiveCyan.copy(alpha = 0.22f) else SlateSurface,
                            border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                            modifier = Modifier.height(34.dp).clickable { modeFilter = key }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (sel) LiveCyan else MutedGray,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "EARNINGS" to bi(bn, "আয়", "EARNINGS"),
                        "KILLS" to bi(bn, "কিল", "KILLS"),
                        "BOOYAHS" to bi(bn, "বয়্যাহ", "BOOYAHS"),
                        "SEASON" to bi(bn, "সিজন", "SEASON")
                    ).forEach { (m, lbl) ->
                        val sel = metric == m
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) FlameOrange else SlateSurface,
                            border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                            modifier = Modifier.weight(1f).height(38.dp).clickable { metric = m }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (sorted.size >= 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        PodiumTile(2, sorted[1], metric, modeFilter, bn, Color(0xFFC0C0C0), Modifier.weight(1f)) { selectedPlayer = sorted[1] to 2 }
                        PodiumTile(1, sorted[0], metric, modeFilter, bn, MoltenGold, Modifier.weight(1.1f)) { selectedPlayer = sorted[0] to 1 }
                        PodiumTile(3, sorted[2], metric, modeFilter, bn, Color(0xFFCD7F32), Modifier.weight(1f)) { selectedPlayer = sorted[2] to 3 }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                FZPullRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                    if (sorted.isEmpty()) {
                        EmptyStateView(
                            bi(bn, "এখনও কোনো লিডারবোর্ড ডেটা নেই", "No Leaderboard Entries Yet"),
                            bi(bn, "ভিক্টরি ক্লেইম বা ম্যাচ ফলাফল অনুমোদন হলেই র‍্যাংকিং অটো-আপডেট হবে।", "Rankings update automatically once victory claims or results are approved.")
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(sorted) { idx, e ->
                                val valStr = when (metric) {
                                    "KILLS" -> "${e.killsForMode(modeFilter)} K"
                                    "BOOYAHS" -> "${e.booyahsForMode(modeFilter)} W"
                                    "SEASON" -> "${e.seasonPoints} PTS"
                                    else -> "৳${e.earningsForMode(modeFilter)}"
                                }
                                val matchesCount = e.matchesForMode(modeFilter)
                                FZCard(onClick = { selectedPlayer = e to (idx + 1) }) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${idx + 1}", style = FZTabularStyle.copy(fontSize = 18.sp, color = if (idx < 3) MoltenGold else MutedGray), modifier = Modifier.width(38.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(e.ign, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                                            Text(
                                                if (modeFilter == "ALL") {
                                                    "UID ${e.ffUid} • ${e.matchesPlayed}M • WR ${e.winRatePercent}% • KD ${String.format(Locale.US, "%.1f", e.kdRatio)}"
                                                } else {
                                                    "UID ${e.ffUid} • ${matchesCount}M • ${e.killsForMode(modeFilter)}K • ${e.booyahsForMode(modeFilter)}W"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedGray
                                            )
                                        }
                                        Text(valStr, style = FZTabularStyle.copy(fontSize = 17.sp, color = EmeraldGreen))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPlayer?.let { (entry, rank) ->
        PlayerStatsModal(entry = entry, rank = rank, onDismiss = { selectedPlayer = null })
    }
}

@Composable
private fun PodiumTile(
    rank: Int,
    entry: LeaderboardEntry,
    metric: String,
    modeFilter: String,
    bn: Boolean,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit = {}
) {
    val valStr = when (metric) {
        "KILLS" -> bi(bn, "${entry.killsForMode(modeFilter)} কিল", "${entry.killsForMode(modeFilter)} Kills")
        "BOOYAHS" -> bi(bn, "${entry.booyahsForMode(modeFilter)} জয়", "${entry.booyahsForMode(modeFilter)} Wins")
        "SEASON" -> "${entry.seasonPoints} PTS"
        else -> "৳${entry.earningsForMode(modeFilter)}"
    }
    Surface(
        modifier = modifier.height(if (rank == 1) 128.dp else 108.dp).clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.EmojiEvents, null, tint = color, modifier = Modifier.size(if (rank == 1) 26.dp else 20.dp))
            Text("#$rank", style = FZTabularStyle.copy(fontSize = 14.sp, color = color))
            Text(entry.ign, style = MaterialTheme.typography.labelMedium, color = CreamWhite, maxLines = 1)
            Text(valStr, style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen), maxLines = 1)
        }
    }
}

@Composable
fun DailyCheckInScreen(
    profile: UserProfile?,
    isBusy: Boolean,
    onClaim: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val claimedToday = profile?.lastCheckInDay == today
    val streak = (profile?.dailyStreak ?: 0L).toInt()
    SubScreenScaffold(s.dailyCheckIn, onBack, onToggleLanguage) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            FZCard(borderColor = EmeraldGreen.copy(alpha = 0.5f)) {
                Text(bi(bn, "7 দিনের স্ট্রিক রিওয়ার্ড", "7-DAY STREAK REWARDS"), style = MaterialTheme.typography.titleLarge, color = CreamWhite)
                Text(bi(bn, "প্রতিদিন চেক-ইন করে বোনাস ব্যালেন্স + 30 XP জিতে নিন!", "Check in daily for escalating Bonus Balance + 30 XP!"), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        val done = day <= streak
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (done) EmeraldGreen.copy(alpha = 0.22f) else SlateElevated)
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("D$day", style = MaterialTheme.typography.labelSmall, color = if (done) EmeraldGreen else MutedGray)
                            Spacer(Modifier.height(4.dp))
                            if (done) Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                            else Text("৳${day * 5}", style = FZTabularStyle.copy(fontSize = 11.sp, color = MoltenGold))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                FZGradientButton(
                    text = if (claimedToday) bi(bn, "আজকের বোনাস নেওয়া হয়েছে", "CLAIMED TODAY")
                    else if (isBusy) bi(bn, "নেওয়া হচ্ছে…", "CLAIMING…")
                    else bi(bn, "দিন ${(streak % 7) + 1} এর বোনাস নিন", "CLAIM DAY ${(streak % 7) + 1} BONUS"),
                    enabled = !claimedToday && !isBusy,
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun MySquadScreen(
    guilds: List<Guild>,
    allGuilds: List<Guild> = emptyList(),
    clanWars: List<ClanWar> = emptyList(),
    currentUserId: String = "",
    isBusy: Boolean,
    onSaveGuild: (name: String, tag: String, members: List<String>, existingId: String?, inviteCode: String, memberUids: List<String>) -> Unit,
    onJoinByCode: (String) -> Unit = {},
    onCreateClanWar: (guild: Guild, title: String, mode: String, mapName: String, stakePoints: Long) -> Unit = { _, _, _, _, _ -> },
    onAcceptClanWar: (ClanWar, Guild) -> Unit = { _, _ -> },
    onCancelClanWar: (ClanWar) -> Unit = {},
    onShowToast: (String) -> Unit = {},
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val existing = guilds.firstOrNull()
    val liveMyGuild = allGuilds.firstOrNull { it.id == existing?.id } ?: existing
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var tag by remember(existing?.id) { mutableStateOf(existing?.tag.orEmpty()) }
    var m1 by remember(existing?.id) { mutableStateOf(existing?.members?.getOrNull(0).orEmpty()) }
    var m2 by remember(existing?.id) { mutableStateOf(existing?.members?.getOrNull(1).orEmpty()) }
    var m3 by remember(existing?.id) { mutableStateOf(existing?.members?.getOrNull(2).orEmpty()) }
    var joinCode by remember { mutableStateOf("") }
    var showCreateWarDialog by remember { mutableStateOf(false) }
    var warTitle by remember { mutableStateOf("4v4 Friendly Scrim") }
    var warMode by remember { mutableStateOf("CLASH_SQUAD") }
    var warMap by remember { mutableStateOf("Bermuda") }
    var warStake by remember { mutableStateOf("50") }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlameOrange, unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated, unfocusedContainerColor = SlateElevated
    )
    SubScreenScaffold(s.mySquad, onBack, onToggleLanguage) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (liveMyGuild != null) {
                item {
                    FZCard(borderColor = MoltenGold.copy(alpha = 0.55f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${liveMyGuild.name} [${liveMyGuild.tag}]", style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                                Text(bi(bn, "ক্ল্যান ওয়ার রেকর্ড", "Clan War Record"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                            }
                            Text(
                                "${liveMyGuild.wins}W-${liveMyGuild.losses}L • ${liveMyGuild.warPoints} PTS",
                                style = FZTabularStyle.copy(fontSize = 14.sp, color = MoltenGold, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            if (!existing?.inviteCode.isNullOrBlank()) {
                item {
                    FZCard(borderColor = LiveCyan.copy(alpha = 0.55f)) {
                        Text(bi(bn, "স্কোয়াড ইনভাইট কোড", "SQUAD INVITE CODE"), style = MaterialTheme.typography.labelSmall, color = LiveCyan)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(existing?.inviteCode.orEmpty(), style = FZTabularStyle.copy(fontSize = 24.sp, color = MoltenGold, letterSpacing = 2.sp))
                            IconButton(onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Squad Code", existing?.inviteCode.orEmpty()))
                                onShowToast(bi(bn, "স্কোয়াড কোড কপি হয়েছে!", "Squad code copied!"))
                            }) { Icon(Icons.Rounded.ContentCopy, s.copy, tint = LiveCyan) }
                        }
                    }
                }
            }
            item {
                FZCard(borderColor = EmeraldGreen.copy(alpha = 0.4f)) {
                    Text(bi(bn, "কোড দিয়ে স্কোয়াডে যুক্ত হন", "Join Squad by Invite Code"), style = MaterialTheme.typography.titleSmall, color = EmeraldGreen)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase().filter(Char::isLetterOrDigit).take(8) },
                            label = { Text(bi(bn, "৬ অক্ষরের কোড", "6-Char Code")) },
                            singleLine = true, colors = colors, modifier = Modifier.weight(1f)
                        )
                        FZGradientButton(
                            text = bi(bn, "যুক্ত হন", "JOIN"),
                            height = 48.dp,
                            enabled = !isBusy && joinCode.length >= 4,
                            onClick = { onJoinByCode(joinCode); joinCode = "" },
                            modifier = Modifier.width(88.dp)
                        )
                    }
                }
            }
            item {
                FZCard {
                    Text(bi(bn, "এক ট্যাপে স্কোয়াড রেজিস্ট্রেশনের জন্য রোস্টার সেভ করুন", "Saved Roster for 1-Tap Squad Registration"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi(bn, "স্কোয়াডের নাম", "Squad Name")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = tag, onValueChange = { tag = it.uppercase().take(8) }, label = { Text(bi(bn, "গিল্ড ট্যাগ (যেমন: FZ)", "Guild Tag (e.g. FZ)")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = m1, onValueChange = { m1 = it }, label = { Text(bi(bn, "টিমমেট 1 (IGN / UID)", "Teammate 1 (IGN / UID)")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = m2, onValueChange = { m2 = it }, label = { Text(bi(bn, "টিমমেট 2 (IGN / UID)", "Teammate 2 (IGN / UID)")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = m3, onValueChange = { m3 = it }, label = { Text(bi(bn, "টিমমেট 3 (IGN / UID)", "Teammate 3 (IGN / UID)")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    FZGradientButton(
                        text = if (isBusy) bi(bn, "সেভ হচ্ছে…", "SAVING…") else bi(bn, "স্কোয়াড রোস্টার সেভ করুন", "SAVE SQUAD ROSTER"),
                        enabled = !isBusy,
                        onClick = { onSaveGuild(name, tag, listOf(m1, m2, m3), existing?.id, existing?.inviteCode.orEmpty(), existing?.memberUids.orEmpty()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            // Clan Wars Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.SportsMma, null, tint = FlameOrange, modifier = Modifier.size(20.dp))
                        Text(bi(bn, "স্কোয়াড বনাম স্কোয়াড ওয়ার", "CLAN WARS"), style = MaterialTheme.typography.titleMedium, color = FlameOrange)
                    }
                    if (liveMyGuild != null && liveMyGuild.ownerId == currentUserId) {
                        OutlinedButton(
                            onClick = { showCreateWarDialog = true },
                            border = BorderStroke(1.dp, MoltenGold)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(bn, "ওয়ার পোস্ট", "Post War"), color = MoltenGold, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (clanWars.isEmpty()) {
                item {
                    EmptyStateView(
                        bi(bn, "এখনো কোনো ক্ল্যান ওয়ার নেই", "No Clan Wars Posted Yet"),
                        bi(bn, "স্কোয়াড ক্যাপ্টেনরা ৪v৪ ক্ল্যান ওয়ার চ্যালেঞ্জ পোস্ট করতে পারবেন।", "Squad captains can post 4v4 Clan War challenges here."),
                        icon = Icons.Rounded.SportsMma
                    )
                }
            } else {
                items(clanWars, key = { it.id }) { war ->
                    val statusColor = when (war.status) {
                        "OPEN" -> LiveCyan
                        "ACCEPTED" -> MoltenGold
                        "LIVE", "COMPLETED" -> EmeraldGreen
                        else -> AlertRed
                    }
                    val isMine = war.challengerOwnerUid == currentUserId
                    val canAccept = liveMyGuild != null && liveMyGuild.ownerId == currentUserId && war.status == "OPEN" && war.challengerGuildId != liveMyGuild.id
                    FZCard(borderColor = statusColor.copy(alpha = 0.5f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${war.challengerGuildName} [${war.challengerTag}] vs ${war.opponentGuildName.ifBlank { bi(bn, "খোলা স্লট", "OPEN") }}",
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Text(war.status, style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.Bold))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${war.title} • ${war.mode} • ${war.mapName} • ${war.stakePoints} PTS",
                            style = FZTabularStyle.copy(fontSize = 12.sp, color = MutedGray)
                        )
                        if (war.status == "LIVE" && war.roomId.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                bi(bn, "রুম আইডি: ${war.roomId} • পাস: ${war.roomPassword}", "Room ID: ${war.roomId} • Pass: ${war.roomPassword}"),
                                style = FZTabularStyle.copy(fontSize = 13.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                            )
                        }
                        if (war.status == "COMPLETED" && war.winnerGuildName.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                bi(bn, "বিজয়ী: ${war.winnerGuildName}", "Winner: ${war.winnerGuildName}"),
                                style = MaterialTheme.typography.labelMedium.copy(color = MoltenGold, fontWeight = FontWeight.Bold)
                            )
                        }
                        if (canAccept || (isMine && war.status == "OPEN")) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canAccept && liveMyGuild != null) {
                                    FZGradientButton(
                                        text = bi(bn, "চ্যালেঞ্জ গ্রহণ করুন", "ACCEPT WAR"),
                                        height = 40.dp,
                                        enabled = !isBusy,
                                        onClick = { onAcceptClanWar(war, liveMyGuild) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (isMine && war.status == "OPEN") {
                                    OutlinedButton(
                                        onClick = { onCancelClanWar(war) },
                                        border = BorderStroke(1.dp, AlertRed),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(bi(bn, "বাতিল", "Cancel"), color = AlertRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateWarDialog && liveMyGuild != null) {
        AlertDialog(
            onDismissRequest = { showCreateWarDialog = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "নতুন ক্ল্যান ওয়ার পোস্ট করুন", "Post New Clan War"), color = MoltenGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = warTitle, onValueChange = { warTitle = it }, label = { Text(bi(bn, "ওয়ারের শিরোনাম", "War Title")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CLASH_SQUAD", "BR_SQUAD", "CUSTOM").forEach { modeOpt ->
                            val sel = warMode == modeOpt
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) FlameOrange else SlateElevated,
                                border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                                modifier = Modifier.weight(1f).height(38.dp).clickable { warMode = modeOpt }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(modeOpt.replace("_", " "), fontSize = 9.sp, color = if (sel) CreamWhite else MutedGray, maxLines = 1)
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = warMap, onValueChange = { warMap = it }, label = { Text(bi(bn, "ম্যাপ", "Map")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = warStake, onValueChange = { warStake = it.filter(Char::isDigit).take(4) }, label = { Text(bi(bn, "স্টেক পয়েন্ট (PTS)", "Stake Points (PTS)")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "পোস্ট করুন", "POST WAR"),
                    height = 40.dp,
                    onClick = {
                        onCreateClanWar(
                            liveMyGuild,
                            warTitle.trim().ifBlank { "4v4 Clan War" },
                            warMode,
                            warMap.trim().ifBlank { "Bermuda" },
                            (warStake.toLongOrNull() ?: 50L).coerceIn(10L, 1000L)
                        )
                        showCreateWarDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateWarDialog = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }
}

@Composable
fun ReferEarnScreen(
    profile: UserProfile?,
    settings: AppSettings,
    referrals: List<ReferralRecord> = emptyList(),
    onShowToast: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val code = profile?.referralCode.orEmpty().ifBlank { "—" }
    val verifiedCount = referrals.count { it.status == "CREDITED" || it.status == "VERIFIED" }
    val totalBonus = referrals.sumOf { if (it.status == "CREDITED") it.bonusAmount else 0L }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.US) }

    SubScreenScaffold(s.referEarn, onBack, onToggleLanguage) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FZCard(borderColor = MoltenGold.copy(alpha = 0.5f)) {
                    Text(bi(bn, "প্রতি বন্ধুর জন্য ৳${settings.referralBonus} আয় করুন", "EARN ৳${settings.referralBonus} PER FRIEND"), style = MaterialTheme.typography.headlineMedium, color = MoltenGold)
                    Text(
                        bi(bn, "আপনার স্কোয়াডের সাথে কোড শেয়ার করুন। ভেরিফায়েড সাইন-আপে বোনাস ব্যালেন্স পাবেন।", "Share your unique code with your Free Fire squad. Verified sign-ups unlock Bonus Balance."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, FlameOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(code, style = FZTabularStyle.copy(fontSize = 24.sp, color = CreamWhite, letterSpacing = 2.sp))
                            IconButton(onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Referral", code))
                                onShowToast(bi(bn, "রেফারেল কোড কপি হয়েছে!", "Referral code copied!"))
                            }) { Icon(Icons.Rounded.ContentCopy, s.copy, tint = FlameOrange) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    FZGradientButton(
                        text = bi(bn, "ইনভাইট লিংক শেয়ার করুন", "SHARE INVITE LINK"),
                        leadingIcon = Icons.Rounded.Share,
                        onClick = {
                            val msg = bi(
                                bn,
                                "FZ Esports-এ জয়েন করুন এবং প্রতিদিনের Free Fire রুমে আসল টাকা জিতুন! আমার রেফারেল কোড: $code",
                                "Join FZ Esports and win real BDT in daily Free Fire rooms! Use my referral code: $code"
                            )
                            val i = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            context.startActivity(Intent.createChooser(i, bi(bn, "FZ Esports শেয়ার করুন", "Share FZ Esports")))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RefStatBox(bi(bn, "আমন্ত্রিত", "Invited"), referrals.size.toString(), LiveCyan, Modifier.weight(1f))
                    RefStatBox(bi(bn, "ভেরিফায়েড", "Verified"), verifiedCount.toString(), MoltenGold, Modifier.weight(1f))
                    RefStatBox(bi(bn, "মোট বোনাস", "Bonus"), "৳$totalBonus", EmeraldGreen, Modifier.weight(1f))
                }
            }
            item {
                Text(bi(bn, "রেফারেল ট্র্যাকিং ইতিহাস", "REFERRAL TRACKING HISTORY"), style = MaterialTheme.typography.titleSmall, color = LiveCyan)
            }
            if (referrals.isEmpty()) {
                item {
                    EmptyStateView(
                        bi(bn, "এখনো কোনো রেফারেল নেই", "No Referrals Tracked Yet"),
                        bi(bn, "আপনার কোড ব্যবহার করে বন্ধুরা সাইন-আপ করলে এখানে তালিকা দেখাবে।", "Friends who bind their Free Fire ID with your code will appear here.")
                    )
                }
            } else {
                items(referrals, key = { it.id }) { r ->
                    val stColor = when (r.status) {
                        "CREDITED" -> EmeraldGreen
                        "VERIFIED" -> LiveCyan
                        else -> MoltenGold
                    }
                    FZCard(borderColor = stColor.copy(alpha = 0.4f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.invitedIgn.ifBlank { bi(bn, "প্লেয়ার", "Player") }, style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                                Text(
                                    "${r.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "—"} • ${r.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = stColor
                                )
                            }
                            Text(
                                if (r.bonusAmount > 0L) "+৳${r.bonusAmount}" else bi(bn, "পেন্ডিং", "Pending"),
                                style = FZTabularStyle.copy(fontSize = 15.sp, color = stColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RefStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = FZTabularStyle.copy(fontSize = 18.sp, color = color, fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1)
        }
    }
}

@Composable
fun SupportRulesScreen(
    tickets: List<Ticket>,
    settings: AppSettings,
    isBusy: Boolean,
    onSubmitTicket: (String, String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlameOrange, unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated, unfocusedContainerColor = SlateElevated
    )
    SubScreenScaffold(s.supportRules, onBack, onToggleLanguage) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                if (settings.whatsappUrl.isNotBlank() || settings.telegramUrl.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (settings.whatsappUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.whatsappUrl))) } catch (_: Exception) {}
                                },
                                border = BorderStroke(1.dp, EmeraldGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text(bi(bn, "হোয়াটসঅ্যাপ", "WhatsApp"), color = EmeraldGreen) }
                        }
                        if (settings.telegramUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.telegramUrl))) } catch (_: Exception) {}
                                },
                                border = BorderStroke(1.dp, LiveCyan),
                                modifier = Modifier.weight(1f)
                            ) { Text(bi(bn, "টেলিগ্রাম", "Telegram"), color = LiveCyan) }
                        }
                    }
                }
            }
            item {
                FZCard {
                    Text(bi(bn, "সাপোর্ট টিকিট খুলুন", "Open a Support Ticket"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(bi(bn, "বিষয়", "Subject")) }, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text(bi(bn, "বার্তা", "Message")) }, minLines = 3, colors = colors, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    FZGradientButton(
                        text = if (isBusy) bi(bn, "পাঠানো হচ্ছে…", "SENDING…") else bi(bn, "টিকিট জমা দিন", "SUBMIT TICKET"),
                        enabled = !isBusy,
                        onClick = { onSubmitTicket(subject, message); subject = ""; message = "" },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (tickets.isEmpty()) {
                item {
                    EmptyStateView(
                        bi(bn, "এখনো কোনো সাপোর্ট টিকিট নেই", "No support tickets yet"),
                        bi(bn, "পেমেন্ট বা রুম সংক্রান্ত সহায়তার জন্য উপরে টিকিট খুলুন।", "Open a ticket above for payment or room assistance.")
                    )
                }
            } else {
                itemsIndexed(tickets) { _, t ->
                    FZCard {
                        Text("${t.subject} • ${localizedTicketStatus(t.status, bn)}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                        Text(t.message, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                        if (t.reply.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("${bi(bn, "অ্যাডমিন উত্তর", "Admin Reply")}: ${t.reply}", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    profile: UserProfile? = null,
    isBusy: Boolean = false,
    onSaveProfile: (ign: String, ffUid: String, phone: String, bkash: String, nagad: String) -> Unit = { _, _, _, _, _ -> },
    onShowToast: (String) -> Unit = {},
    onSetBangla: (Boolean) -> Unit,
    onSetLiteAnim: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetSfxMode: (SfxMode) -> Unit = {},
    onSetThemeId: (AppThemeId) -> Unit = {},
    onSetNotif: (Boolean) -> Unit,
    onSetAutoUpdateCheck: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    isCheckingUpdate: Boolean = false,
    updateCheckMessage: String? = null,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current

    var ign by remember(profile?.ign) { mutableStateOf(profile?.ign.orEmpty()) }
    var ffUid by remember(profile?.ffUid) { mutableStateOf(profile?.ffUid.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
    var bkash by remember(profile?.bkashNumber) { mutableStateOf(profile?.bkashNumber.orEmpty()) }
    var nagad by remember(profile?.nagadNumber) { mutableStateOf(profile?.nagadNumber.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val cleanIgn = ign.trim()
    val cleanUid = ffUid.trim()
    val cleanPhone = phone.trim()
    val cleanBkash = bkash.trim()
    val cleanNagad = nagad.trim()

    val hasChanges = profile != null && (
        cleanIgn != profile.ign.trim() ||
            cleanUid != profile.ffUid.trim() ||
            cleanPhone != profile.phone.trim() ||
            cleanBkash != profile.bkashNumber.trim() ||
            cleanNagad != profile.nagadNumber.trim()
        )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlameOrange,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated,
        focusedLabelColor = FlameOrange,
        unfocusedLabelColor = MutedGray
    )
    val bkashColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BkashPink,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated,
        focusedLabelColor = BkashPink,
        unfocusedLabelColor = MutedGray
    )
    val nagadColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NagadOrange,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated,
        focusedLabelColor = NagadOrange,
        unfocusedLabelColor = MutedGray
    )

    SubScreenScaffold(s.settings, onBack, onSetBangla) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (profile != null) {
                item {
                    FZCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FlameOrange.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = FlameOrange,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        bi(bn, "প্রোফাইল ও পেমেন্ট নম্বর", "Profile & Payment Numbers"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamWhite
                                    )
                                    Text(
                                        bi(bn, "নাম, UID, ফোন ও বিকাশ/নগদ পরিবর্তন করুন", "Update IGN, UID, phone & bKash/Nagad"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedGray
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasChanges) FlameOrange.copy(alpha = 0.18f) else EmeraldGreen.copy(alpha = 0.16f),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasChanges) FlameOrange.copy(alpha = 0.5f) else EmeraldGreen.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = if (hasChanges) bi(bn, "অসংরক্ষিত", "UNSAVED") else bi(bn, "সংরক্ষিত", "SAVED"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasChanges) FlameOrange else EmeraldGreen
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Free Fire IGN / Display Name
                        OutlinedTextField(
                            value = ign,
                            onValueChange = {
                                ign = it.take(30)
                                validationError = null
                            },
                            label = { Text(bi(bn, "গেম নাম (IGN) *", "Game Name (IGN) *")) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = FlameOrange) },
                            supportingText = {
                                Text(
                                    String.format(Locale.US, "%d/30", ign.length),
                                    color = MutedGray,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_ign_input")
                        )

                        Spacer(Modifier.height(6.dp))

                        // Free Fire UID
                        OutlinedTextField(
                            value = ffUid,
                            onValueChange = {
                                ffUid = it.filter(Char::isDigit).take(15)
                                validationError = null
                            },
                            label = { Text(bi(bn, "Free Fire UID (5–15 সংখ্যা) *", "Free Fire UID (5–15 digits) *")) },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = LiveCyan) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_uid_input")
                        )

                        Spacer(Modifier.height(10.dp))

                        // Mobile Phone Number
                        OutlinedTextField(
                            value = phone,
                            onValueChange = {
                                phone = it.filter { c -> c.isDigit() || c == '+' }.take(15)
                                validationError = null
                            },
                            label = { Text(bi(bn, "মোবাইল নম্বর *", "Mobile Phone Number *")) },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = EmeraldGreen) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_phone_input")
                        )

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = SlateBorder)
                        Spacer(Modifier.height(12.dp))

                        // Private Payment Accounts section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MoltenGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                bi(bn, "পেমেন্ট অ্যাকাউন্ট (বিকাশ / নগদ)", "PAYMENT ACCOUNTS (bKash / Nagad)"),
                                style = MaterialTheme.typography.labelLarge.copy(color = CreamWhite),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = bi(bn, "প্রাইভেট", "Private"),
                                tint = MutedGray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            bi(
                                bn,
                                "শুধুমাত্র আপনি ও অ্যাডমিন দেখতে পারবেন। ডিপোজিট ও উইথড্রতে অটো-ফিল হবে।",
                                "Private — only you and Admin can see these. Auto-fills Deposit & Withdraw."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )

                        Spacer(Modifier.height(10.dp))

                        // bKash Number
                        OutlinedTextField(
                            value = bkash,
                            onValueChange = {
                                bkash = it.filter { c -> c.isDigit() || c == '+' }.take(15)
                                validationError = null
                            },
                            label = { Text(bi(bn, "বিকাশ নম্বর (ঐচ্ছিক)", "bKash Number (Optional)")) },
                            placeholder = { Text("01XXXXXXXXX", color = MutedGray.copy(alpha = 0.6f)) },
                            leadingIcon = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BkashPink.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, BkashPink.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        "BK",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BkashPink
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = bkashColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_bkash_input")
                        )

                        // Quick copy phone chip for bKash
                        if (cleanPhone.isNotBlank() && cleanBkash != cleanPhone) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        bkash = cleanPhone
                                        validationError = null
                                    },
                                    modifier = Modifier.testTag("settings_bkash_same_phone")
                                ) {
                                    Text(
                                        bi(bn, "ফোন নম্বর বিকাশে ব্যবহার করুন", "Use phone number for bKash"),
                                        color = BkashPink,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(10.dp))
                        }

                        // Nagad Number
                        OutlinedTextField(
                            value = nagad,
                            onValueChange = {
                                nagad = it.filter { c -> c.isDigit() || c == '+' }.take(15)
                                validationError = null
                            },
                            label = { Text(bi(bn, "নগদ নম্বর (ঐচ্ছিক)", "Nagad Number (Optional)")) },
                            placeholder = { Text("01XXXXXXXXX", color = MutedGray.copy(alpha = 0.6f)) },
                            leadingIcon = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NagadOrange.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NagadOrange.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        "NG",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NagadOrange
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = nagadColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_nagad_input")
                        )

                        // Quick copy phone chip for Nagad
                        if (cleanPhone.isNotBlank() && cleanNagad != cleanPhone) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        nagad = cleanPhone
                                        validationError = null
                                    },
                                    modifier = Modifier.testTag("settings_nagad_same_phone")
                                ) {
                                    Text(
                                        bi(bn, "ফোন নম্বর নগদে ব্যবহার করুন", "Use phone number for Nagad"),
                                        color = NagadOrange,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(6.dp))
                        }

                        if (!validationError.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                validationError.orEmpty(),
                                color = AlertRed,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        FZGradientButton(
                            text = when {
                                isBusy -> bi(bn, "সংরক্ষণ হচ্ছে…", "SAVING…")
                                !hasChanges -> bi(bn, "সব তথ্য সংরক্ষিত", "ALL CHANGES SAVED")
                                else -> bi(bn, "পরিবর্তন সংরক্ষণ করুন", "SAVE PROFILE CHANGES")
                            },
                            enabled = hasChanges && !isBusy,
                            onClick = {
                                val phoneRegex = Regex("^\\+?\\d{10,15}$")
                                val err = when {
                                    cleanIgn.length !in 2..30 ->
                                        bi(bn, "গেম নাম (IGN) 2–30 অক্ষরের মধ্যে হতে হবে।", "Game Name (IGN) must be 2–30 characters.")
                                    !cleanUid.matches(Regex("^\\d{5,15}$")) ->
                                        bi(bn, "সঠিক Free Fire UID দিন (5–15 সংখ্যা)।", "Enter a valid Free Fire UID (5–15 digits).")
                                    !cleanPhone.matches(phoneRegex) ->
                                        bi(bn, "সঠিক মোবাইল নম্বর দিন (10–15 সংখ্যা)।", "Enter a valid mobile number (10–15 digits).")
                                    cleanBkash.isNotEmpty() && !cleanBkash.matches(phoneRegex) ->
                                        bi(bn, "সঠিক বিকাশ নম্বর দিন (10–15 সংখ্যা)।", "Enter a valid bKash number (10–15 digits).")
                                    cleanNagad.isNotEmpty() && !cleanNagad.matches(phoneRegex) ->
                                        bi(bn, "সঠিক নগদ নম্বর দিন (10–15 সংখ্যা)।", "Enter a valid Nagad number (10–15 digits).")
                                    else -> null
                                }
                                if (err != null) {
                                    validationError = err
                                    onShowToast(err)
                                } else {
                                    validationError = null
                                    onSaveProfile(cleanIgn, cleanUid, cleanPhone, cleanBkash, cleanNagad)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "settings_save_profile_button"
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            bi(
                                bn,
                                "টিপস: লিডারবোর্ড ও পুরস্কার যাচাইয়ের জন্য আপনার IGN ও UID হুবহু Free Fire গেমের সাথে মিলিয়ে রাখুন।",
                                "Tip: Keep your IGN and UID matching Free Fire exactly for leaderboard sync & prize verification."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(2.dp))
                Text(
                    bi(bn, "অ্যাপ পছন্দসমূহ", "APP PREFERENCES"),
                    style = MaterialTheme.typography.labelLarge.copy(color = FZTheme.palette.textMuted),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                ThemePickerCard(
                    selectedTheme = AppThemeId.from(prefs.themeId),
                    bn = bn,
                    onSelect = { chosen ->
                        onSetThemeId(chosen)
                        FXAudioEngine.play(context, SfxType.UI_TAP)
                    }
                )
            }

            item {
                SettingToggleRow(
                    bi(bn, "বাংলা ভাষা (BN)", "Bangla Language (বাংলা)"),
                    bi(bn, "সাথে সাথে পুরো অ্যাপ বাংলা বা ইংরেজিতে বদলান", "Switch UI & Hind Siliguri typography instantly"),
                    prefs.isBangla,
                    onSetBangla
                )
            }
            item {
                SettingToggleRow(
                    s.liteAnimations,
                    bi(bn, "কম দামের ফোনের জন্য ভারী অ্যানিমেশন বন্ধ করুন", "Disable particles & heavy effects for budget phones"),
                    prefs.liteAnimations,
                    onSetLiteAnim
                )
            }
            item {
                SettingToggleRow(
                    bi(bn, "সাউন্ড ও হ্যাপটিকস", "Sound & Haptics"),
                    bi(bn, "ম্যাচ জয়েন ও সেলিব্রেশন ফিডব্যাক", "Match join & celebration feedback"),
                    prefs.soundEnabled,
                    onSetSound
                )
            }
            item {
                val activeMode = SfxMode.from(prefs.sfxMode)
                FZCard(borderColor = LiveCyan.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                bi(bn, "ট্যাকটিক্যাল গান ও ইস্পোর্টস SFX", "Tactical Gun & Esports SFX"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamWhite
                            )
                            Text(
                                bi(bn, "রিয়েল-টাইম সিন্থেসাইজড সাউন্ড ও ভাইব্রেশন (০ এমবি ব্লোট)", "Zero-bloat synthesized audio & haptics"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            SfxMode.OFF to bi(bn, "বন্ধ", "OFF"),
                            SfxMode.SUBTLE to bi(bn, "হালকা", "SUBTLE"),
                            SfxMode.FULL to bi(bn, "সম্পূর্ণ", "FULL")
                        ).forEach { (mode, label) ->
                            val selected = activeMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) LiveCyan.copy(alpha = 0.22f) else SlateElevated,
                                border = BorderStroke(1.dp, if (selected) LiveCyan else SlateBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSetSfxMode(mode)
                                        if (mode != SfxMode.OFF) {
                                            FXAudioEngine.play(context, SfxType.RELOAD_LOCK, forcePreview = true)
                                        }
                                    }
                                    .testTag("sfx_mode_${mode.key.lowercase(Locale.US)}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) LiveCyan else MutedGray,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        bi(bn, "সাউন্ড প্রিভিউ (ট্যাপ করে শুনুন)", "PREVIEW SOUNDBOARD"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MoltenGold
                    )
                    Spacer(Modifier.height(6.dp))
                    val previews = listOf(
                        SfxType.GUN_SHOT to bi(bn, "গান", "Gun"),
                        SfxType.RELOAD_LOCK to bi(bn, "রিলোড", "Reload"),
                        SfxType.HITMARKER to bi(bn, "হিট", "Hit"),
                        SfxType.COIN_CHIME to bi(bn, "কয়েন", "Coin"),
                        SfxType.BOOYAH_FANFARE to bi(bn, "বয়্যাহ", "Booyah")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(previews) { (type, lbl) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SlateElevated,
                                border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { FXAudioEngine.play(context, type, forcePreview = true) }
                                    .testTag("sfx_preview_${type.name.lowercase(Locale.US)}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = CreamWhite,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                SettingToggleRow(
                    bi(bn, "ম্যাচ অ্যালার্ট", "Match Alerts"),
                    bi(bn, "রুম আইডি ও পে-আউটের ইন-অ্যাপ রিমাইন্ডার", "In-app reminders for Room IDs & payouts"),
                    prefs.notificationsEnabled,
                    onSetNotif
                )
            }
            item {
                val p = FZTheme.palette
                val lastCheckText = remember(prefs.lastUpdateCheckMillis, bn) {
                    if (prefs.lastUpdateCheckMillis <= 0L) {
                        bi(bn, "এখনো চেক করা হয়নি", "Not checked yet")
                    } else {
                        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
                        bi(bn, "সর্বশেষ চেক: ${fmt.format(Date(prefs.lastUpdateCheckMillis))}", "Last checked: ${fmt.format(Date(prefs.lastUpdateCheckMillis))}")
                    }
                }
                FZCard(borderColor = LiveCyan.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LiveCyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    bi(bn, "অ্যাপ আপডেট ও APK", "App Update & APK"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.textPrimary
                                )
                                Text(
                                    "fzesports.apk • v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LiveCyan
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f))
                        ) {
                            Text(
                                bi(bn, "অটো", "AUTO"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = EmeraldGreen,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                bi(bn, "অটো আপডেট চেক", "Auto-Check on Launch"),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = p.textPrimary
                            )
                            Text(lastCheckText, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                        Switch(
                            checked = prefs.autoUpdateCheck,
                            onCheckedChange = onSetAutoUpdateCheck,
                            colors = SwitchDefaults.colors(checkedTrackColor = LiveCyan),
                            modifier = Modifier.testTag("settings_auto_update_switch")
                        )
                    }
                    if (!updateCheckMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            updateCheckMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveCyan
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdate,
                        border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_check_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                color = LiveCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(bi(bn, "চেক করা হচ্ছে...", "Checking for updates..."), color = LiveCyan)
                        } else {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(bi(bn, "নতুন আপডেট চেক করুন", "Check for Updates"), color = LiveCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(15.dp))
                        Text(
                            bi(
                                bn,
                                "ইনস্টলের সময় Play Protect দেখালে \"Install anyway\" চাপুন — অফিশিয়াল SHA-256 যাচাইকৃত APK।",
                                "If Play Protect prompts on direct update, tap \"Install anyway\" — official verified APK."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePickerCard(
    selectedTheme: AppThemeId,
    bn: Boolean,
    onSelect: (AppThemeId) -> Unit
) {
    val activePalette = FZTheme.palette
    FZCard(borderColor = activePalette.primary.copy(alpha = 0.45f)) {
        Text(
            bi(bn, "অ্যাপ থিম", "App Theme"),
            style = MaterialTheme.typography.titleMedium,
            color = activePalette.textPrimary
        )
        Text(
            bi(bn, "আপনার পছন্দের ইস্পোর্টস রঙ ও গ্লো বেছে নিন", "Switch between fiery orange and razor crimson arenas"),
            style = MaterialTheme.typography.bodySmall,
            color = activePalette.textMuted
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppThemeId.entries.forEach { option ->
                val optionPalette = paletteFor(option)
                val selected = selectedTheme == option
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = optionPalette.obsidian,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) optionPalette.primary else optionPalette.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(option) }
                        .testTag("theme_option_${option.key.lowercase(Locale.US)}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        // Mini live theme preview swatch
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(optionPalette.surface)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 22.dp, height = 8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(optionPalette.primary)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 12.dp, height = 8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(optionPalette.secondary)
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = bi(bn, "নির্বাচিত", "Selected"),
                                        tint = optionPalette.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = option.label(bn),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = optionPalette.textPrimary,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = option.desc(bn),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = optionPalette.textMuted,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = FZTheme.palette
    FZCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = CreamWhite, checkedTrackColor = palette.primary)
            )
        }
    }
}
