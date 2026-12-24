package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.Dispute
import com.example.data.FraudSeverity
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.PlatformRevenue
import com.example.data.Ticket
import com.example.data.Tournament
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.data.VictoryClaim
import com.example.data.WalletTransaction
import com.example.data.bi
import com.example.data.detectFraudAlerts
import com.example.data.localizedCategoryShortTag
import com.example.data.localizedRole
import com.example.data.localizedTicketStatus
import com.example.data.localizedTxMethod
import com.example.data.localizedTxType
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
internal fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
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
fun AdminOverviewPanel(
    users: List<UserProfile>,
    tournaments: List<Tournament>,
    transactions: List<WalletTransaction>,
    platformRevenue: List<PlatformRevenue> = emptyList(),
    victoryClaims: List<VictoryClaim> = emptyList()
) {
    val bn = LocalAppStrings.current.isBangla
    var range by remember { mutableStateOf("7D") }
    val now = remember { System.currentTimeMillis() }
    val cutoff = remember(range, now) {
        when (range) {
            "7D" -> now - 7L * 24L * 3600_000L
            "30D" -> now - 30L * 24L * 3600_000L
            else -> 0L
        }
    }
    val scopedTx = remember(transactions, cutoff) {
        if (cutoff == 0L) transactions else transactions.filter { (it.createdAt?.toDate()?.time ?: now) >= cutoff }
    }
    val scopedRev = remember(platformRevenue, cutoff) {
        if (cutoff == 0L) platformRevenue else platformRevenue.filter { (it.createdAt?.toDate()?.time ?: now) >= cutoff }
    }
    val pendingDeposits = transactions.count { it.parsedType == TxType.DEPOSIT && it.parsedStatus == TxStatus.PENDING }
    val pendingWithdraws = transactions.count { it.parsedType == TxType.WITHDRAWAL && it.parsedStatus == TxStatus.PENDING }
    val entryRevenue = scopedTx.filter { it.parsedType == TxType.ENTRY_FEE }.sumOf { it.amount }
    val challengeFeeRevenue = scopedRev.sumOf { it.revenueAmount }
    val totalPayouts = scopedTx.filter { it.parsedType in listOf(TxType.WINNING, TxType.WITHDRAWAL) && it.parsedStatus in listOf(TxStatus.PAID, TxStatus.COMPLETED) }.sumOf { it.amount }
    val netProfit = ((entryRevenue + challengeFeeRevenue) - totalPayouts).coerceAtLeast(0L)

    val avgFillPct = remember(tournaments) {
        val active = tournaments.filter { it.maxPlayers > 0L && it.status != "DRAFT" }
        if (active.isEmpty()) 0 else (active.sumOf { (it.joinedCount * 100.0 / it.maxPlayers).coerceAtMost(100.0) } / active.size).toInt()
    }
    val avgPrize = remember(tournaments) {
        val live = tournaments.filter { it.status != "DRAFT" }
        if (live.isEmpty()) 0L else live.sumOf { it.prizePool } / live.size
    }
    val claimApprovalPct = remember(victoryClaims) {
        val reviewed = victoryClaims.filter { it.status in listOf("APPROVED", "REJECTED") }
        if (reviewed.isEmpty()) 100 else (reviewed.count { it.status == "APPROVED" } * 100) / reviewed.size
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Range selector pills
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "7D" to bi(bn, "৭ দিন", "7 DAYS"),
                "30D" to bi(bn, "৩০ দিন", "30 DAYS"),
                "ALL" to bi(bn, "সর্বমোট", "ALL TIME")
            ).forEach { (key, label) ->
                val sel = range == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { range = key }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile(bi(bn, "মোট ইউজার", "Total Users"), users.size.toString(), LiveCyan, Modifier.weight(1f))
            KpiTile(bi(bn, "সক্রিয় রুম", "Active Rooms"), tournaments.count { it.status in listOf("UPCOMING", "LIVE") }.toString(), FlameOrange, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile(bi(bn, "পেন্ডিং ডিপোজিট", "Pending Dep."), pendingDeposits.toString(), MoltenGold, Modifier.weight(1f))
            KpiTile(bi(bn, "পেন্ডিং উইথড্র", "Pending W/D"), pendingWithdraws.toString(), AlertRed, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile(bi(bn, "এন্ট্রি আয়", "Entry Revenue"), "৳$entryRevenue", EmeraldGreen, Modifier.weight(1f))
            KpiTile(bi(bn, "১০% চ্যালেঞ্জ ফি", "10% Chall. Fee"), "৳$challengeFeeRevenue", LiveCyan, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile(bi(bn, "মোট পে-আউট", "Total Payouts"), "৳$totalPayouts", AlertRed.copy(alpha = 0.9f), Modifier.weight(1f))
            KpiTile(bi(bn, "নিট লাভ", "Net Profit"), "৳$netProfit", MoltenGold, Modifier.weight(1f))
        }

        // Health KPIs strip
        FZCard(borderColor = LiveCyan.copy(alpha = 0.35f)) {
            Text(bi(bn, "অ্যারেনা হেলথ সূচক", "ARENA HEALTH METRICS"), style = MaterialTheme.typography.titleSmall, color = LiveCyan)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$avgFillPct%", style = FZTabularStyle.copy(fontSize = 18.sp, color = EmeraldGreen))
                    Text(bi(bn, "ফিল রেট", "Fill Rate"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("৳$avgPrize", style = FZTabularStyle.copy(fontSize = 18.sp, color = MoltenGold))
                    Text(bi(bn, "গড় প্রাইজ", "Avg Prize"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$claimApprovalPct%", style = FZTabularStyle.copy(fontSize = 18.sp, color = LiveCyan))
                    Text(bi(bn, "ক্লেইম অনুমোদন", "Claim Pass"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                }
            }
        }

        // Real 7-Day Revenue vs Payouts Chart computed strictly from Firestore transactions
        val chartPoints = remember(transactions) {
            com.example.ui.computeLast7DaysAnalytics(transactions)
        }
        val maxVal = remember(chartPoints) {
            chartPoints.maxOfOrNull { maxOf(it.revenue, it.payout) } ?: 0f
        }
        FZCard {
            Text(bi(bn, "৭ দিনের আয় বনাম পে-আউট (লাইভ)", "7-DAY REVENUE VS PAYOUTS (LIVE)"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
            Spacer(Modifier.height(10.dp))
            if (maxVal <= 0f) {
                Text(
                    bi(bn, "গত ৭ দিনে কোনো অনুমোদিত লেনদেন নেই। রিয়েল ডেটা আসার সাথে সাথে চার্ট আপডেট হবে।", "No settled transactions in the last 7 days. The chart updates automatically with live data."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    val barGroupW = size.width / 7f
                    chartPoints.forEachIndexed { i, pt ->
                        val gx = i * barGroupW + barGroupW * 0.18f
                        val bw = barGroupW * 0.28f
                        val rh = (pt.revenue / maxVal).coerceIn(0f, 1f) * size.height
                        val ph = (pt.payout / maxVal).coerceIn(0f, 1f) * size.height
                        if (rh > 0f) {
                            drawRoundRect(
                                color = FlameOrange,
                                topLeft = Offset(gx, size.height - rh),
                                size = Size(bw, rh),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                        if (ph > 0f) {
                            drawRoundRect(
                                color = LiveCyan,
                                topLeft = Offset(gx + bw + 4f, size.height - ph),
                                size = Size(bw, ph),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    chartPoints.forEach { pt ->
                        Text(pt.dayLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MutedGray)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("■ ${bi(bn, "আয়", "Revenue")}", style = MaterialTheme.typography.labelSmall.copy(color = FlameOrange))
                Text("■ ${bi(bn, "পে-আউট", "Payouts")}", style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan))
            }
        }

        // Live Match Fill-Rate Bars
        FZCard {
            Text(bi(bn, "লাইভ ম্যাচ ফিল-রেট", "LIVE MATCH FILL-RATES"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
            Spacer(Modifier.height(8.dp))
            if (tournaments.isEmpty()) {
                Text(bi(bn, "এখনও কোনো টুর্নামেন্ট তৈরি করা হয়নি।", "No tournaments created yet."), style = MaterialTheme.typography.bodySmall, color = MutedGray)
            } else {
                tournaments.take(8).forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(m.matchCode, style = FZTabularStyle.copy(fontSize = 11.5.sp, color = CreamWhite), modifier = Modifier.width(62.dp))
                        Box(modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(SlateElevated)) {
                            Box(
                                modifier = Modifier.fillMaxWidth(m.fillRatio).height(8.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (m.belowMin) MoltenGold else EmeraldGreen)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("${m.joinedCount}/${m.maxPlayers}", style = FZTabularStyle.copy(fontSize = 11.sp, color = MutedGray), modifier = Modifier.width(46.dp))
                    }
                }
            }
        }

        // Mode Revenue Breakdown
        val modeBreakdown = remember(tournaments) {
            tournaments.filter { it.status != "DRAFT" }
                .groupBy { it.parsedCategory }
                .mapValues { (_, list) -> list.sumOf { it.entryFee * it.joinedCount } }
                .entries.sortedByDescending { it.value }
        }
        val maxModeRev = (modeBreakdown.maxOfOrNull { it.value } ?: 0L).coerceAtLeast(1L)
        if (modeBreakdown.isNotEmpty()) {
            FZCard(borderColor = FlameOrange.copy(alpha = 0.35f)) {
                Text(bi(bn, "মোড অনুযায়ী আয় বিশ্লেষণ", "MODE REVENUE BREAKDOWN"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                Spacer(Modifier.height(8.dp))
                modeBreakdown.forEach { (cat, amt) ->
                    val ratio = (amt.toFloat() / maxModeRev.toFloat()).coerceIn(0f, 1f)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            localizedCategoryShortTag(cat, bn),
                            style = MaterialTheme.typography.labelSmall.copy(color = CreamWhite, fontWeight = FontWeight.Bold),
                            modifier = Modifier.width(78.dp),
                            maxLines = 1
                        )
                        Box(modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(SlateElevated)) {
                            Box(
                                modifier = Modifier.fillMaxWidth(ratio).height(10.dp).clip(RoundedCornerShape(5.dp)).background(FlameOrange)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("৳$amt", style = FZTabularStyle.copy(fontSize = 11.sp, color = MoltenGold), modifier = Modifier.width(64.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, color: Color, modifier: Modifier) {
    FZCard(modifier = modifier, borderColor = color.copy(alpha = 0.35f)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray)
        Spacer(Modifier.height(3.dp))
        Text(value, style = FZTabularStyle.copy(fontSize = 22.sp, color = color))
    }
}

@Composable
fun AdminPaymentsQueuePanel(
    transactions: List<WalletTransaction>,
    onReview: (WalletTransaction, Boolean, String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var zoomSs by remember { mutableStateOf<String?>(null) }
    var rejectTarget by remember { mutableStateOf<WalletTransaction?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    val pending = transactions.filter { it.parsedStatus == TxStatus.PENDING }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${bi(bn, "পেন্ডিং কিউ", "Pending Queue")} (${pending.size})", style = MaterialTheme.typography.titleMedium, color = MoltenGold)
        if (pending.isEmpty()) {
            FZCard { Text(bi(bn, "কিউ খালি! কোনো পেন্ডিং ডিপোজিট, উইথড্র বা ডায়মন্ড অর্ডার নেই।", "Queue clear! No pending deposits, withdrawals, or diamond orders."), style = MaterialTheme.typography.bodySmall, color = EmeraldGreen) }
        }
        pending.forEach { tx ->
            FZCard(borderColor = MoltenGold.copy(alpha = 0.5f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${localizedTxType(tx.type, bn)} • ${localizedTxMethod(tx.method, bn)}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                    Text("৳${tx.amount}", style = FZTabularStyle.copy(fontSize = 19.sp, color = MoltenGold))
                }
                Text("${bi(bn, "প্লেয়ার", "Player")}: ${tx.userIgn} • ${bi(bn, "প্রেরক", "Sender")}: ${tx.senderNumber.ifBlank { tx.userPhone }}", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                if (tx.trxId.isNotBlank()) Text("TrxID: ${tx.trxId}", style = FZTabularStyle.copy(fontSize = 12.sp, color = LiveCyan))
                if (tx.diamondPack.isNotBlank()) Text("${bi(bn, "প্যাক", "Pack")}: ${tx.diamondPack} -> UID ${tx.ffUid}", style = MaterialTheme.typography.bodySmall, color = LiveCyan)

                if (tx.screenshotData.isNotBlank()) {
                    val bmp = remember(tx.screenshotData) { ImageCompressor.decodeDataUri(tx.screenshotData) }
                    bmp?.let {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                                .clickable { zoomSs = tx.screenshotData }
                        ) {
                            Image(it.asImageBitmap(), bi(bn, "প্রমাণ", "Proof"), contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ZoomIn, null, tint = CreamWhite, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(bi(bn, "বড় করে দেখুন", "Zoom SS"), style = MaterialTheme.typography.labelSmall, color = CreamWhite)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FZGradientButton(
                        text = bi(bn, "অনুমোদন", "APPROVE"),
                        leadingIcon = Icons.Rounded.Check,
                        height = 40.dp,
                        onClick = { onReview(tx, true, "") },
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(EmeraldGreen, LiveCyan)),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { rejectTarget = tx; rejectReason = "" },
                        border = BorderStroke(1.dp, AlertRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = AlertRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(bi(bn, "বাতিল", "REJECT"), color = AlertRed)
                    }
                }
            }
        }
    }

    zoomSs?.let { ZoomableImageDialog(it, bi(bn, "পেমেন্ট প্রুফ স্ক্রিনশট", "Payment Proof Screenshot")) { zoomSs = null } }
    rejectTarget?.let { tx ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "বাতিলের কারণ আবশ্যক", "Reject Reason Required"), color = CreamWhite) },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text(bi(bn, "যেমন: TrxID পাওয়া যায়নি / ঝাপসা স্ক্রিনশট", "e.g., TrxID not received / blurry SS")) },
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (rejectReason.isNotBlank()) {
                        onReview(tx, false, rejectReason)
                        rejectTarget = null
                    }
                }) { Text(bi(bn, "বাতিল নিশ্চিত করুন", "Confirm Reject"), color = AlertRed) }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text(bi(bn, "বন্ধ করুন", "Cancel"), color = MutedGray) } }
        )
    }
}

@Composable
fun AdminPaymentConfigPanel(
    settings: AppSettings,
    onSave: (AppSettings) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var bkash by remember(settings.bkashNumber) { mutableStateOf(settings.bkashNumber) }
    var bkashType by remember(settings.bkashType) { mutableStateOf(settings.bkashType) }
    var nagad by remember(settings.nagadNumber) { mutableStateOf(settings.nagadNumber) }
    var nagadType by remember(settings.nagadType) { mutableStateOf(settings.nagadType) }
    var rocket by remember(settings.rocketNumber) { mutableStateOf(settings.rocketNumber) }
    var upay by remember(settings.upayNumber) { mutableStateOf(settings.upayNumber) }
    var instructions by remember(settings.paymentInstructions) { mutableStateOf(settings.paymentInstructions) }
    var autoGateway by remember(settings.autoGatewayEnabled) { mutableStateOf(settings.autoGatewayEnabled) }
    var provider by remember(settings.gatewayProvider) { mutableStateOf(settings.gatewayProvider) }
    var minDep by remember(settings.minDeposit) { mutableStateOf(settings.minDeposit.toString()) }
    var maxDep by remember(settings.maxDeposit) { mutableStateOf(settings.maxDeposit.toString()) }
    var minWd by remember(settings.minWithdraw) { mutableStateOf(settings.minWithdraw.toString()) }
    var maxWd by remember(settings.maxWithdraw) { mutableStateOf(settings.maxWithdraw.toString()) }
    var wdFee by remember(settings.withdrawFeePercent) { mutableStateOf(settings.withdrawFeePercent.toString()) }
    var refBonus by remember(settings.referralBonus) { mutableStateOf(settings.referralBonus.toString()) }
    val c = adminFieldColors()

    FZCard {
        Text(bi(bn, "লাইভ পেমেন্ট নম্বর ও সীমা", "LIVE RECEIVING NUMBERS & LIMITS"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = bkash, onValueChange = { bkash = it }, label = { Text("${bi(bn, "বিকাশ নম্বর", "bKash Number")} ($bkashType)") }, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = nagad, onValueChange = { nagad = it }, label = { Text("${bi(bn, "নগদ নম্বর", "Nagad Number")} ($nagadType)") }, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = rocket, onValueChange = { rocket = it }, label = { Text(bi(bn, "রকেট নম্বর", "Rocket Number")) }, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = upay, onValueChange = { upay = it }, label = { Text(bi(bn, "উপায় নম্বর (ঐচ্ছিক)", "Upay Number (optional)")) }, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(minDep, { minDep = it.filter(Char::isDigit) }, label = { Text(bi(bn, "ন্যূনতম ডিপো৳", "Min Dep৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
            OutlinedTextField(maxDep, { maxDep = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বোচ্চ ডিপো৳", "Max Dep৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(minWd, { minWd = it.filter(Char::isDigit) }, label = { Text(bi(bn, "ন্যূনতম উইথড্র৳", "Min W/D৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
            OutlinedTextField(maxWd, { maxWd = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বোচ্চ উইথড্র৳", "Max W/D৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(wdFee, { wdFee = it.filter(Char::isDigit) }, label = { Text(bi(bn, "উইথড্র ফি %", "Fee %")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
            OutlinedTextField(refBonus, { refBonus = it.filter(Char::isDigit) }, label = { Text(bi(bn, "রেফার বোনাস৳", "Ref Bonus৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = c, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(bi(bn, "পেমেন্ট নির্দেশনা", "Payment Instructions")) }, minLines = 2, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(bi(bn, "ভবিষ্যৎ অটো-গেটওয়ে মোড", "Future Auto-Gateway Mode"), style = MaterialTheme.typography.titleSmall, color = LiveCyan)
                Text(bi(bn, "বিকাশ/নগদ API, SSLCommerz বা UddoktaPay-এর জন্য প্রস্তুত", "Toggle ready for bKash/Nagad API, SSLCommerz, or UddoktaPay"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
            }
            Switch(checked = autoGateway, onCheckedChange = { autoGateway = it }, colors = SwitchDefaults.colors(checkedTrackColor = LiveCyan))
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text(bi(bn, "গেটওয়ে প্রোভাইডার নাম", "Gateway Provider Label")) }, colors = c, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        FZGradientButton(
            text = bi(bn, "পেমেন্ট সেটিংস লাইভ সংরক্ষণ করুন", "SAVE PAYMENT CONFIG LIVE"),
            onClick = {
                onSave(
                    settings.copy(
                        bkashNumber = bkash, bkashType = bkashType,
                        nagadNumber = nagad, nagadType = nagadType,
                        rocketNumber = rocket, upayNumber = upay,
                        minDeposit = minDep.toLongOrNull() ?: 50L,
                        maxDeposit = maxDep.toLongOrNull() ?: 10000L,
                        minWithdraw = minWd.toLongOrNull() ?: 100L,
                        maxWithdraw = maxWd.toLongOrNull() ?: 20000L,
                        withdrawFeePercent = wdFee.toLongOrNull()?.coerceIn(0L, 30L) ?: 0L,
                        referralBonus = refBonus.toLongOrNull() ?: 0L,
                        paymentInstructions = instructions,
                        autoGatewayEnabled = autoGateway, gatewayProvider = provider
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AdminUsersAndLogsPanel(
    users: List<UserProfile>,
    disputes: List<Dispute>,
    tickets: List<Ticket>,
    auditLogs: List<AuditLog>,
    victoryClaims: List<VictoryClaim> = emptyList(),
    onToggleBan: (UserProfile, Boolean, String) -> Unit,
    onToggleHost: (UserProfile, Boolean) -> Unit,
    onAdjustBalance: (UserProfile, Long, String) -> Unit,
    onReplyTicket: (Ticket, String) -> Unit,
    onResolveDispute: (Dispute, String, String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var search by remember { mutableStateOf("") }
    var showAlertsExpanded by remember { mutableStateOf(true) }
    var adjustTarget by remember { mutableStateOf<UserProfile?>(null) }
    var adjustAmt by remember { mutableStateOf("50") }
    var adjustReason by remember { mutableStateOf("") }

    // Automated Fraud-Check Alert Engine
    val fraudAlerts = remember(users, victoryClaims) {
        detectFraudAlerts(users, victoryClaims)
    }
    val flaggedUids = remember(fraudAlerts) {
        fraudAlerts.flatMap { it.affectedUsers }.map { it.userId }.toSet()
    }

    val filtered = users.filter {
        val q = search.trim().lowercase()
        q.isEmpty() || it.ign.lowercase().contains(q) || it.ffUid.contains(q) || it.email.lowercase().contains(q) || it.phone.contains(q) || it.deviceId.lowercase().contains(q)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Automated Risk Alerts Card Group
        FZCard(
            borderColor = if (fraudAlerts.any { it.severity == FraudSeverity.HIGH }) AlertRed.copy(alpha = 0.7f)
            else if (fraudAlerts.isNotEmpty()) MoltenGold.copy(alpha = 0.6f)
            else EmeraldGreen.copy(alpha = 0.4f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAlertsExpanded = !showAlertsExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (fraudAlerts.any { it.severity == FraudSeverity.HIGH }) AlertRed else if (fraudAlerts.isNotEmpty()) MoltenGold else EmeraldGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            bi(bn, "লাইভ ফ্রড-চেক অ্যালার্ট (${fraudAlerts.size})", "LIVE FRAUD-CHECK ALERTS (${fraudAlerts.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamWhite
                        )
                        Text(
                            if (fraudAlerts.isEmpty()) bi(bn, "কোনো সন্দেহজনক অ্যাকাউন্ট পাওয়া যায়নি", "All accounts pass automated risk checks")
                            else bi(bn, "একই ডিভাইস/UID/পেমেন্ট নম্বর বা অস্বাভাবিক ক্লেইম শনাক্ত", "Duplicate device, UID, wallet, rapid claims or win-rate spikes"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray
                        )
                    }
                }
                Text(
                    if (showAlertsExpanded) "▲" else "▼",
                    color = MutedGray,
                    fontSize = 12.sp
                )
            }
            if (showAlertsExpanded && fraudAlerts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fraudAlerts.forEach { alert ->
                        val sevColor = if (alert.severity == FraudSeverity.HIGH) AlertRed else MoltenGold
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = sevColor.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, sevColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        if (bn) alert.titleBn else alert.titleEn,
                                        style = MaterialTheme.typography.labelLarge.copy(color = sevColor, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(shape = RoundedCornerShape(6.dp), color = sevColor.copy(alpha = 0.25f)) {
                                        Text(
                                            alert.severity.name,
                                            style = MaterialTheme.typography.labelSmall.copy(color = sevColor, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    if (bn) alert.detailBn else alert.detailEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamWhite.copy(alpha = 0.85f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    alert.affectedUsers.take(2).forEach { target ->
                                        OutlinedButton(
                                            onClick = { onToggleBan(target, !target.banned, "Fraud alert: ${alert.titleEn}") },
                                            border = BorderStroke(1.dp, sevColor.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                if (target.banned) bi(bn, "আনব্যান ${target.ign}", "Unban ${target.ign}")
                                                else bi(bn, "ব্যান ${target.ign}", "Ban ${target.ign}"),
                                                color = sevColor,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = search, onValueChange = { search = it },
            label = { Text(bi(bn, "IGN, UID, Gmail, ফোন বা ডিভাইস আইডি খুঁজুন", "Search IGN, UID, Gmail, Phone, Device ID")) },
            colors = adminFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        filtered.forEach { u ->
            val flagged = u.userId in flaggedUids
            FZCard(borderColor = if (flagged) AlertRed.copy(alpha = 0.7f) else SlateBorder) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(u.ign, style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                            if (flagged) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Warning, null, tint = AlertRed, modifier = Modifier.size(14.dp))
                                Text(" ${bi(bn, "ফ্ল্যাগড", "FLAGGED")}", style = MaterialTheme.typography.labelSmall.copy(color = AlertRed, fontWeight = FontWeight.Bold))
                            }
                        }
                        Text(
                            "UID: ${u.ffUid} • ${u.phone} • ${localizedRole(u.role, bn)} • WR ${u.winRatePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray
                        )
                        Text("${bi(bn, "ডিভাইস", "Device")}: ${u.deviceId}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { adjustTarget = u }, border = BorderStroke(1.dp, MoltenGold), modifier = Modifier.weight(1f)) {
                        Text(bi(bn, "± ব্যালেন্স", "± Balance"), color = MoltenGold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onToggleHost(u, u.role != "match_host") },
                        border = BorderStroke(1.dp, LiveCyan),
                        modifier = Modifier.weight(1f)
                    ) { Text(if (u.role == "match_host") bi(bn, "হোস্ট বাতিল", "Revoke Host") else bi(bn, "হোস্ট করুন", "Make Host"), color = LiveCyan, fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { onToggleBan(u, !u.banned, bi(bn, "অ্যাডমিন মডারেশন", "Admin moderation")) },
                        border = BorderStroke(1.dp, AlertRed),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Rounded.Block, null, tint = AlertRed, modifier = Modifier.size(13.dp))
                        Text(if (u.banned) bi(bn, "আনব্যান", "Unban") else bi(bn, "ব্যান", "Ban"), color = AlertRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    adjustTarget?.let { u ->
        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            containerColor = SlateSurface,
            title = { Text("${u.ign} ${bi(bn, "ব্যালেন্স সমন্বয়", "Balance Adjust")}", color = CreamWhite) },
            text = {
                Column {
                    OutlinedTextField(
                        value = adjustAmt, onValueChange = { adjustAmt = it },
                        label = { Text(bi(bn, "পরিমাণ (কাটতে -50 লিখুন)", "Amount (use -50 to deduct)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminFieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = adjustReason, onValueChange = { adjustReason = it },
                        label = { Text(bi(bn, "বাধ্যতামূলক কারণ", "Mandatory Reason")) },
                        colors = adminFieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val delta = adjustAmt.toLongOrNull() ?: 0L
                    if (adjustReason.isNotBlank() && delta != 0L) {
                        onAdjustBalance(u, delta, adjustReason)
                        adjustTarget = null; adjustReason = ""
                    }
                }) { Text(bi(bn, "প্রয়োগ করুন", "Apply"), color = MoltenGold) }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray) } }
        )
    }
}
