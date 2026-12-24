package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.Challenge
import com.example.data.LeaderboardEntry
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.MatchStatus
import com.example.data.PaymentProof
import com.example.data.Tournament
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.bi
import com.example.data.computeRankProgress
import com.example.data.localizedCategoryShortTag
import com.example.data.localizedMapName
import com.example.data.localizedTxMethod
import com.example.ui.components.AnimatedBalanceText
import com.example.ui.components.ChallengeCrestLogo
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.FZPullRefreshBox
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MapBannerArt
import com.example.ui.components.ModeEmblemBadge
import com.example.ui.components.TabularCountdown
import com.example.ui.components.TournamentCrestLogo
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.CyanLiveGradient
import com.example.ui.theme.EmberRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PromoSlide(val title: String, val subtitle: String, val tag: String, val accent: Color, val targetCat: MatchCategory)

@Composable
fun HomeScreen(
    profile: UserProfile?,
    wallet: Wallet?,
    tournaments: List<Tournament>,
    paymentProofs: List<PaymentProof>,
    challenges: List<Challenge> = emptyList(),
    leaderboard: List<LeaderboardEntry> = emptyList(),
    settings: AppSettings,
    unreadCount: Int,
    liteMode: Boolean,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWalletAdd: () -> Unit,
    onOpenCategory: (MatchCategory) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenRefer: () -> Unit,
    onOpenChallenges: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenSquad: () -> Unit = {},
    onOpenLuckyDraw: () -> Unit = {},
    onOpenChatHub: () -> Unit = {},
    luckySpendBdt: Long = 0L,
    luckyVouchersCount: Int = 0,
    chatUnreadCount: Int = 0,
    missionsClaimableCount: Int = 0,
    joinedMatchIds: Set<String> = emptySet(),
    bookmarkedIds: Set<String> = emptySet(),
    onToggleBookmark: (Tournament, Boolean) -> Unit = { _, _ -> },
    onOpenSchedule: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onToggleLanguage: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val palette = FZTheme.palette
    val rankInfo = remember(profile) { computeRankProgress(profile) }
    val rankColor = Color(rankInfo.current.colorHex)
    val activeTournaments = tournaments.filter { !it.isAutoArchived }
    val liveMatches = activeTournaments.filter { it.parsedStatus == MatchStatus.LIVE }
    val priorityIds = joinedMatchIds + bookmarkedIds
    val nextPriority = activeTournaments
        .filter { it.id in priorityIds && it.parsedStatus in listOf(MatchStatus.UPCOMING, MatchStatus.LIVE, MatchStatus.FULL, MatchStatus.WAITLIST) }
        .minByOrNull { it.startTimeMillis }
    val nextUpcoming = nextPriority ?: activeTournaments.filter { it.parsedStatus == MatchStatus.UPCOMING }.minByOrNull { it.startTimeMillis }
    val savedMatches = activeTournaments.filter { it.id in bookmarkedIds }.sortedBy { it.startTimeMillis }

    var quickFilter by remember { mutableStateOf("ALL") }
    val nowMs = System.currentTimeMillis()
    val filteredFeed = remember(activeTournaments, quickFilter, nowMs) {
        val upcomingOrLive = activeTournaments.filter {
            it.parsedStatus in listOf(MatchStatus.UPCOMING, MatchStatus.LIVE, MatchStatus.WAITLIST)
        }
        when (quickFilter) {
            "FREE" -> upcomingOrLive.filter { it.entryFee == 0L || it.parsedCategory == MatchCategory.FREE_GIVEAWAY }
            "SOLO" -> upcomingOrLive.filter { it.parsedCategory == MatchCategory.BR_SOLO || it.parsedCategory == MatchCategory.LONE_WOLF }
            "DUO" -> upcomingOrLive.filter { it.parsedCategory == MatchCategory.BR_DUO }
            "SQUAD" -> upcomingOrLive.filter { it.parsedCategory == MatchCategory.BR_SQUAD }
            "CLASH" -> upcomingOrLive.filter { it.parsedCategory == MatchCategory.CLASH_SQUAD }
            "FAST" -> upcomingOrLive.filter {
                val fillRatio = if (it.maxPlayers > 0L) it.joinedCount.toFloat() / it.maxPlayers.toFloat() else 0f
                val startsSoon = it.startTimeMillis - nowMs in 0L..1_800_000L
                fillRatio >= 0.7f || startsSoon
            }
            else -> upcomingOrLive
        }.sortedBy { it.startTimeMillis }
    }

    val promos = listOf(
        PromoSlide(
            bi(bn, "উইকএন্ড মেগা কাপ S4", "Weekend Mega Cup S4"),
            bi(bn, "৳10,000 প্রাইজ পুল • লাইভ কাস্ট", "৳10,000 Prize Pool • Live Cast"),
            bi(bn, "মেগা", "MEGA"),
            MoltenGold,
            MatchCategory.MEGA_CUP
        ),
        PromoSlide(
            bi(bn, "ডেইলি ফ্রি গিভঅ্যাওয়ে", "Daily Free Giveaway"),
            bi(bn, "কোনো এন্ট্রি ফি নেই • আসল টাকা জিতুন", "Zero Entry • Real BDT Prizes"),
            bi(bn, "ফ্রি", "FREE"),
            EmeraldGreen,
            MatchCategory.FREE_GIVEAWAY
        ),
        PromoSlide(
            bi(bn, "ক্ল্যাশ স্কোয়াড 4v4 রাশ", "Clash Squad 4v4 Rush"),
            bi(bn, "আনলিমিটেড গ্লু • দ্রুত পে-আউট", "Unlimited Gloo • Fast Payouts"),
            bi(bn, "লাইভ", "LIVE"),
            LiveCyan,
            MatchCategory.CLASH_SQUAD
        ),
        PromoSlide(
            bi(bn, "রেফার ও আয় ৳${settings.referralBonus}", "Refer & Earn ৳${settings.referralBonus}"),
            bi(bn, "আপনার Free Fire স্কোয়াডকে আমন্ত্রণ জানান", "Invite your Free Fire squad"),
            bi(bn, "বোনাস", "BONUS"),
            FlameOrange,
            MatchCategory.BR_SQUAD
        ),
    )
    val pagerState = rememberPagerState(pageCount = { promos.size })
    LaunchedEffect(liteMode) {
        if (!liteMode) {
            while (true) {
                delay(4200L)
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % promos.size)
            }
        }
    }

    FZPullRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
        // Top Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FZLogoBadge(size = 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "FZ ESPORTS",
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.8.sp),
                        color = CreamWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = s.searchTitle, tint = CreamWhite)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
                            Icon(Icons.Rounded.Notifications, contentDescription = s.notificationsTitle, tint = CreamWhite)
                        }
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(FZTheme.palette.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = unreadCount.coerceAtMost(9).toString(),
                                    style = FZTabularStyle.copy(fontSize = 9.sp, color = CreamWhite)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).clickable { onOpenMissions() }.testTag("home_rank_hud")) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (profile != null) bi(bn, "স্বাগতম, ${profile.ign}", "Welcome, ${profile.ign}") else s.brandSubtitle,
                                style = MaterialTheme.typography.titleSmall.copy(color = FZTheme.palette.primary, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = rankColor.copy(alpha = 0.18f),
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
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = rankColor, fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.92f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(SlateElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(rankInfo.progressToNext.coerceAtLeast(0.05f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(rankColor)
                                )
                            }
                            if ((profile?.dailyStreak ?: 0L) > 0L) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = FZTheme.palette.primary, modifier = Modifier.size(12.dp))
                                    Text("${profile?.dailyStreak ?: 0}d", style = FZTabularStyle.copy(fontSize = 10.sp, color = MoltenGold))
                                }
                            } else {
                                Text(
                                    "${rankInfo.xp} XP",
                                    style = FZTabularStyle.copy(fontSize = 10.sp, color = FZTheme.palette.textMuted),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    // Official Wallet Pill
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FZTheme.palette.surfaceElevated,
                        border = BorderStroke(1.dp, FZTheme.palette.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { onOpenWalletAdd() }
                            .testTag("home_wallet_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "৳${wallet?.totalBalance ?: 0L}",
                                style = FZTabularStyle.copy(fontSize = 14.sp, color = MoltenGold)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(FZTheme.palette.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = s.addMoney, tint = CreamWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Pinned Live Now Strip
        if (liveMatches.isNotEmpty()) {
            val liveMatch = liveMatches.first()
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CyanLiveGradient)
                        .clickable { onOpenMatch(liveMatch.id) }
                        .testTag("home_live_now_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LivePulseDot(color = LiveCyan, size = 7.dp, liteMode = liteMode)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.liveNow, style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.Bold))
                            Text(liveMatch.title, style = MaterialTheme.typography.titleSmall, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LiveCyan,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                Text(s.openRoom, style = MaterialTheme.typography.labelSmall.copy(color = Color.Black, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Compact Player Glance Strip (Next Match Countdown + 3 Animated Stat Pills)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .weight(1.45f)
                        .clickable { nextUpcoming?.let { onOpenMatch(it.id) } }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            if (nextPriority != null && nextPriority.id in joinedMatchIds) bi(bn, "আমার ম্যাচ • চ্যাট", "MY MATCH • CHAT") else s.nextMatch,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (nextPriority != null && nextPriority.id in joinedMatchIds) LiveCyan else FlameOrange,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (nextUpcoming != null) {
                            Text(nextUpcoming.matchCode, style = FZTabularStyle.copy(fontSize = 14.sp, color = CreamWhite), maxLines = 1)
                            TabularCountdown(nextUpcoming.startTimeMillis, color = MoltenGold, fontSize = 18f)
                        } else {
                            Text(bi(bn, "আসন্ন নেই", "No upcoming"), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                        }
                    }
                }
                GlanceStatPill(s.matches, (profile?.matchesPlayed ?: 0L).toString(), LiveCyan, Modifier.weight(0.85f))
                GlanceStatPill(s.kills, (profile?.totalKills ?: 0L).toString(), FlameOrange, Modifier.weight(0.85f))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.weight(1.0f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.won, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                        Spacer(Modifier.height(4.dp))
                        AnimatedBalanceText(profile?.totalWon ?: 0L, prefix = "৳", fontSize = 17f, color = EmeraldGreen)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // Tactical Quick-Command HUD Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(bi(bn, "মিশন", "Missions"), Icons.Rounded.MilitaryTech, MoltenGold) to Pair(onOpenMissions, missionsClaimableCount),
                    Triple(bi(bn, "চ্যালেঞ্জ", "1v1/4v4"), Icons.Rounded.FlashOn, FlameOrange) to Pair(onOpenChallenges, 0),
                    Triple(bi(bn, "র‍্যাংকিং", "Leaders"), Icons.Rounded.EmojiEvents, LiveCyan) to Pair(onOpenLeaderboard, 0),
                    Triple(bi(bn, "স্কোয়াড", "Squad"), Icons.Rounded.Groups, EmeraldGreen) to Pair(onOpenSquad, 0)
                ).forEach { (meta, action) ->
                    val (label, icon, tint) = meta
                    val (onClick, badge) = action
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateSurface,
                        border = BorderStroke(1.dp, if (badge > 0) MoltenGold.copy(alpha = 0.7f) else tint.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onClick() }
                            .testTag("home_hud_${label.lowercase(Locale.US)}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = CreamWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                            if (badge > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 6.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MoltenGold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(badge.coerceAtMost(9).toString(), style = FZTabularStyle.copy(fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Saved Match Reminders Strip
        if (savedMatches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Bookmark, null, tint = FlameOrange, modifier = Modifier.size(16.dp))
                        Text(bi(bn, "সেভ করা রিমাইন্ডার", "Saved Reminders"), style = MaterialTheme.typography.titleSmall, color = FlameOrange)
                    }
                    Text("${savedMatches.size}", style = FZTabularStyle.copy(fontSize = 11.sp, color = MutedGray))
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedMatches, key = { "bm_${it.id}" }) { m ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.55f)),
                            modifier = Modifier.width(156.dp).clickable { onOpenMatch(m.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${m.matchCode}", style = FZTabularStyle.copy(fontSize = 10.sp, color = FlameOrange))
                                    Text(m.title, style = MaterialTheme.typography.labelMedium, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TabularCountdown(m.startTimeMillis, color = MoltenGold, fontSize = 11f)
                                }
                                IconButton(onClick = { onToggleBookmark(m, false) }) {
                                    Icon(Icons.Rounded.Bookmark, bi(bn, "সরান", "Remove"), tint = FlameOrange, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Quick Match Filter Bar & Live / Filling-Fast Bento Radar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.allMatchesToday, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LiveCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { onOpenSchedule() }.testTag("home_schedule_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = LiveCyan, modifier = Modifier.size(13.dp))
                            Text(bi(bn, "শিডিউল", "Schedule"), style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.Bold))
                        }
                    }
                    Text("${filteredFeed.size} ${s.rooms}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                }
            }
            Spacer(Modifier.height(8.dp))
            val filterChips = listOf(
                "ALL" to bi(bn, "সব", "ALL"),
                "FREE" to bi(bn, "ফ্রি", "FREE"),
                "SOLO" to bi(bn, "সোলো", "SOLO"),
                "DUO" to bi(bn, "ডুও", "DUO"),
                "SQUAD" to bi(bn, "স্কোয়াড", "SQUAD"),
                "CLASH" to bi(bn, "ক্ল্যাশ", "CLASH"),
                "FAST" to bi(bn, "প্রায় পূর্ণ", "FAST FILL")
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filterChips, key = { it.first }) { (key, lbl) ->
                    val sel = quickFilter == key
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (sel) palette.primary else palette.surface,
                        border = BorderStroke(1.dp, if (sel) palette.primary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clickable { quickFilter = key }
                            .testTag("home_filter_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) CreamWhite else MutedGray,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (filteredFeed.isEmpty()) {
                Text(
                    s.noUpcomingToday,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredFeed.take(10), key = { it.id }) { m ->
                        val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date(m.startTimeMillis))
                        val c = categoryAccentColor(m.parsedCategory)
                        val saved = m.id in bookmarkedIds
                        val fillPct = if (m.maxPlayers > 0L) ((m.joinedCount * 100L) / m.maxPlayers).coerceIn(0L, 100L) else 0L
                        val fastFill = fillPct >= 70L
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, if (m.parsedStatus == MatchStatus.LIVE) LiveCyan else if (fastFill) MoltenGold.copy(alpha = 0.7f) else if (saved) palette.primary.copy(alpha = 0.6f) else palette.border),
                            modifier = Modifier
                                .width(166.dp)
                                .clickable { onOpenMatch(m.id) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        if (fastFill) "🔥 $fillPct% FULL" else timeStr,
                                        style = FZTabularStyle.copy(fontSize = 10.5.sp, color = if (fastFill) MoltenGold else c, fontWeight = FontWeight.Bold)
                                    )
                                    Icon(
                                        if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (saved) palette.primary else MutedGray,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(m.title, style = MaterialTheme.typography.labelLarge, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${localizedMapName(m.mapName, bn)} • ${if (m.entryFee == 0L) s.free else "৳${m.entryFee}"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("🏆 ৳${m.prizePool}", style = FZTabularStyle.copy(fontSize = 11.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold))
                                    Text("${m.joinedCount}/${m.maxPlayers}", style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Auto-Sliding Promo Carousel
        item {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 10.dp
            ) { page ->
                val slide = promos[page]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clickable {
                            if (page == 3) onOpenRefer()
                            else onOpenCategory(slide.targetCat)
                        }
                ) {
                    Box {
                        MapBannerArt(mapName = "Kalahari", accent = slide.accent, modifier = Modifier.matchParentSize())
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = slide.accent.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        slide.tag,
                                        style = MaterialTheme.typography.labelSmall.copy(color = slide.accent, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(slide.title, style = MaterialTheme.typography.titleLarge, color = CreamWhite, maxLines = 1)
                                Text(slide.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedGray, maxLines = 1)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(slide.accent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = slide.accent)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Live Winners Ticker (only real Firestore payout proofs — no fake fallback)
        if (paymentProofs.isNotEmpty()) {
            item {
                val tickerItems = paymentProofs.take(6)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tickerItems) { p ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = EmeraldGreen.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Whatshot, null, tint = FlameOrange, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = bi(
                                        bn,
                                        "${p.winnerIgn} জিতেছেন ৳${p.amount} • ${localizedTxMethod(p.method, true)}",
                                        "${p.winnerIgn} won ৳${p.amount} via ${p.method}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(color = CreamWhite, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // Pro Esports Bento HUD Row: Side Lucky Draw Arena + WhatsApp-Style E2EE Chats
        item {
            val pctTo500 = (luckySpendBdt.toFloat() / 500f).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Lucky Draw Side Option Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clickable { onOpenLuckyDraw() }
                        .testTag("home_lucky_draw_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(MoltenGold.copy(alpha = 0.16f), Color.Transparent))
                            )
                            .padding(12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MoltenGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(20.dp))
                                }
                                if (luckyVouchersCount > 0) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldGreen) {
                                        Text(
                                            "$luckyVouchersCount PASS",
                                            style = FZTabularStyle.copy(fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    bi(bn, "লাকি ড্র অ্যারেনা", "Lucky Draw"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MoltenGold,
                                    maxLines = 1
                                )
                                Text(
                                    if (luckySpendBdt >= 500L) bi(bn, "৳$luckySpendBdt • স্পিন রেডি!", "৳$luckySpendBdt • Spin Ready!")
                                    else bi(bn, "৳$luckySpendBdt / ৳৫০০ ফ্রি ম্যাচ", "৳$luckySpendBdt / ৳500 Free Pass"),
                                    style = FZTabularStyle.copy(fontSize = 11.sp, color = CreamWhite),
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(palette.surfaceElevated)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pctTo500.coerceAtLeast(0.05f))
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MoltenGold)
                                    )
                                }
                            }
                        }
                    }
                }

                // WhatsApp-style E2EE Chat & Admin Support Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clickable { onOpenChatHub() }
                        .testTag("home_chat_hub_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(EmeraldGreen.copy(alpha = 0.16f), Color.Transparent))
                            )
                            .padding(12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldGreen.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.MarkChatUnread, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = if (chatUnreadCount > 0) palette.primary else EmeraldGreen.copy(alpha = 0.16f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lock, null, tint = if (chatUnreadCount > 0) CreamWhite else EmeraldGreen, modifier = Modifier.size(10.dp))
                                        Text(
                                            if (chatUnreadCount > 0) "$chatUnreadCount NEW" else "E2EE",
                                            style = FZTabularStyle.copy(fontSize = 9.sp, color = if (chatUnreadCount > 0) CreamWhite else EmeraldGreen, fontWeight = FontWeight.ExtraBold)
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    bi(bn, "স্কোয়াড চ্যাট ও সাপোর্ট", "E2EE Squad Chat"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CreamWhite,
                                    maxLines = 1
                                )
                                Text(
                                    bi(bn, "UID সার্চ, গ্রুপ, অডিও ও অ্যাডমিন", "Search UID, Groups & Admin"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LiveCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Challenges Arena Spotlight Card
        item {
            val openAdminCh = challenges.count { it.isAdmin && it.status in listOf("OPEN", "ACCEPTED") }
            val openPlayerCh = challenges.count { !it.isAdmin && it.status == "OPEN" }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateSurface,
                border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onOpenChallenges() }
                    .testTag("home_challenges_card")
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LiveCyan.copy(alpha = 0.16f), VioletAccent.copy(alpha = 0.14f), Color.Transparent)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChallengeCrestLogo(size = 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    bi(bn, "চ্যালেঞ্জ অ্যারেনা", "Challenges Arena"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CreamWhite
                                )
                                Surface(shape = RoundedCornerShape(6.dp), color = MoltenGold.copy(alpha = 0.2f)) {
                                    Text(
                                        "1v1",
                                        style = FZTabularStyle.copy(fontSize = 10.sp, color = MoltenGold, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                bi(
                                    bn,
                                    "অ্যাডমিন ($openAdminCh) • প্লেয়ার ($openPlayerCh) • নিজের চ্যালেঞ্জ তৈরি করুন",
                                    "Admin ($openAdminCh) • Player ($openPlayerCh) • Post your own duel"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = LiveCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = bi(bn, "চ্যালেঞ্জ অ্যারেনা খুলুন", "Open Challenges Arena"),
                            tint = LiveCyan
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Top 3 Champions Leaderboard Ribbon (real data only)
        if (leaderboard.isNotEmpty()) {
            item {
                val top3 = leaderboard.sortedByDescending { it.earnings }.take(3)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenLeaderboard() }
                        .testTag("home_top_leaderboard_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = MoltenGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(bi(bn, "টপ চ্যাম্পিয়ন লিডারবোর্ড", "Top Champions Leaderboard"), style = MaterialTheme.typography.titleSmall, color = MoltenGold)
                            }
                            Text(bi(bn, "সব দেখুন", "View All"), style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.Bold))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            top3.forEachIndexed { idx, p ->
                                val rankColor = when (idx) {
                                    0 -> MoltenGold
                                    1 -> Color(0xFFD0D5DD)
                                    else -> Color(0xFFCD7F32)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SlateElevated,
                                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("#${idx + 1}", style = FZTabularStyle.copy(fontSize = 11.sp, color = rankColor, fontWeight = FontWeight.Bold))
                                        Text(p.ign, style = MaterialTheme.typography.labelMedium, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("৳${p.earnings}", style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // 2-Column Visual Match Category Grid Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TournamentCrestLogo(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = s.matchCategories,
                    style = MaterialTheme.typography.titleLarge,
                    color = CreamWhite
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        val catPairs = MatchCategory.entries.chunked(2)
        items(catPairs) { rowCats ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowCats.forEach { cat ->
                    val openCount = activeTournaments.count {
                        it.parsedCategory == cat && (it.parsedStatus == MatchStatus.UPCOMING || it.parsedStatus == MatchStatus.LIVE)
                    }
                    CategoryGridTile(
                        category = cat,
                        openCount = openCount,
                        isBangla = s.isBangla,
                        onClick = { onOpenCategory(cat) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun GlanceStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, style = FZTabularStyle.copy(fontSize = 19.sp, color = color))
        }
    }
}

private fun categoryIcon(cat: MatchCategory): ImageVector = when (cat) {
    MatchCategory.BR_SOLO -> Icons.Rounded.Person
    MatchCategory.BR_DUO -> Icons.Rounded.Groups
    MatchCategory.BR_SQUAD -> Icons.Rounded.SportsEsports
    MatchCategory.CLASH_SQUAD -> Icons.Rounded.FlashOn
    MatchCategory.LONE_WOLF -> Icons.Rounded.Whatshot
    MatchCategory.CUSTOM -> Icons.Rounded.Tune
    MatchCategory.FREE_GIVEAWAY -> Icons.Rounded.CardGiftcard
    MatchCategory.MEGA_CUP -> Icons.Rounded.EmojiEvents
}

@Composable
private fun CategoryGridTile(
    category: MatchCategory,
    openCount: Int,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    val mapHint = when (category) {
        MatchCategory.BR_SOLO -> "Bermuda"
        MatchCategory.BR_DUO -> "Purgatory"
        MatchCategory.BR_SQUAD -> "Kalahari"
        MatchCategory.CLASH_SQUAD -> "Bermuda Remastered"
        MatchCategory.LONE_WOLF -> "Alpine"
        MatchCategory.CUSTOM -> "NeXTerra"
        MatchCategory.FREE_GIVEAWAY -> "Bermuda"
        MatchCategory.MEGA_CUP -> "Kalahari"
    }
    Surface(
        modifier = modifier
            .height(104.dp)
            .clickable { onClick() }
            .testTag("category_tile_${category.name}"),
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Box {
            MapBannerArt(mapName = mapHint, accent = accent, modifier = Modifier.matchParentSize())
            // Left color-coded accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(104.dp)
                    .background(Brush.verticalGradient(listOf(accent, Color.Transparent)))
                    .align(Alignment.CenterStart)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeEmblemBadge(category = category, size = 34.dp)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (openCount > 0) accent.copy(alpha = 0.22f) else SlateElevated
                    ) {
                        Text(
                            text = bi(isBangla, "$openCount খোলা", "$openCount Open"),
                            style = FZTabularStyle.copy(fontSize = 10.sp, color = if (openCount > 0) CreamWhite else MutedGray),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (isBangla) category.bnLabel else category.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CreamWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
