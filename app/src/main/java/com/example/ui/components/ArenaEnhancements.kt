package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BracketSlot
import com.example.data.LeaderboardEntry
import com.example.data.LocalAppStrings
import com.example.data.Tournament
import com.example.data.bi
import com.example.data.computePlayerBadges
import com.example.data.localizedCategoryLabel
import com.example.data.localizedMapName
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OfflineStatusBanner(isOnline: Boolean, modifier: Modifier = Modifier) {
    val bn = LocalAppStrings.current.isBangla
    AnimatedVisibility(
        visible = !isOnline,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = Color(0xFF2E0D14),
            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("offline_status_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.WifiOff, null, tint = AlertRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    bi(bn, "অফলাইন • পুনরায় সংযোগের চেষ্টা চলছে…", "Offline • Reconnecting to FZ servers…"),
                    style = MaterialTheme.typography.labelSmall.copy(color = CreamWhite, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FZPullRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        content = content
    )
}

@Composable
fun PlayerStatsModal(
    entry: LeaderboardEntry,
    rank: Int?,
    onDismiss: () -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    val badges = computePlayerBadges(entry)
    val unlockedCount = badges.count { it.unlocked }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(FlameOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = MoltenGold, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.ign, style = MaterialTheme.typography.titleLarge, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "UID ${entry.ffUid.ifBlank { "—" }}${if (rank != null) " • Rank #$rank" else ""}",
                        style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, bi(bn, "বন্ধ করুন", "Close"), tint = MutedGray)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SlateElevated).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatCell(bi(bn, "ম্যাচ", "Matches"), entry.matchesPlayed.toString(), LiveCyan)
                    StatCell(bi(bn, "কিল", "Kills"), entry.kills.toString(), FlameOrange)
                    StatCell(bi(bn, "বয়্যাহ", "Wins"), entry.booyahs.toString(), MoltenGold)
                    StatCell(bi(bn, "আয়", "Earned"), "৳${entry.earnings}", EmeraldGreen)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SlateElevated).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatCell(bi(bn, "উইন রেট", "Win Rate"), "${entry.winRatePercent}%", EmeraldGreen)
                    StatCell("K/D", String.format(Locale.US, "%.2f", entry.kdRatio), LiveCyan)
                    StatCell(bi(bn, "সিজন", "Season"), "${entry.seasonPoints} PTS", MoltenGold)
                }

                Text(
                    bi(bn, "ট্যাকটিক্যাল ব্যাজ ($unlockedCount/${badges.size})", "TACTICAL BADGES ($unlockedCount/${badges.size})"),
                    style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold)
                )
                badges.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (badge.unlocked) EmeraldGreen.copy(alpha = 0.14f) else Obsidian,
                                border = BorderStroke(1.dp, if (badge.unlocked) EmeraldGreen.copy(alpha = 0.6f) else SlateBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (badge.unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                            null,
                                            tint = if (badge.unlocked) EmeraldGreen else MutedGray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (bn) badge.labelBn else badge.labelEn,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (badge.unlocked) CreamWhite else MutedGray,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        if (bn) badge.descBn else badge.descEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = MutedGray),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(bn, "ঠিক আছে", "Close"), color = FlameOrange)
            }
        }
    )
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = FZTabularStyle.copy(fontSize = 14.sp, color = color, fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = MutedGray))
    }
}

@Composable
fun HostAnnouncementPin(
    message: String,
    bn: Boolean,
    modifier: Modifier = Modifier
) {
    if (message.isBlank()) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MoltenGold.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Campaign, null, tint = MoltenGold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    bi(bn, "লাইভ হোস্ট ঘোষণা", "LIVE HOST ANNOUNCEMENT"),
                    style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold)
                )
                Text(message, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
            }
        }
    }
}

@Composable
fun MatchPhaseTimeline(tournament: Tournament, bn: Boolean) {
    val steps = listOf(
        Triple(bi(bn, "তৈরি", "Created"), true, MutedGray),
        Triple(bi(bn, "রেজি ওপেন", "Reg Open"), tournament.status != "DRAFT", FlameOrange),
        Triple(bi(bn, "রুম রিলিজ", "Room Live"), tournament.roomReleased, LiveCyan),
        Triple(bi(bn, "লাইভ ম্যাচ", "In Match"), tournament.status in listOf("LIVE", "RESULT"), LiveCyan),
        Triple(bi(bn, "ফলাফল ও পে", "Results"), tournament.status == "RESULT", EmeraldGreen)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            steps.forEach { (label, active, color) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        null,
                        tint = if (active) color else SlateBorder,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            color = if (active) CreamWhite else MutedGray,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (tournament.timelineEvents.isNotEmpty()) {
            val fmt = SimpleDateFormat("hh:mm a", Locale.US)
            tournament.timelineEvents.takeLast(5).reversed().forEach { ev ->
                val label = ev["label"]?.toString().orEmpty()
                val msg = ev["message"]?.toString().orEmpty()
                val at = (ev["atMillis"] as? Number)?.toLong() ?: 0L
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.Bold))
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                        }
                        if (at > 0L) {
                            Text(fmt.format(Date(at)), style = FZTabularStyle.copy(fontSize = 10.sp, color = MutedGray))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BracketRoundView(slots: List<BracketSlot>, bn: Boolean) {
    if (slots.isEmpty()) {
        EmptyStateView(
            bi(bn, "ব্র্যাকেট এখনো প্রকাশিত হয়নি", "Bracket Not Published Yet"),
            bi(bn, "হোস্ট বা অ্যাডমিন ম্যাচআপ যোগ করলেই এখানে রাউন্ড অনুযায়ী ব্র্যাকেট দেখাবে।", "Once Admin or Host adds matchups, the round-by-round bracket appears here."),
            icon = Icons.Rounded.AccountTree
        )
        return
    }
    val grouped = slots.groupBy { it.roundNumber }.toSortedMap()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        grouped.forEach { (round, roundSlots) ->
            val label = roundSlots.firstOrNull()?.roundLabel.orEmpty().ifBlank { "Round $round" }
            Text(label.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.Bold))
            roundSlots.forEach { slot ->
                val stColor = when (slot.status) {
                    "DONE" -> EmeraldGreen
                    "LIVE" -> FlameOrange
                    else -> MutedGray
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, stColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(slot.teamA, style = MaterialTheme.typography.titleSmall.copy(color = if (slot.winner == slot.teamA && slot.teamA.isNotBlank()) EmeraldGreen else CreamWhite))
                            Text(slot.scoreA.toString(), style = FZTabularStyle.copy(fontSize = 15.sp, color = MoltenGold))
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SlateBorder))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(slot.teamB, style = MaterialTheme.typography.titleSmall.copy(color = if (slot.winner == slot.teamB && slot.teamB.isNotBlank()) EmeraldGreen else CreamWhite))
                            Text(slot.scoreB.toString(), style = FZTabularStyle.copy(fontSize = 15.sp, color = MoltenGold))
                        }
                        if (slot.winner.isNotBlank()) {
                            Text(
                                "${bi(bn, "বিজয়ী", "Winner")}: ${slot.winner}",
                                style = MaterialTheme.typography.labelSmall.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchScheduleDialog(
    tournaments: List<Tournament>,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (Tournament, Boolean) -> Unit,
    onOpenMatch: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    val dayFmt = SimpleDateFormat("EEE, dd MMM", Locale.US)
    val timeFmt = SimpleDateFormat("hh:mm a", Locale.US)
    val active = tournaments.filter { !it.isAutoArchived && !it.isDraft }.sortedBy { it.startTimeMillis }
    val grouped = active.groupBy { if (it.startTimeMillis > 0L) dayFmt.format(Date(it.startTimeMillis)) else bi(bn, "শীঘ্রই", "Soon") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, null, tint = LiveCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(bi(bn, "ম্যাচ শিডিউল", "Match Schedule"), color = CreamWhite, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, bi(bn, "বন্ধ করুন", "Close"), tint = MutedGray)
                }
            }
        },
        text = {
            if (active.isEmpty()) {
                Text(bi(bn, "কোনো আসন্ন ম্যাচ নেই।", "No upcoming matches scheduled yet."), color = MutedGray)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    grouped.forEach { (dayLabel, dayMatches) ->
                        item {
                            Text(dayLabel, style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold))
                        }
                        items(dayMatches, key = { it.id }) { m ->
                            val saved = m.id in bookmarkedIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SlateElevated,
                                border = BorderStroke(1.dp, if (saved) FlameOrange.copy(alpha = 0.6f) else SlateBorder),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onDismiss()
                                    onOpenMatch(m.id)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "#${m.matchCode} • ${m.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(color = CreamWhite),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${timeFmt.format(Date(m.startTimeMillis))} • ${localizedCategoryLabel(m.parsedCategory, bn)} • ${localizedMapName(m.mapName, bn)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedGray
                                        )
                                    }
                                    IconButton(onClick = { onToggleBookmark(m, !saved) }) {
                                        Icon(
                                            if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            bi(bn, "রিমাইন্ডার", "Bookmark"),
                                            tint = if (saved) FlameOrange else MutedGray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(bn, "ঠিক আছে", "Done"), color = LiveCyan)
            }
        }
    )
}
