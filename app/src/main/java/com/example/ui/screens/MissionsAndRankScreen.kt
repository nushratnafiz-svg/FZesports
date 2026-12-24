package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EsportsRankTier
import com.example.data.LocalAppStrings
import com.example.data.MissionClaim
import com.example.data.MissionProgress
import com.example.data.UserProfile
import com.example.data.bi
import com.example.data.buildMissionCatalog
import com.example.data.computeRankProgress
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.LanguageTogglePill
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

@Composable
fun MissionsAndRankScreen(
    profile: UserProfile?,
    registrationsCount: Int,
    bookmarksCount: Int,
    referralsCount: Int,
    claims: List<MissionClaim>,
    isBusy: Boolean,
    onClaimMission: (MissionProgress) -> Unit,
    onOpenDailyCheckIn: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val bn = LocalAppStrings.current.isBangla
    val rankInfo = remember(profile) { computeRankProgress(profile) }
    val rankColor = Color(rankInfo.current.colorHex)
    val claimedKeys = remember(claims) { claims.map { "${it.missionId}_${it.periodKey}" }.toSet() }
    val missions = remember(profile, registrationsCount, bookmarksCount, referralsCount, claimedKeys) {
        buildMissionCatalog(profile, registrationsCount, bookmarksCount, referralsCount, claimedKeys)
    }
    val dailyMissions = remember(missions) { missions.filter { it.isDaily } }
    val careerMissions = remember(missions) { missions.filter { !it.isDaily } }
    val claimableCount = remember(missions) { missions.count { it.completed && !it.claimed } }
    val streak = (profile?.dailyStreak ?: 0L).toInt()

    Column(
        modifier = Modifier.fillMaxSize().background(Obsidian)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, bi(bn, "পিছনে", "Back"), tint = CreamWhite)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    bi(bn, "মিশন ও র‍্যাংক টায়ার", "Missions & Rank Tiers"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreamWhite
                )
                if (claimableCount > 0) {
                    Text(
                        bi(bn, "$claimableCount টি রিওয়ার্ড ক্লেইমের জন্য প্রস্তুত!", "$claimableCount reward(s) ready to claim!"),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGreen
                    )
                }
            }
            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rank Tier Shield Hero
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(rankColor.copy(alpha = 0.22f), SlateSurface, SlateElevated)
                            )
                        )
                        .border(1.2.dp, rankColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rankColor.copy(alpha = 0.2f))
                                    .border(1.5.dp, rankColor, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.MilitaryTech,
                                    contentDescription = rankInfo.current.label(bn),
                                    tint = rankColor,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    bi(bn, "বর্তমান র‍্যাংক টায়ার", "CURRENT RANK TIER"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGray
                                )
                                Text(
                                    rankInfo.current.label(bn).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = rankColor
                                )
                                Text(
                                    rankInfo.current.perk(bn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamWhite.copy(alpha = 0.85f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${rankInfo.xp}",
                                    style = FZTabularStyle.copy(fontSize = 22.sp, color = MoltenGold)
                                )
                                Text("XP", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Obsidian)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(rankInfo.progressToNext.coerceIn(0.04f, 1f))
                                    .background(Brush.horizontalGradient(listOf(rankColor, MoltenGold)))
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                rankInfo.next?.let {
                                    bi(bn, "পরবর্তী: ${it.label(true)}", "Next: ${it.label(false)}")
                                } ?: bi(bn, "সর্বোচ্চ টায়ারে পৌঁছেছেন!", "MAX TIER ACHIEVED"),
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamWhite
                            )
                            Text(
                                if (rankInfo.next != null) "${rankInfo.xpRemaining} XP ${bi(bn, "বাকি", "left")}"
                                else "LEGEND",
                                style = FZTabularStyle.copy(fontSize = 11.sp, color = rankColor)
                            )
                        }
                    }
                }
            }

            // Tier Ladder Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EsportsRankTier.entries) { tier ->
                        val unlocked = (profile?.xp ?: 0L) >= tier.minXp
                        val isCurrent = tier == rankInfo.current
                        val tc = Color(tier.colorHex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) tc.copy(alpha = 0.2f) else SlateSurface,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) tc else if (unlocked) tc.copy(alpha = 0.45f) else SlateBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    null,
                                    tint = if (unlocked) tc else MutedGray.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    tier.label(bn),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (unlocked) CreamWhite else MutedGray
                                    )
                                )
                                Text(
                                    "${tier.minXp}",
                                    style = FZTabularStyle.copy(fontSize = 10.sp, color = if (unlocked) tc else MutedGray)
                                )
                            }
                        }
                    }
                }
            }

            // 7-Day Streak Milestone Strip
            item {
                FZCard(borderColor = FlameOrange.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = FlameOrange, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                bi(bn, "৭ দিনের স্ট্রিক ($streak/7)", "7-DAY STREAK ($streak/7)"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamWhite
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FlameOrange.copy(alpha = 0.16f),
                            onClick = onOpenDailyCheckIn
                        ) {
                            Text(
                                bi(bn, "চেক-ইন", "CHECK IN"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = FlameOrange),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (day in 1..7) {
                            val active = day <= streak.coerceAtMost(7)
                            val milestone = day == 3 || day == 7
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) FlameOrange.copy(alpha = 0.24f) else SlateElevated,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        active -> FlameOrange
                                        milestone -> MoltenGold.copy(alpha = 0.55f)
                                        else -> SlateBorder
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("D$day", style = FZTabularStyle.copy(fontSize = 11.sp, color = if (active) CreamWhite else MutedGray))
                                    if (active) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(14.dp))
                                    } else if (milestone) {
                                        Icon(Icons.Rounded.EmojiEvents, null, tint = MoltenGold, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Missions
            item {
                Text(
                    bi(bn, "দৈনিক মিশন", "DAILY MISSIONS"),
                    style = MaterialTheme.typography.labelLarge.copy(color = LiveCyan),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(dailyMissions, key = { it.claimKey }) { m ->
                MissionCard(m, bn, isBusy) { onClaimMission(m) }
            }

            // Career Milestones
            item {
                Text(
                    bi(bn, "ক্যারিয়ার মাইলফলক", "CAREER MILESTONES"),
                    style = MaterialTheme.typography.labelLarge.copy(color = MoltenGold),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(careerMissions, key = { it.claimKey }) { m ->
                MissionCard(m, bn, isBusy) { onClaimMission(m) }
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: MissionProgress,
    bn: Boolean,
    isBusy: Boolean,
    onClaim: () -> Unit
) {
    val accent = when {
        mission.claimed -> EmeraldGreen
        mission.completed -> MoltenGold
        mission.isDaily -> LiveCyan
        else -> FlameOrange
    }
    FZCard(borderColor = if (mission.completed && !mission.claimed) MoltenGold.copy(alpha = 0.7f) else SlateBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    if (bn) mission.titleBn else mission.titleEn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CreamWhite
                )
                Text(
                    if (bn) mission.descBn else mission.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MoltenGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.4f))
            ) {
                Text(
                    "+${mission.xpReward} XP",
                    style = FZTabularStyle.copy(fontSize = 11.sp, color = MoltenGold),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SlateElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(mission.ratio.coerceIn(0f, 1f))
                        .background(accent)
                )
            }
            Text(
                "${mission.current}/${mission.target}",
                style = FZTabularStyle.copy(fontSize = 11.sp, color = accent)
            )
        }
        if (mission.completed && !mission.claimed) {
            Spacer(Modifier.height(10.dp))
            FZGradientButton(
                text = bi(bn, "XP রিওয়ার্ড ক্লেইম করুন", "CLAIM +${mission.xpReward} XP"),
                enabled = !isBusy,
                height = 48.dp,
                onClick = onClaim,
                modifier = Modifier.fillMaxWidth(),
                tag = "claim_mission_${mission.id}"
            )
        } else if (mission.claimed) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(14.dp))
                Text(
                    bi(bn, "ক্লেইম সম্পন্ন", "Claimed"),
                    style = MaterialTheme.typography.labelSmall.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
