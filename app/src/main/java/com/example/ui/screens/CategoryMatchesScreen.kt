package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ALL_FF_MAPS
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.MatchStatus
import com.example.data.Registration
import com.example.data.Tournament
import com.example.data.bi
import com.example.data.localizedMapName
import com.example.data.localizedSortOption
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MatchCard
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface

private enum class CatStatusTab(val label: String) {
    UPCOMING("Upcoming"), LIVE("Live"), COMPLETED("Completed")
}

private enum class SortOption(val label: String) {
    SOONEST("Starting Soonest"),
    HIGHEST_PRIZE("Highest Prize"),
    LOWEST_ENTRY("Lowest Entry"),
    ALMOST_FULL("Almost Full")
}

@Composable
fun CategoryMatchesScreen(
    category: MatchCategory,
    tournaments: List<Tournament>,
    registrations: List<Registration>,
    liteMode: Boolean,
    bookmarkedIds: Set<String> = emptySet(),
    onToggleBookmark: (Tournament, Boolean) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onOpenMatch: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {}
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val accent = categoryAccentColor(category)
    var statusTab by remember { mutableStateOf(CatStatusTab.UPCOMING) }
    var selectedMap by remember { mutableStateOf("All Maps") }
    var sortOption by remember { mutableStateOf(SortOption.SOONEST) }

    val regMap = remember(registrations) { registrations.associateBy { it.tournamentId } }

    val filtered = remember(tournaments, category, statusTab, selectedMap, sortOption) {
        tournaments
            .filter { !it.isAutoArchived && it.parsedCategory == category }
            .filter {
                when (statusTab) {
                    CatStatusTab.UPCOMING -> it.parsedStatus in listOf(MatchStatus.UPCOMING, MatchStatus.FULL, MatchStatus.WAITLIST)
                    CatStatusTab.LIVE -> it.parsedStatus == MatchStatus.LIVE
                    CatStatusTab.COMPLETED -> it.parsedStatus in listOf(MatchStatus.RESULT, MatchStatus.CANCELED)
                }
            }
            .filter { selectedMap == "All Maps" || it.mapName.equals(selectedMap, ignoreCase = true) }
            .let { list ->
                when (sortOption) {
                    SortOption.SOONEST -> list.sortedBy { it.startTimeMillis }
                    SortOption.HIGHEST_PRIZE -> list.sortedByDescending { it.prizePool }
                    SortOption.LOWEST_ENTRY -> list.sortedBy { it.entryFee }
                    SortOption.ALMOST_FULL -> list.sortedByDescending { it.fillRatio }
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = CreamWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (s.isBangla) category.bnLabel else category.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreamWhite
                )
                Text(
                    text = bi(s.isBangla, "এই ক্যাটাগরিতে ${filtered.size}টি ম্যাচ", "${filtered.size} matches in this category"),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            LanguageTogglePill(isBangla = s.isBangla, onToggle = onToggleLanguage)
        }

        // Status Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurface)
                .padding(4.dp)
        ) {
            CatStatusTab.entries.forEach { tab ->
                val selected = statusTab == tab
                val tabLabel = when (tab) {
                    CatStatusTab.UPCOMING -> s.upcoming
                    CatStatusTab.LIVE -> s.live
                    CatStatusTab.COMPLETED -> s.completed
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) accent else Color.Transparent)
                        .clickable { statusTab = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) CreamWhite else MutedGray,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Map Filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("All Maps") + ALL_FF_MAPS) { mapName ->
                val selected = selectedMap == mapName
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) FlameOrange.copy(alpha = 0.2f) else SlateSurface,
                    border = BorderStroke(1.dp, if (selected) FlameOrange else SlateBorder),
                    modifier = Modifier.clickable { selectedMap = mapName }
                ) {
                    Text(
                        text = localizedMapName(mapName, s.isBangla),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (selected) FlameOrange else MutedGray
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Smart Sort Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SortOption.entries) { opt ->
                val selected = sortOption == opt
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (selected) accent else SlateBorder),
                    modifier = Modifier.clickable { sortOption = opt }
                ) {
                    Text(
                        text = localizedSortOption(opt.label, s.isBangla),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (selected) CreamWhite else MutedGray
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                val tabLabel = when (statusTab) {
                    CatStatusTab.UPCOMING -> s.upcoming
                    CatStatusTab.LIVE -> s.live
                    CatStatusTab.COMPLETED -> s.completed
                }
                item {
                    EmptyStateView(
                        title = bi(s.isBangla, "কোনো $tabLabel ম্যাচ নেই", "No ${statusTab.label.lowercase()} matches"),
                        subtitle = bi(s.isBangla, "অন্য ম্যাপ নির্বাচন করুন বা নতুন কাস্টম রুমের জন্য পরে দেখুন।", "Try switching maps or check back soon for new custom rooms.")
                    )
                }
            } else {
                items(filtered, key = { it.id }) { m ->
                    val reg = regMap[m.id]
                    MatchCard(
                        tournament = m,
                        isJoined = reg != null && reg.status in listOf("JOINED", "CHECKED_IN", "COMPLETED"),
                        isWaitlisted = reg?.status == "WAITLIST",
                        liteMode = liteMode,
                        isBookmarked = m.id in bookmarkedIds,
                        onToggleBookmark = { onToggleBookmark(m, m.id !in bookmarkedIds) },
                        onOpenDetail = { onOpenMatch(m.id) },
                        onJoinClick = { onOpenMatch(m.id) }
                    )
                }
            }
        }
    }
}
