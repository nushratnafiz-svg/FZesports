package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.data.MatchStatus
import com.example.data.Tournament
import com.example.data.localizedCategoryShortTag
import com.example.data.localizedMapName
import com.example.data.localizedMatchStatus
import com.example.data.localizedPerspective
import com.example.data.localizedRoomType
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameGradient
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchCard(
    tournament: Tournament,
    isJoined: Boolean,
    isWaitlisted: Boolean,
    liteMode: Boolean,
    onOpenDetail: () -> Unit,
    onJoinClick: () -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val accent = categoryAccentColor(tournament.parsedCategory)
    val statusColor = when (tournament.parsedStatus) {
        MatchStatus.DRAFT -> MutedGray
        MatchStatus.LIVE -> LiveCyan
        MatchStatus.FULL, MatchStatus.WAITLIST -> MoltenGold
        MatchStatus.RESULT -> EmeraldGreen
        MatchStatus.CANCELED -> AlertRed
        MatchStatus.UPCOMING -> accent
    }
    val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(tournament.startTimeMillis))
    val animatedFill by animateFloatAsState(
        targetValue = tournament.fillRatio,
        animationSpec = tween(if (liteMode) 120 else 500),
        label = "slot_fill"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
            .testTag("match_card_${tournament.matchCode}"),
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, if (tournament.parsedStatus == MatchStatus.LIVE) LiveCyan.copy(alpha = 0.55f) else SlateBorder)
    ) {
        Column {
            // Map Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                MapBannerArt(mapName = tournament.mapName, accent = accent, modifier = Modifier.matchParentSize())

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip(localizedCategoryShortTag(tournament.parsedCategory, s.isBangla), accent)
                        StatusChip(localizedMapName(tournament.mapName, s.isBangla), CreamWhite, bgAlpha = 0.14f, leadingIcon = Icons.Rounded.LocationOn)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tournament.parsedStatus == MatchStatus.LIVE) {
                                    LivePulseDot(color = LiveCyan, size = 6.dp, liteMode = liteMode)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = localizedMatchStatus(tournament.parsedStatus, s.isBangla),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        if (onToggleBookmark != null) {
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("bookmark_match_${tournament.matchCode}")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (s.isBangla) "রিমাইন্ডার সেভ" else "Save reminder",
                                    tint = if (isBookmarked) FlameOrange else CreamWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${tournament.matchCode} • $timeLabel",
                            style = FZTabularStyle.copy(fontSize = 11.sp, color = MutedGray)
                        )
                        Text(
                            text = tournament.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CreamWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (tournament.parsedStatus == MatchStatus.UPCOMING) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AccessTime, null, tint = MoltenGold, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                TabularCountdown(tournament.startTimeMillis, color = MoltenGold, fontSize = 11.5f)
                            }
                        }
                    }
                }
            }

            // Stats & Action Body
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatBox(s.prizePool, "৳${tournament.prizePool}", MoltenGold, Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                    MiniStatBox(s.perKill, "৳${tournament.perKill}", FlameOrange, Icons.Rounded.GpsFixed, Modifier.weight(1f))
                    MiniStatBox(
                        s.entryFee,
                        if (tournament.entryFee == 0L) s.free else "৳${tournament.entryFee}",
                        if (tournament.entryFee == 0L) EmeraldGreen else CreamWhite,
                        null,
                        Modifier.weight(0.9f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Slot fill bar with Min Players tick marker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tournament.joinedCount}/${tournament.maxPlayers} ${s.slotsLabel} • ${s.minLabel} ${tournament.minPlayers}",
                        style = FZTabularStyle.copy(fontSize = 12.sp, color = if (tournament.belowMin) MoltenGold else MutedGray)
                    )
                    Text(
                        text = "${tournament.openSlots} ${s.leftLabel}",
                        style = FZTabularStyle.copy(fontSize = 12.sp, color = if (tournament.isFull) AlertRed else EmeraldGreen)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SlateElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFill)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (tournament.isFull) AlertRed else statusColor)
                    )
                    // Min players marker tick
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(tournament.minRatio.coerceIn(0.05f, 0.95f))
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(CreamWhite.copy(alpha = 0.85f))
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${localizedPerspective(tournament.perspective, s.isBangla)} • HP ${tournament.hp} • ${localizedRoomType(tournament.roomType, s.isBangla)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    when {
                        isJoined -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldGreen.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f)),
                                modifier = Modifier.height(38.dp).clickable { onOpenDetail() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(s.joined, style = MaterialTheme.typography.labelLarge.copy(color = EmeraldGreen, fontSize = 12.sp))
                                }
                            }
                        }
                        isWaitlisted -> {
                            StatusChip(s.waitlist, MoltenGold)
                        }
                        tournament.parsedStatus == MatchStatus.RESULT || tournament.parsedStatus == MatchStatus.CANCELED -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SlateElevated,
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier.height(38.dp).clickable { onOpenDetail() }
                            ) {
                                Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(s.view, style = MaterialTheme.typography.labelLarge.copy(color = MutedGray, fontSize = 12.sp))
                                }
                            }
                        }
                        else -> {
                            FZGradientButton(
                                text = if (tournament.isFull) s.joinWaitlist else s.joinNow,
                                onClick = onJoinClick,
                                height = 38.dp,
                                brush = if (tournament.isFull) androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(MoltenGold, FlameOrange)) else FlameGradient,
                                tag = "join_match_${tournament.matchCode}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatBox(
    label: String,
    value: String,
    valueColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SlateElevated)
            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = MutedGray, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = valueColor, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(value, style = FZTabularStyle.copy(fontSize = 14.sp, color = valueColor), maxLines = 1)
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    color: Color,
    bgAlpha: Float = 0.2f,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(PaddingValues(horizontal = 7.dp, vertical = 3.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, null, tint = color, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}
