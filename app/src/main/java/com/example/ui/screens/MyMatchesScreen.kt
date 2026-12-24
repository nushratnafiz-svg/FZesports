package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.bi
import com.example.data.localizedMapName
import com.example.data.localizedRegStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.FZPullRefreshBox
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmberRed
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

private enum class MyMatchFilter { UPCOMING, LIVE, WAITLIST, COMPLETED, REFUNDED, ARCHIVED }

@Composable
fun MyMatchesScreen(
    registrations: List<Registration>,
    tournaments: List<Tournament>,
    onOpenMatch: (String) -> Unit,
    onRematchCategory: (MatchCategory) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onToggleLanguage: (Boolean) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    var filter by remember { mutableStateOf(MyMatchFilter.UPCOMING) }
    var shareCardReg by remember { mutableStateOf<Registration?>(null) }

    val tourMap = remember(tournaments) { tournaments.associateBy { it.id } }

    val filtered = remember(registrations, tourMap, filter) {
        registrations.filter { reg ->
            val t = tourMap[reg.tournamentId]
            val archived = t?.isAutoArchived == true
            when (filter) {
                MyMatchFilter.UPCOMING -> !archived && reg.status in listOf("JOINED", "CHECKED_IN") && t?.status != "LIVE"
                MyMatchFilter.LIVE -> !archived && reg.status in listOf("JOINED", "CHECKED_IN") && t?.status == "LIVE"
                MyMatchFilter.WAITLIST -> !archived && reg.status == "WAITLIST"
                MyMatchFilter.COMPLETED -> !archived && reg.status == "COMPLETED"
                MyMatchFilter.REFUNDED -> !archived && reg.status in listOf("REFUNDED", "CANCELED")
                MyMatchFilter.ARCHIVED -> archived
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = s.navMatches,
                style = MaterialTheme.typography.headlineMedium,
                color = CreamWhite
            )
            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MyMatchFilter.entries) { f ->
                val selected = filter == f
                val label = when (f) {
                    MyMatchFilter.UPCOMING -> s.upcoming
                    MyMatchFilter.LIVE -> s.live
                    MyMatchFilter.WAITLIST -> s.waitlist
                    MyMatchFilter.COMPLETED -> s.completed
                    MyMatchFilter.REFUNDED -> s.refunded
                    MyMatchFilter.ARCHIVED -> bi(bn, "আর্কাইভ", "Archived")
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (selected) FlameOrange else SlateBorder),
                    modifier = Modifier.clickable { filter = f }
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) CreamWhite else MutedGray,
                            fontSize = 12.sp
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        FZPullRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                val filterLabel = when (filter) {
                    MyMatchFilter.UPCOMING -> s.upcoming
                    MyMatchFilter.LIVE -> s.live
                    MyMatchFilter.WAITLIST -> s.waitlist
                    MyMatchFilter.COMPLETED -> s.completed
                    MyMatchFilter.REFUNDED -> s.refunded
                    MyMatchFilter.ARCHIVED -> bi(bn, "আর্কাইভ", "Archived")
                }
                item {
                    EmptyStateView(
                        title = bi(bn, "এখনো কোনো $filterLabel ম্যাচ নেই", "No ${filter.name.lowercase()} matches yet"),
                        subtitle = if (filter == MyMatchFilter.ARCHIVED) {
                            bi(bn, "৭ দিনের পুরোনো সম্পন্ন ও বাতিল ম্যাচ স্বয়ংক্রিয়ভাবে এখানে চলে আসে।", "Matches completed or canceled over 7 days ago automatically archive here.")
                        } else {
                            bi(bn, "ম্যাচ টিকিট ও রুম আইডি পেতে হোম থেকে টুর্নামেন্টে জয়েন করুন।", "Join a tournament from Home to generate your Match Ticket and access Room IDs.")
                        },
                        icon = Icons.Rounded.SportsEsports
                    )
                }
            } else {
                items(filtered, key = { it.id }) { reg ->
                    val statusColor = when (reg.status) {
                        "CHECKED_IN" -> EmeraldGreen
                        "JOINED" -> LiveCyan
                        "WAITLIST" -> MoltenGold
                        "COMPLETED" -> MoltenGold
                        else -> AlertRed
                    }
                    FZCard(
                        onClick = { onOpenMatch(reg.tournamentId) },
                        borderColor = statusColor.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "#${reg.matchCode} • ${bi(bn, "স্লট", "Slot")} #${reg.slotNumber} • ${localizedMapName(reg.mapName, bn)}",
                                    style = FZTabularStyle.copy(fontSize = 11.5.sp, color = MutedGray)
                                )
                                Text(reg.tournamentTitle.ifBlank { bi(bn, "FZ টুর্নামেন্ট", "FZ Tournament") }, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    localizedRegStatus(reg.status, bn),
                                    style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (reg.status == "COMPLETED") {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SlateElevated)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                ScorecardCol(bi(bn, "র‍্যাংক", "RANK"), "#${reg.rank}", MoltenGold)
                                ScorecardCol(bi(bn, "কিল", "KILLS"), reg.kills.toString(), FlameOrange)
                                ScorecardCol(bi(bn, "পয়েন্ট", "PTS"), reg.totalPoints.toString(), LiveCyan)
                                ScorecardCol(bi(bn, "মোট", "TOTAL"), "৳${reg.totalWon}", EmeraldGreen)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { shareCardReg = reg },
                                    border = BorderStroke(1.dp, MoltenGold),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(bi(bn, "বয়্যাহ কার্ড", "Booyah Card"), color = MoltenGold, maxLines = 1)
                                }
                                FZGradientButton(
                                    text = bi(bn, "আবার খেলুন", "PLAY AGAIN"),
                                    leadingIcon = Icons.Rounded.Replay,
                                    height = 40.dp,
                                    onClick = { onRematchCategory(MatchCategory.from(reg.category)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${bi(bn, "সঠিক IGN", "Exact IGN")}: ${reg.ign} • ${bi(bn, "এন্ট্রি ফি", "Entry Paid")}: ${if (reg.entryPaid == 0L) s.free else "৳${reg.entryPaid}"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                    }
                }
            }
        }
        }
    }

    // Booyah Share-Card Generator Modal
    shareCardReg?.let { reg ->
        AlertDialog(
            onDismissRequest = { shareCardReg = null },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "বয়্যাহ শেয়ার কার্ড", "Booyah Share Card"), style = MaterialTheme.typography.titleLarge, color = CreamWhite) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2D1206), Color(0xFF141722))))
                        .padding(18.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        FZLogoBadge(size = 64.dp)
                        Spacer(Modifier.height(8.dp))
                        Text("FZ ESPORTS", style = MaterialTheme.typography.labelLarge.copy(color = FlameOrange, letterSpacing = 2.sp))
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = MoltenGold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (reg.rank == 1L) bi(bn, "বয়্যাহ!", "BOOYAH!") else bi(bn, "র‍্যাংক #${reg.rank}", "RANK #${reg.rank}"),
                                style = MaterialTheme.typography.headlineMedium.copy(color = MoltenGold)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(reg.ign, style = MaterialTheme.typography.titleLarge, color = CreamWhite)
                        Text(
                            "#${reg.matchCode} • ${reg.kills} ${s.kills} • ৳${reg.totalWon} ${s.won}",
                            style = FZTabularStyle.copy(fontSize = 15.sp, color = EmeraldGreen)
                        )
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "শেয়ার করুন", "SHARE NOW"),
                    height = 40.dp,
                    onClick = {
                        val txt = if (bn) {
                            "🔥 FZ Esports #${reg.matchCode}-এ ${if (reg.rank == 1L) "বয়্যাহ!" else "র‍্যাংক #${reg.rank}"}!\nপ্লেয়ার: ${reg.ign}\nকিল: ${reg.kills}\nজিতেছেন: ৳${reg.totalWon}"
                        } else {
                            "🔥 ${if (reg.rank == 1L) "BOOYAH!" else "Rank #${reg.rank}"} in FZ Esports #${reg.matchCode}!\nPlayer: ${reg.ign}\nKills: ${reg.kills}\nWon: ৳${reg.totalWon}"
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(intent, bi(bn, "বয়্যাহ কার্ড শেয়ার করুন", "Share Booyah Card")))
                        shareCardReg = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { shareCardReg = null }) { Text(s.close, color = MutedGray) }
            }
        )
    }
}

@Composable
private fun ScorecardCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray)
        Text(value, style = FZTabularStyle.copy(fontSize = 17.sp, color = color))
    }
}
