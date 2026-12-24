package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ALL_FF_MAPS
import com.example.data.Challenge
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.ModeTemplate
import com.example.data.PlatformRevenue
import com.example.data.PrizeTier
import com.example.data.Tournament
import com.example.data.VictoryClaim
import com.example.data.bi
import com.example.data.buildPrizeTiers
import com.example.data.defaultModeTemplateFor
import com.example.data.defaultSplitRatios
import com.example.data.localizedCategoryLabel
import com.example.data.localizedCategoryShortTag
import com.example.data.localizedMapName
import com.example.ui.components.ChallengeCrestLogo
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface

@Composable
private fun claimsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FlameOrange,
    unfocusedBorderColor = SlateBorder,
    focusedTextColor = CreamWhite,
    unfocusedTextColor = CreamWhite,
    focusedContainerColor = SlateElevated,
    unfocusedContainerColor = SlateElevated,
    focusedLabelColor = FlameOrange,
    unfocusedLabelColor = MutedGray
)

@Composable
private fun Base64Thumb(dataUri: String, modifier: Modifier = Modifier) {
    val bmp = remember(dataUri) {
        runCatching {
            val clean = if (dataUri.contains(",")) dataUri.substringAfter(",") else dataUri
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Victory screenshot proof",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(SlateElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.ZoomIn, null, tint = MutedGray)
        }
    }
}

@Composable
fun AdminVictoryClaimsPanel(
    claims: List<VictoryClaim>,
    tournaments: List<Tournament>,
    challenges: List<Challenge>,
    onReviewClaim: (claim: VictoryClaim, approve: Boolean, finalRank: Long, finalKills: Long, finalPrize: Long, note: String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var statusFilter by remember { mutableStateOf("PENDING") }
    var zoomData by remember { mutableStateOf<String?>(null) }

    val filtered = claims.filter { it.status.equals(statusFilter, ignoreCase = true) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "PENDING" to bi(bn, "পেন্ডিং (${claims.count { it.status == "PENDING" }})", "Pending (${claims.count { it.status == "PENDING" }})"),
                "APPROVED" to bi(bn, "অনুমোদিত", "Approved"),
                "REJECTED" to bi(bn, "বাতিল", "Rejected")
            ).forEach { (key, label) ->
                val sel = statusFilter == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { statusFilter = key }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                bi(bn, "কোনো ভিক্টরি ক্লেইম নেই", "No Victory Claims Here"),
                bi(bn, "প্লেয়াররা স্ক্রিনশট, UID ও IGN জমা দিলে এখানে দেখাবে।", "Player submissions with UID, IGN & victory screenshots will appear here.")
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { claim ->
                    val suggestedPrize = remember(claim.id, tournaments, challenges) {
                        if (claim.sourceType == "CHALLENGE") {
                            challenges.firstOrNull { it.id == claim.sourceId }?.winnerPrize ?: 0L
                        } else {
                            val t = tournaments.firstOrNull { it.id == claim.sourceId }
                            val tierAmt = t?.resolvedPrizeTiers?.firstOrNull { it.rank == claim.claimedRank }?.amount ?: 0L
                            val killAmt = (t?.perKill ?: 0L) * claim.claimedKills
                            tierAmt + killAmt
                        }
                    }
                    var rankInput by remember(claim.id) { mutableStateOf(claim.claimedRank.toString()) }
                    var killsInput by remember(claim.id) { mutableStateOf(claim.claimedKills.toString()) }
                    var prizeInput by remember(claim.id, suggestedPrize) { mutableStateOf((if (claim.awardedPrize > 0L) claim.awardedPrize else suggestedPrize).toString()) }
                    var noteInput by remember(claim.id) { mutableStateOf(claim.adminNote) }

                    FZCard(borderColor = if (claim.status == "PENDING") MoltenGold.copy(alpha = 0.55f) else SlateBorder) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { if (claim.screenshotData.isNotBlank()) zoomData = claim.screenshotData }
                            ) {
                                Base64Thumb(claim.screenshotData, Modifier.size(72.dp))
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, null, tint = CreamWhite, modifier = Modifier.size(14.dp).padding(1.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = if (claim.sourceType == "CHALLENGE") LiveCyan.copy(alpha = 0.16f) else MoltenGold.copy(alpha = 0.16f)) {
                                        Text(
                                            if (claim.sourceType == "CHALLENGE") bi(bn, "চ্যালেঞ্জ", "CHALLENGE") else bi(bn, "ম্যাচ", "MATCH"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (claim.sourceType == "CHALLENGE") LiveCyan else MoltenGold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text("#${claim.claimedRank}", style = FZTabularStyle.copy(fontSize = 12.sp, color = FlameOrange))
                                }
                                Text(claim.sourceTitle.ifBlank { claim.sourceId }, style = MaterialTheme.typography.titleSmall, color = CreamWhite, maxLines = 1)
                                Text("IGN: ${claim.ign} • UID: ${claim.ffUid}", style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen))
                                Text(bi(bn, "কিল: ${claim.claimedKills}", "Kills: ${claim.claimedKills}"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                            }
                        }

                        if (claim.status == "PENDING") {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = rankInput,
                                    onValueChange = { rankInput = it.filter(Char::isDigit).take(1) },
                                    label = { Text(bi(bn, "র‍্যাংক", "Rank")) },
                                    singleLine = true,
                                    colors = claimsFieldColors(),
                                    modifier = Modifier.weight(0.7f)
                                )
                                OutlinedTextField(
                                    value = killsInput,
                                    onValueChange = { killsInput = it.filter(Char::isDigit).take(2) },
                                    label = { Text(bi(bn, "কিল", "Kills")) },
                                    singleLine = true,
                                    colors = claimsFieldColors(),
                                    modifier = Modifier.weight(0.7f)
                                )
                                OutlinedTextField(
                                    value = prizeInput,
                                    onValueChange = { prizeInput = it.filter(Char::isDigit).take(6) },
                                    label = { Text(bi(bn, "প্রাইজ ৳", "Prize ৳")) },
                                    singleLine = true,
                                    colors = claimsFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it },
                                label = { Text(bi(bn, "অ্যাডমিন নোট (ঐচ্ছিক)", "Admin Note (optional)")) },
                                singleLine = true,
                                colors = claimsFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        onReviewClaim(
                                            claim, false,
                                            rankInput.toLongOrNull() ?: claim.claimedRank,
                                            killsInput.toLongOrNull() ?: claim.claimedKills,
                                            0L,
                                            noteInput.trim()
                                        )
                                    },
                                    border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                                    modifier = Modifier.weight(0.9f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(bi(bn, "বাতিল", "Reject"))
                                }
                                FZGradientButton(
                                    text = bi(bn, "পে ও আপডেট", "Approve & Pay"),
                                    leadingIcon = Icons.Rounded.CheckCircle,
                                    onClick = {
                                        onReviewClaim(
                                            claim, true,
                                            (rankInput.toLongOrNull() ?: claim.claimedRank).coerceIn(1L, 5L),
                                            (killsInput.toLongOrNull() ?: claim.claimedKills).coerceAtLeast(0L),
                                            (prizeInput.toLongOrNull() ?: suggestedPrize).coerceAtLeast(0L),
                                            noteInput.trim()
                                        )
                                    },
                                    modifier = Modifier.weight(1.3f),
                                    tag = "approve_claim_${claim.id}"
                                )
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (claim.status == "APPROVED") bi(bn, "পেমেন্ট সম্পন্ন: ৳${claim.awardedPrize}", "Paid: ৳${claim.awardedPrize}")
                                else bi(bn, "বাতিল করা হয়েছে: ${claim.adminNote.ifBlank { "—" }}", "Rejected: ${claim.adminNote.ifBlank { "—" }}"),
                                style = FZTabularStyle.copy(
                                    fontSize = 13.sp,
                                    color = if (claim.status == "APPROVED") EmeraldGreen else AlertRed
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    zoomData?.let { uri ->
        ZoomableImageDialog(uri, onDismiss = { zoomData = null })
    }
}

@Composable
fun AdminChallengesAndRevenuePanel(
    challenges: List<Challenge>,
    revenueLogs: List<PlatformRevenue>,
    onCreateAdminChallenge: (mode: MatchCategory, mapName: String, title: String, prizePool: Long, entryStake: Long, rulesBn: String, rulesEn: String) -> Unit,
    onSetChallengeRoom: (challenge: Challenge, roomId: String, roomPass: String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var tab by remember { mutableStateOf("ACTIVE") }
    var showCreate by remember { mutableStateOf(false) }
    var roomTarget by remember { mutableStateOf<Challenge?>(null) }
    var roomIdInput by remember { mutableStateOf("") }
    var roomPassInput by remember { mutableStateOf("") }

    val totalRevenue = revenueLogs.sumOf { it.revenueAmount }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        // Revenue hero KPI
        FZCard(borderColor = EmeraldGreen.copy(alpha = 0.55f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ChallengeCrestLogo(size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(bi(bn, "মোট 10% চ্যালেঞ্জ রেভিনিউ", "Total 10% Challenge Revenue"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    Text("৳$totalRevenue", style = FZTabularStyle.copy(fontSize = 24.sp, color = EmeraldGreen))
                    Text(bi(bn, "${revenueLogs.size} টি সেটেলড চ্যালেঞ্জ", "${revenueLogs.size} settled player challenges"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                }
                FZGradientButton(
                    text = bi(bn, "+ অ্যাডমিন", "+ Admin"),
                    height = 48.dp,
                    onClick = { showCreate = true },
                    tag = "admin_create_challenge_btn"
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "ACTIVE" to bi(bn, "চলমান", "Active"),
                "COMPLETED" to bi(bn, "সম্পন্ন", "Done"),
                "REVENUE" to bi(bn, "রেভিনিউ", "Revenue")
            ).forEach { (key, lbl) ->
                val sel = tab == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier.weight(1f).height(48.dp).clickable { tab = key }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(lbl, style = MaterialTheme.typography.labelMedium.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (tab == "REVENUE") {
            if (revenueLogs.isEmpty()) {
                EmptyStateView(
                    bi(bn, "এখনও কোনো রেভিনিউ নেই", "No Revenue Recorded Yet"),
                    bi(bn, "প্লেয়ার চ্যালেঞ্জ সেটেল হলে 10% কমিশন এখানে অটো যোগ হবে।", "Automatic 10% fees appear here once player challenges settle.")
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(revenueLogs, key = { it.id }) { rev ->
                        FZCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = EmeraldGreen, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rev.mode} • ${rev.winnerIgn.ifBlank { rev.winnerUid.take(6) }}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                                    Text(bi(bn, "পট ৳${rev.totalPot} • ফি ${rev.feePercent}%", "Pot ৳${rev.totalPot} • Fee ${rev.feePercent}%"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                }
                                Text("+৳${rev.revenueAmount}", style = FZTabularStyle.copy(fontSize = 16.sp, color = EmeraldGreen))
                            }
                        }
                    }
                }
            }
        } else {
            val list = challenges.filter {
                if (tab == "COMPLETED") it.status in listOf("COMPLETED", "CANCELED")
                else it.status in listOf("OPEN", "ACCEPTED", "CLAIM_PENDING")
            }
            if (list.isEmpty()) {
                EmptyStateView(
                    bi(bn, "কোনো চ্যালেঞ্জ নেই", "No Challenges Found"),
                    bi(bn, "নতুন অ্যাডমিন চ্যালেঞ্জ তৈরি করুন বা প্লেয়ারদের অপেক্ষা করুন।", "Create an Admin Challenge or wait for players to post one.")
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(list, key = { it.id }) { ch ->
                        FZCard(borderColor = if (ch.isAdmin) MoltenGold.copy(alpha = 0.55f) else LiveCyan.copy(alpha = 0.4f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    (if (ch.isAdmin) "ADMIN • " else "PLAYER • ") + localizedCategoryShortTag(ch.parsedMode, bn),
                                    style = MaterialTheme.typography.labelSmall.copy(color = if (ch.isAdmin) MoltenGold else LiveCyan, fontWeight = FontWeight.Bold)
                                )
                                Text(ch.status, style = FZTabularStyle.copy(fontSize = 11.sp, color = EmeraldGreen))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                            Text("${localizedMapName(ch.mapName, bn)} • ${ch.creatorIgn} vs ${ch.opponentIgn.ifBlank { "?" }}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Entry: ৳${ch.entryStake}", style = FZTabularStyle.copy(fontSize = 12.sp, color = CreamWhite))
                                Text("Win: ৳${ch.winnerPrize}", style = FZTabularStyle.copy(fontSize = 12.sp, color = MoltenGold))
                                if (!ch.isAdmin) Text("Fee: ৳${ch.platformFeeAmount} (10%)", style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen))
                            }
                            if (ch.status in listOf("ACCEPTED", "CLAIM_PENDING", "OPEN")) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        roomTarget = ch
                                        roomIdInput = ch.roomId
                                        roomPassInput = ch.roomPassword
                                    },
                                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCyan),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (ch.roomId.isNotBlank()) bi(bn, "রুম আপডেট (${ch.roomId})", "Update Room (${ch.roomId})") else bi(bn, "রুম আইডি/পাস সেট করুন", "Set Room ID / Pass"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var mode by remember { mutableStateOf(MatchCategory.LONE_WOLF) }
        var map by remember { mutableStateOf("Bermuda") }
        var title by remember { mutableStateOf("") }
        var prize by remember { mutableStateOf("500") }
        var entry by remember { mutableStateOf("50") }
        var rules by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "অ্যাডমিন স্পেশাল চ্যালেঞ্জ", "Create Admin Challenge"), color = CreamWhite) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(MatchCategory.LONE_WOLF, MatchCategory.CLASH_SQUAD, MatchCategory.BR_SQUAD, MatchCategory.CUSTOM).forEach { c ->
                            val sel = mode == c
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) FlameOrange else SlateElevated,
                                border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                                modifier = Modifier.height(48.dp).clickable { mode = c }
                            ) {
                                Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(localizedCategoryShortTag(c, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi(bn, "শিরোনাম", "Title")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_FF_MAPS.forEach { m ->
                            val sel = map == m
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) LiveCyan.copy(alpha = 0.25f) else SlateElevated,
                                border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                                modifier = Modifier.height(48.dp).clickable { map = m }
                            ) {
                                Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(localizedMapName(m, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (sel) LiveCyan else MutedGray))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = prize, onValueChange = { prize = it.filter(Char::isDigit) }, label = { Text(bi(bn, "প্রাইজ ৳", "Prize ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = entry, onValueChange = { entry = it.filter(Char::isDigit) }, label = { Text(bi(bn, "এন্ট্রি ৳", "Entry ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text(bi(bn, "বিশেষ নিয়মাবলী", "Special Rules")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "পাবলিশ", "Publish"),
                    onClick = {
                        onCreateAdminChallenge(
                            mode, map, title.ifBlank { "FZ Special ${mode.shortTag}" },
                            prize.toLongOrNull() ?: 500L, entry.toLongOrNull() ?: 0L,
                            rules, rules
                        )
                        showCreate = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showCreate = false }, modifier = Modifier.height(48.dp)) { Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray) } }
        )
    }

    roomTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { roomTarget = null },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "চ্যালেঞ্জ রুম আইডি/পাস", "Set Challenge Room"), color = CreamWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomIdInput, onValueChange = { roomIdInput = it }, label = { Text("Room ID") }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = roomPassInput, onValueChange = { roomPassInput = it }, label = { Text("Password") }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FZGradientButton(text = bi(bn, "সেন্ড করুন", "Send Room"), onClick = {
                    onSetChallengeRoom(target, roomIdInput, roomPassInput)
                    roomTarget = null
                })
            },
            dismissButton = { TextButton(onClick = { roomTarget = null }, modifier = Modifier.height(48.dp)) { Text(bi(bn, "বন্ধ", "Close"), color = MutedGray) } }
        )
    }
}

@Composable
fun AdminMatchBuilderDialog(
    editingDraft: Tournament?,
    modeTemplates: List<ModeTemplate>,
    isClone: Boolean = false,
    onSave: (
        existingId: String?,
        title: String,
        code: String,
        category: MatchCategory,
        mapName: String,
        prizePool: Long,
        perKill: Long,
        entryFee: Long,
        minPlayers: Long,
        maxPlayers: Long,
        startInHours: Long,
        hp: Long,
        limitedAmmo: Boolean,
        characterSkill: Boolean,
        roomType: String,
        roomId: String,
        roomPass: String,
        prizeHoldersCount: Int,
        prizeTiers: List<PrizeTier>,
        rulesBn: String,
        rulesEn: String,
        paymentGuideBn: String,
        paymentGuideEn: String,
        claimGuideBn: String,
        claimGuideEn: String,
        isAdminChallenge: Boolean,
        saveAsDraft: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val bn = LocalAppStrings.current.isBangla

    fun templateFor(cat: MatchCategory): ModeTemplate =
        modeTemplates.firstOrNull { it.category.equals(cat.name, ignoreCase = true) } ?: defaultModeTemplateFor(cat)

    val initCat = editingDraft?.parsedCategory ?: MatchCategory.BR_SQUAD
    val initTpl = remember(initCat, modeTemplates) { templateFor(initCat) }

    var category by remember { mutableStateOf(initCat) }
    var title by remember {
        mutableStateOf(
            if (isClone && editingDraft != null) "${editingDraft.title} (Copy)"
            else editingDraft?.title.orEmpty()
        )
    }
    var code by remember {
        mutableStateOf(
            if (isClone) "FZ${(1000..9999).random()}" else editingDraft?.matchCode.orEmpty()
        )
    }
    var mapName by remember { mutableStateOf(editingDraft?.mapName ?: "Bermuda") }
    var prizePool by remember { mutableStateOf((editingDraft?.prizePool ?: initTpl.defaultPrizePool).toString()) }
    var perKill by remember { mutableStateOf((editingDraft?.perKill ?: initTpl.defaultPerKill).toString()) }
    var entryFee by remember { mutableStateOf((editingDraft?.entryFee ?: initTpl.defaultEntryFee).toString()) }
    var minPlayers by remember { mutableStateOf((editingDraft?.minPlayers ?: initTpl.minPlayers).toString()) }
    var maxPlayers by remember { mutableStateOf((editingDraft?.maxPlayers ?: initTpl.maxPlayers).toString()) }
    var hours by remember { mutableStateOf(if (isClone) "24" else "2") }
    var hp by remember { mutableStateOf((editingDraft?.hp ?: initTpl.hp).toString()) }
    var limitedAmmo by remember { mutableStateOf(editingDraft?.limitedAmmo ?: initTpl.limitedAmmo) }
    var characterSkill by remember { mutableStateOf(editingDraft?.characterSkill ?: initTpl.characterSkill) }
    var roomType by remember { mutableStateOf(editingDraft?.roomType ?: initTpl.roomType) }
    var roomId by remember { mutableStateOf("") }
    var roomPass by remember { mutableStateOf("") }
    var isAdminChallenge by remember { mutableStateOf(editingDraft?.isAdminChallenge ?: false) }

    var holdersCount by remember { mutableIntStateOf((editingDraft?.prizeHoldersCount ?: initTpl.prizeHoldersCount).toInt().coerceIn(1, 5)) }
    val tierAmounts = remember {
        val initial = editingDraft?.resolvedPrizeTiers
            ?: buildPrizeTiers(initTpl.defaultPrizePool, initTpl.prizeHoldersCount.toInt(), initTpl.prizeSplitRatios, initTpl.winnerUnitEn, initTpl.winnerUnitBn)
        mutableStateListOf<String>().apply {
            for (i in 0 until 5) add(initial.getOrNull(i)?.amount?.toString() ?: "0")
        }
    }

    var rulesBn by remember { mutableStateOf(editingDraft?.customRulesBn?.ifBlank { initTpl.rulesBn } ?: initTpl.rulesBn) }
    var rulesEn by remember { mutableStateOf(editingDraft?.customRulesEn?.ifBlank { initTpl.rulesEn } ?: initTpl.rulesEn) }
    var payGuideBn by remember { mutableStateOf(editingDraft?.paymentGuideBn?.ifBlank { initTpl.paymentGuideBn } ?: initTpl.paymentGuideBn) }
    var payGuideEn by remember { mutableStateOf(editingDraft?.paymentGuideEn?.ifBlank { initTpl.paymentGuideEn } ?: initTpl.paymentGuideEn) }
    var claimGuideBn by remember { mutableStateOf(editingDraft?.claimGuideBn?.ifBlank { initTpl.claimGuideBn } ?: initTpl.claimGuideBn) }
    var claimGuideEn by remember { mutableStateOf(editingDraft?.claimGuideEn?.ifBlank { initTpl.claimGuideEn } ?: initTpl.claimGuideEn) }

    fun applyModeDefaults(cat: MatchCategory) {
        val tpl = templateFor(cat)
        category = cat
        prizePool = tpl.defaultPrizePool.toString()
        perKill = tpl.defaultPerKill.toString()
        entryFee = tpl.defaultEntryFee.toString()
        minPlayers = tpl.minPlayers.toString()
        maxPlayers = tpl.maxPlayers.toString()
        hp = tpl.hp.toString()
        limitedAmmo = tpl.limitedAmmo
        characterSkill = tpl.characterSkill
        roomType = tpl.roomType
        holdersCount = tpl.prizeHoldersCount.toInt().coerceIn(1, 5)
        val built = buildPrizeTiers(tpl.defaultPrizePool, holdersCount, tpl.prizeSplitRatios, tpl.winnerUnitEn, tpl.winnerUnitBn)
        for (i in 0 until 5) tierAmounts[i] = built.getOrNull(i)?.amount?.toString() ?: "0"
        rulesBn = tpl.rulesBn
        rulesEn = tpl.rulesEn
        payGuideBn = tpl.paymentGuideBn
        payGuideEn = tpl.paymentGuideEn
        claimGuideBn = tpl.claimGuideBn
        claimGuideEn = tpl.claimGuideEn
    }

    fun recalcTiers(newCount: Int, pool: Long) {
        val tpl = templateFor(category)
        val built = buildPrizeTiers(pool, newCount, defaultSplitRatios(newCount), tpl.winnerUnitEn, tpl.winnerUnitBn)
        for (i in 0 until 5) tierAmounts[i] = built.getOrNull(i)?.amount?.toString() ?: "0"
    }

    val tierTotal = (0 until holdersCount).sumOf { tierAmounts[it].toLongOrNull() ?: 0L }
    val tplNow = templateFor(category)

    fun submit(asDraft: Boolean) {
        val tiers = (0 until holdersCount).map { idx ->
            val rank = (idx + 1).toLong()
            PrizeTier(
                rank = rank,
                labelEn = "${rank}${when(rank){1L->"st";2L->"nd";3L->"rd";else->"th"}} ${tplNow.winnerUnitEn}",
                labelBn = "${when(rank){1L->"১ম";2L->"২য়";3L->"৩য়";4L->"৪র্থ";else->"৫ম"}} ${tplNow.winnerUnitBn}",
                amount = tierAmounts[idx].toLongOrNull() ?: 0L
            )
        }
        onSave(
            if (isClone) null else editingDraft?.id,
            title.ifBlank { "${category.label} Match" },
            code,
            category,
            mapName,
            (prizePool.toLongOrNull() ?: tierTotal).coerceAtLeast(0L),
            (perKill.toLongOrNull() ?: 0L).coerceAtLeast(0L),
            (entryFee.toLongOrNull() ?: 0L).coerceAtLeast(0L),
            (minPlayers.toLongOrNull() ?: tplNow.minPlayers).coerceAtLeast(2L),
            (maxPlayers.toLongOrNull() ?: tplNow.maxPlayers).coerceAtLeast(2L),
            (hours.toLongOrNull() ?: 2L).coerceAtLeast(1L),
            (hp.toLongOrNull() ?: 200L),
            limitedAmmo,
            characterSkill,
            roomType,
            roomId,
            roomPass,
            holdersCount,
            tiers,
            rulesBn,
            rulesEn,
            payGuideBn,
            payGuideEn,
            claimGuideBn,
            claimGuideEn,
            isAdminChallenge,
            asDraft
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Text(
                when {
                    isClone -> bi(bn, "ম্যাচ ক্লোন করুন (নতুন সময়)", "Clone Match (New Slot)")
                    editingDraft != null -> bi(bn, "ড্রাফট এডিট করুন", "Edit Draft Match")
                    else -> bi(bn, "নতুন ম্যাচ / ড্রাফট তৈরি", "Create Match / Draft")
                },
                color = CreamWhite
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(bi(bn, "১. গেম মোড (ডিফল্ট অটো-ফিল হবে)", "1. Mode (Auto-fills permanent defaults)"), style = MaterialTheme.typography.labelSmall, color = MoltenGold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MatchCategory.entries.forEach { cat ->
                        val sel = category == cat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) FlameOrange else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                            modifier = Modifier.height(48.dp).clickable { applyModeDefaults(cat) }
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(localizedCategoryShortTag(cat, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi(bn, "ম্যাচ শিরোনাম", "Match Title")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hours, onValueChange = { hours = it.filter(Char::isDigit) }, label = { Text(bi(bn, "ঘণ্টা পরে", "Start (hrs)")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("2" to "+2h", "6" to "+6h", "24" to "+24h", "48" to "+48h").forEach { (valH, lbl) ->
                        val sel = hours == valH
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) MoltenGold.copy(alpha = 0.22f) else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) MoltenGold else SlateBorder),
                            modifier = Modifier.height(48.dp).weight(1f).clip(RoundedCornerShape(8.dp)).clickable { hours = valH }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) MoltenGold else MutedGray, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALL_FF_MAPS.forEach { m ->
                        val sel = mapName == m
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) LiveCyan.copy(alpha = 0.24f) else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                            modifier = Modifier.height(48.dp).clickable { mapName = m }
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(localizedMapName(m, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (sel) LiveCyan else MutedGray))
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prizePool,
                        onValueChange = {
                            val v = it.filter(Char::isDigit)
                            prizePool = v
                            v.toLongOrNull()?.let { p -> recalcTiers(holdersCount, p) }
                        },
                        label = { Text(bi(bn, "মোট প্রাইজ ৳", "Prize Pool ৳")) },
                        colors = claimsFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = perKill, onValueChange = { perKill = it.filter(Char::isDigit) }, label = { Text(bi(bn, "পার কিল ৳", "Per Kill ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter(Char::isDigit) }, label = { Text(bi(bn, "এন্ট্রি ৳", "Entry ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minPlayers, onValueChange = { minPlayers = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বনিম্ন প্লেয়ার", "Min Players")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxPlayers, onValueChange = { maxPlayers = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বোচ্চ প্লেয়ার", "Max Players")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                }

                Text(bi(bn, "২. প্রাইজ হোল্ডার সংখ্যা (সর্বোচ্চ 5)", "2. Prize Holders (Up to 5 Winners / Teams)"), style = MaterialTheme.typography.labelSmall, color = MoltenGold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    (1..5).forEach { cnt ->
                        val sel = holdersCount == cnt
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) MoltenGold.copy(alpha = 0.28f) else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) MoltenGold else SlateBorder),
                            modifier = Modifier.weight(1f).height(48.dp).clickable {
                                holdersCount = cnt
                                recalcTiers(cnt, prizePool.toLongOrNull() ?: tierTotal)
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$cnt", style = FZTabularStyle.copy(color = if (sel) MoltenGold else MutedGray, fontSize = 15.sp))
                            }
                        }
                    }
                }
                for (i in 0 until holdersCount) {
                    OutlinedTextField(
                        value = tierAmounts[i],
                        onValueChange = { tierAmounts[i] = it.filter(Char::isDigit) },
                        label = { Text(bi(bn, "#${i + 1} ${tplNow.winnerUnitBn} প্রাইজ (৳)", "#${i + 1} ${tplNow.winnerUnitEn} Prize (৳)")) },
                        colors = claimsFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldGreen.copy(alpha = 0.14f), border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        bi(bn, "প্লেসমেন্ট প্রাইজ মোট: ৳$tierTotal • পার কিল: ৳${perKill.ifBlank { "0" }}", "Total Tier Pool: ৳$tierTotal • Per Kill: ৳${perKill.ifBlank { "0" }}"),
                        style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { isAdminChallenge = !isAdminChallenge }) {
                    Checkbox(checked = isAdminChallenge, onCheckedChange = { isAdminChallenge = it }, colors = CheckboxDefaults.colors(checkedColor = FlameOrange))
                    Text(bi(bn, "স্পেশাল অ্যাডমিন চ্যালেঞ্জ হিসেবে চিহ্নিত করুন", "Mark as Featured Admin Challenge"), style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                }

                OutlinedTextField(value = rulesBn, onValueChange = { rulesBn = it }, label = { Text(bi(bn, "ম্যাচ রুলস (বাংলা)", "Match Rules (Bangla)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rulesEn, onValueChange = { rulesEn = it }, label = { Text(bi(bn, "ম্যাচ রুলস (ইংরেজি)", "Match Rules (English)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = payGuideBn, onValueChange = { payGuideBn = it }, label = { Text(bi(bn, "পেমেন্ট গাইড (বাংলা)", "Payment Guide (Bangla)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = claimGuideBn, onValueChange = { claimGuideBn = it }, label = { Text(bi(bn, "প্রাইজ ক্লেইম গাইড (বাংলা)", "Claim Guide (Bangla)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Room ID") }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = roomPass, onValueChange = { roomPass = it }, label = { Text("Password") }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { submit(asDraft = true) },
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MoltenGold),
                    modifier = Modifier.height(48.dp).testTag("save_draft_match_btn")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bi(bn, "ড্রাফট", "Draft"))
                }
                FZGradientButton(
                    text = bi(bn, "পাবলিশ", "Publish"),
                    leadingIcon = Icons.Rounded.Add,
                    onClick = { submit(asDraft = false) },
                    tag = "publish_match_btn"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray)
            }
        }
    )
}

@Composable
fun AdminModeDefaultsPanel(
    modeTemplates: List<ModeTemplate>,
    onSaveTemplate: (ModeTemplate) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var selectedCat by remember { mutableStateOf(MatchCategory.BR_SQUAD) }
    val current = remember(selectedCat, modeTemplates) {
        modeTemplates.firstOrNull { it.category.equals(selectedCat.name, ignoreCase = true) }
            ?: defaultModeTemplateFor(selectedCat)
    }

    var minP by remember(current) { mutableStateOf(current.minPlayers.toString()) }
    var maxP by remember(current) { mutableStateOf(current.maxPlayers.toString()) }
    var holders by remember(current) { mutableIntStateOf(current.prizeHoldersCount.toInt().coerceIn(1, 5)) }
    var fee by remember(current) { mutableStateOf(current.defaultEntryFee.toString()) }
    var prize by remember(current) { mutableStateOf(current.defaultPrizePool.toString()) }
    var kill by remember(current) { mutableStateOf(current.defaultPerKill.toString()) }
    var rulesBn by remember(current) { mutableStateOf(current.rulesBn) }
    var rulesEn by remember(current) { mutableStateOf(current.rulesEn) }
    var payBn by remember(current) { mutableStateOf(current.paymentGuideBn) }
    var payEn by remember(current) { mutableStateOf(current.paymentGuideEn) }
    var claimBn by remember(current) { mutableStateOf(current.claimGuideBn) }
    var claimEn by remember(current) { mutableStateOf(current.claimGuideEn) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            bi(bn, "প্রতি মোডের স্থায়ী ডিফল্ট রুলস, সর্বনিম্ন প্লেয়ার ও প্রাইজ হোল্ডার সেট করুন।", "Configure permanent default rules, min players, and prize holders per mode."),
            style = MaterialTheme.typography.bodySmall,
            color = MutedGray
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MatchCategory.entries.forEach { cat ->
                val sel = selectedCat == cat
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier.height(48.dp).clickable { selectedCat = cat }
                ) {
                    Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text(localizedCategoryLabel(cat, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        FZCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Settings, null, tint = FlameOrange, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(localizedCategoryLabel(selectedCat, bn), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = minP, onValueChange = { minP = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বনিম্ন", "Min")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = maxP, onValueChange = { maxP = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বোচ্চ", "Max")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = prize, onValueChange = { prize = it.filter(Char::isDigit) }, label = { Text(bi(bn, "প্রাইজ ৳", "Prize ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = kill, onValueChange = { kill = it.filter(Char::isDigit) }, label = { Text(bi(bn, "পার কিল ৳", "Kill ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = fee, onValueChange = { fee = it.filter(Char::isDigit) }, label = { Text(bi(bn, "এন্ট্রি ৳", "Fee ৳")) }, colors = claimsFieldColors(), singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text(bi(bn, "ডিফল্ট প্রাইজ হোল্ডার (1–5)", "Default Prize Holders (1–5)"), style = MaterialTheme.typography.labelSmall, color = MoltenGold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                (1..5).forEach { cnt ->
                    val sel = holders == cnt
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) MoltenGold.copy(alpha = 0.25f) else SlateElevated,
                        border = BorderStroke(1.dp, if (sel) MoltenGold else SlateBorder),
                        modifier = Modifier.weight(1f).height(48.dp).clickable { holders = cnt }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$cnt", style = FZTabularStyle.copy(color = if (sel) MoltenGold else MutedGray))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = rulesBn, onValueChange = { rulesBn = it }, label = { Text(bi(bn, "রুলস (বাংলা)", "Rules (BN)")) }, colors = claimsFieldColors(), minLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = rulesEn, onValueChange = { rulesEn = it }, label = { Text(bi(bn, "রুলস (ইংরেজি)", "Rules (EN)")) }, colors = claimsFieldColors(), minLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = payBn, onValueChange = { payBn = it }, label = { Text(bi(bn, "পেমেন্ট গাইড (বাংলা)", "Payment Guide (BN)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = payEn, onValueChange = { payEn = it }, label = { Text(bi(bn, "পেমেন্ট গাইড (ইংরেজি)", "Payment Guide (EN)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = claimBn, onValueChange = { claimBn = it }, label = { Text(bi(bn, "ক্লেইম গাইড (বাংলা)", "Claim Guide (BN)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = claimEn, onValueChange = { claimEn = it }, label = { Text(bi(bn, "ক্লেইম গাইড (ইংরেজি)", "Claim Guide (EN)")) }, colors = claimsFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            FZGradientButton(
                text = bi(bn, "স্থায়ী ডিফল্ট সংরক্ষণ করুন", "Save Permanent Mode Defaults"),
                leadingIcon = Icons.Rounded.Save,
                onClick = {
                    val safeMin = (minP.toLongOrNull() ?: current.minPlayers).coerceAtLeast(2L)
                    onSaveTemplate(
                        current.copy(
                            category = selectedCat.name,
                            minPlayers = safeMin,
                            maxPlayers = (maxP.toLongOrNull() ?: current.maxPlayers).coerceAtLeast(safeMin),
                            prizeHoldersCount = holders.toLong(),
                            prizeSplitRatios = defaultSplitRatios(holders),
                            defaultEntryFee = (fee.toLongOrNull() ?: current.defaultEntryFee).coerceAtLeast(0L),
                            defaultPrizePool = (prize.toLongOrNull() ?: current.defaultPrizePool).coerceAtLeast(0L),
                            defaultPerKill = (kill.toLongOrNull() ?: current.defaultPerKill).coerceAtLeast(0L),
                            rulesBn = rulesBn,
                            rulesEn = rulesEn,
                            paymentGuideBn = payBn,
                            paymentGuideEn = payEn,
                            claimGuideBn = claimBn,
                            claimGuideEn = claimEn
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}
