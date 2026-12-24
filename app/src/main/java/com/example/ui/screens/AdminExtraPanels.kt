package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.Dispute
import com.example.data.FZAdminRepository
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.PromoCode
import com.example.data.Registration
import com.example.data.Ticket
import com.example.data.Tournament
import com.example.data.bi
import com.example.data.localizedRegStatus
import com.example.data.localizedTicketStatus
import com.example.data.placementPointsForRank
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface

@Composable
fun AdminResultsBulkPanel(
    tournaments: List<Tournament>,
    registrations: List<Registration>,
    onBulkPublish: (Tournament, List<FZAdminRepository.BulkScoreInput>) -> Unit,
    onBuildCsv: (Tournament, List<Registration>) -> String,
    onCopiedToast: (String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    val clipboard = LocalClipboardManager.current
    val grouped = remember(registrations) { registrations.groupBy { it.tournamentId } }
    val activeTours = remember(tournaments, grouped) {
        tournaments.filter { grouped.containsKey(it.id) || it.status in listOf("LIVE", "RESULT") }
    }
    var selectedTourId by remember(activeTours) { mutableStateOf(activeTours.firstOrNull()?.id ?: "") }
    val selectedTour = activeTours.firstOrNull { it.id == selectedTourId } ?: activeTours.firstOrNull()
    val tourRegs = selectedTour?.let { grouped[it.id].orEmpty() }.orEmpty()
    var csvPreview by remember { mutableStateOf<String?>(null) }

    val rankEdits = remember(selectedTourId, tourRegs.size) { mutableStateMapOf<String, String>() }
    val killEdits = remember(selectedTourId, tourRegs.size) { mutableStateMapOf<String, String>() }
    val prizeEdits = remember(selectedTourId, tourRegs.size) { mutableStateMapOf<String, String>() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(bi(bn, "ফলাফল, পয়েন্ট ও বাল্ক পেআউট", "Results, Points & Bulk Payout"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
        if (activeTours.isEmpty()) {
            EmptyStateView(
                title = bi(bn, "এখনও কোনো ফলাফল ডেটা নেই", "No Match Results Yet"),
                subtitle = bi(bn, "প্লেয়াররা টুর্নামেন্টে জয়েন করলে এখান থেকে এক ক্লিকে স্কোর ও প্রাইজ পে করা যাবে।", "Once players join a tournament, score and bulk-pay them here.")
            )
            return
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(activeTours, key = { it.id }) { t ->
                val sel = t.id == selectedTour?.id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { selectedTourId = t.id }
                ) {
                    Text(
                        "#${t.matchCode} (${grouped[t.id]?.size ?: 0})",
                        color = if (sel) Color.White else CreamWhite,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        selectedTour?.let { tour ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FZGradientButton(
                    text = bi(bn, "সবাইকে পে ও প্রকাশ", "PAY & PUBLISH ALL"),
                    leadingIcon = Icons.Rounded.Check,
                    height = 42.dp,
                    onClick = {
                        val batch = tourRegs.mapIndexed { idx, reg ->
                            val r = (rankEdits[reg.id] ?: if (reg.rank > 0) reg.rank.toString() else (idx + 1).toString()).toLongOrNull() ?: (idx + 1).toLong()
                            val k = (killEdits[reg.id] ?: reg.kills.toString()).toLongOrNull() ?: 0L
                            val p = (prizeEdits[reg.id] ?: reg.placementPrize.toString()).toLongOrNull() ?: 0L
                            FZAdminRepository.BulkScoreInput(reg, r, k, p)
                        }
                        if (batch.isNotEmpty()) onBulkPublish(tour, batch)
                    },
                    brush = Brush.horizontalGradient(listOf(EmeraldGreen, LiveCyan)),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val csv = onBuildCsv(tour, tourRegs)
                        csvPreview = csv
                        clipboard.setText(AnnotatedString(csv))
                        onCopiedToast(bi(bn, "CSV ফলাফল কপি হয়েছে!", "CSV summary copied!"))
                    },
                    border = BorderStroke(1.dp, MoltenGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().height(42.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, bi(bn, "CSV কপি", "Copy CSV"), tint = MoltenGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", color = MoltenGold, fontSize = 12.sp)
                }
            }

            if (tourRegs.isEmpty()) {
                FZCard {
                    Text(bi(bn, "এই ম্যাচে কোনো প্লেয়ার রেজিস্ট্রেশন নেই।", "No players registered in this match yet."), color = MutedGray, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                tourRegs.sortedBy { it.slotNumber }.forEachIndexed { idx, reg ->
                    val rStr = rankEdits[reg.id] ?: if (reg.rank > 0) reg.rank.toString() else (idx + 1).toString()
                    val kStr = killEdits[reg.id] ?: reg.kills.toString()
                    val pStr = prizeEdits[reg.id] ?: reg.placementPrize.toString()
                    val rVal = rStr.toLongOrNull() ?: 0L
                    val kVal = kStr.toLongOrNull() ?: 0L
                    val pPts = placementPointsForRank(rVal)
                    val totalPts = pPts + kVal
                    val payout = (pStr.toLongOrNull() ?: 0L) + kVal * tour.perKill

                    FZCard(borderColor = if (reg.status == "COMPLETED") EmeraldGreen.copy(alpha = 0.5f) else SlateBorder) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${reg.slotNumber} ${reg.ign}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                            Text(localizedRegStatus(reg.status, bn), style = MaterialTheme.typography.labelSmall.copy(color = if (reg.status == "COMPLETED") EmeraldGreen else LiveCyan))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(rStr, { rankEdits[reg.id] = it.filter(Char::isDigit) }, label = { Text(bi(bn, "র‍্যাংক", "Rank")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1f))
                            OutlinedTextField(kStr, { killEdits[reg.id] = it.filter(Char::isDigit) }, label = { Text(bi(bn, "কিল", "Kills")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1f))
                            OutlinedTextField(pStr, { prizeEdits[reg.id] = it.filter(Char::isDigit) }, label = { Text(bi(bn, "প্রাইজ৳", "Prize৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1.2f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${bi(bn, "পয়েন্ট", "Pts")}: $totalPts ($pPts+$kVal)", style = FZTabularStyle.copy(fontSize = 12.sp, color = LiveCyan))
                            Text("${bi(bn, "পেআউট", "Pay")}: ৳$payout", style = FZTabularStyle.copy(fontSize = 13.sp, color = EmeraldGreen))
                        }
                    }
                }
            }
        }
    }

    csvPreview?.let { csv ->
        AlertDialog(
            onDismissRequest = { csvPreview = null },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "CSV ফলাফল সারাংশ", "CSV Results Summary"), color = CreamWhite) },
            text = {
                Text(csv, style = FZTabularStyle.copy(fontSize = 10.sp, color = LiveCyan))
            },
            confirmButton = { TextButton(onClick = { csvPreview = null }) { Text(bi(bn, "ঠিক আছে", "Done"), color = MoltenGold) } }
        )
    }
}

@Composable
fun AdminPromoCodesPanel(
    promoCodes: List<PromoCode>,
    onCreatePromo: (String, Long, Long, String) -> Unit,
    onTogglePromo: (PromoCode, Boolean) -> Unit,
    onDeletePromo: (String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var code by remember { mutableStateOf("") }
    var bonus by remember { mutableStateOf("25") }
    var maxUses by remember { mutableStateOf("100") }
    var note by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FZCard(borderColor = MoltenGold.copy(alpha = 0.45f)) {
            Text(bi(bn, "নতুন প্রোমো কোড তৈরি করুন", "Create Promo Code"), style = MaterialTheme.typography.titleMedium, color = MoltenGold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(code, { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } }, label = { Text(bi(bn, "কোড (যেমন: FZ50)", "Code (e.g. FZ50)")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(bonus, { bonus = it.filter(Char::isDigit) }, label = { Text(bi(bn, "বোনাস৳", "Bonus৳")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(maxUses, { maxUses = it.filter(Char::isDigit) }, label = { Text(bi(bn, "সর্বোচ্চ ব্যবহার", "Max Uses")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(note, { note = it }, label = { Text(bi(bn, "নোট (ঐচ্ছিক)", "Note (optional)")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            FZGradientButton(
                text = bi(bn, "প্রোমো কোড চালু করুন", "PUBLISH PROMO CODE"),
                leadingIcon = Icons.Rounded.Add,
                onClick = {
                    val b = bonus.toLongOrNull() ?: 0L
                    val m = maxUses.toLongOrNull() ?: 1L
                    if (code.length >= 2 && b > 0L) {
                        onCreatePromo(code, b, m, note)
                        code = ""; note = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (promoCodes.isEmpty()) {
            EmptyStateView(
                title = bi(bn, "কোনো প্রোমো কোড নেই", "No Promo Codes"),
                subtitle = bi(bn, "উপরে থেকে একটি বোনাস কোড তৈরি করুন। প্লেয়াররা ওয়ালেট থেকে রিডিম করতে পারবে।", "Create a bonus code above for players to redeem in their Wallet.")
            )
        } else {
            promoCodes.forEach { p ->
                val ratio = if (p.maxUses > 0L) (p.usedCount.toFloat() / p.maxUses.toFloat()).coerceIn(0f, 1f) else 0f
                FZCard(borderColor = if (p.active) EmeraldGreen.copy(alpha = 0.4f) else SlateBorder) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.code, style = FZTabularStyle.copy(fontSize = 18.sp, color = if (p.active) MoltenGold else MutedGray))
                            Text("৳${p.bonusAmount} ${bi(bn, "বোনাস", "bonus")} • ${p.usedCount}/${p.maxUses} ${bi(bn, "ব্যবহৃত", "used")}", style = MaterialTheme.typography.labelSmall, color = CreamWhite)
                            if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                        }
                        IconButton(onClick = { onTogglePromo(p, !p.active) }) {
                            Icon(if (p.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, bi(bn, "চালু/বন্ধ", "Toggle"), tint = if (p.active) MoltenGold else EmeraldGreen)
                        }
                        IconButton(onClick = { onDeletePromo(p.code) }) {
                            Icon(Icons.Rounded.Delete, bi(bn, "মুছুন", "Delete"), tint = AlertRed)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(SlateElevated)) {
                        Box(Modifier.fillMaxWidth(ratio).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (p.active) EmeraldGreen else MutedGray))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDisputesTicketsPanel(
    disputes: List<Dispute>,
    tickets: List<Ticket>,
    onResolveDispute: (Dispute, String, String) -> Unit,
    onReplyTicket: (Ticket, String) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var filter by remember { mutableStateOf("ALL") }
    var zoomSs by remember { mutableStateOf<String?>(null) }

    val filters = listOf(
        "ALL" to bi(bn, "সব", "All"),
        "KILL_PROOF" to bi(bn, "কিল প্রুফ", "Kill Proofs"),
        "DISPUTE" to bi(bn, "অভিযোগ", "Disputes"),
        "TICKETS" to bi(bn, "টিকিট", "Tickets")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { (key, label) ->
                val sel = filter == key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (sel) LiveCyan else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { filter = key }
                ) { Text(label, color = if (sel) Color.Black else CreamWhite, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) }
            }
        }

        val shownDisputes = when (filter) {
            "KILL_PROOF" -> disputes.filter { it.proofType == "KILL_PROOF" }
            "DISPUTE" -> disputes.filter { it.proofType != "KILL_PROOF" }
            "TICKETS" -> emptyList()
            else -> disputes
        }
        val shownTickets = if (filter == "ALL" || filter == "TICKETS") tickets else emptyList()

        if (shownDisputes.isEmpty() && shownTickets.isEmpty()) {
            EmptyStateView(
                title = bi(bn, "কিউ খালি", "Queue Empty"),
                subtitle = bi(bn, "কোনো নতুন কিল প্রুফ, অভিযোগ বা সাপোর্ট টিকিট নেই।", "No open kill proofs, disputes, or support tickets.")
            )
        }

        shownDisputes.forEach { d ->
            val isKill = d.proofType == "KILL_PROOF"
            FZCard(borderColor = if (isKill) EmeraldGreen.copy(alpha = 0.5f) else FlameOrange.copy(alpha = 0.5f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${if (isKill) bi(bn, "কিল প্রুফ", "KILL PROOF") else bi(bn, "অভিযোগ", "DISPUTE")} • ${d.userIgn}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isKill) EmeraldGreen else FlameOrange
                    )
                    Text(localizedTicketStatus(d.status, bn), style = MaterialTheme.typography.labelSmall, color = LiveCyan)
                }
                if (isKill && d.claimedKills > 0) {
                    Text("${bi(bn, "দাবিকৃত কিল", "Claimed Kills")}: ${d.claimedKills}", style = FZTabularStyle.copy(fontSize = 13.sp, color = MoltenGold))
                }
                Text(d.reason, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                if (d.screenshotData.isNotBlank()) {
                    val bmp = remember(d.screenshotData) { ImageCompressor.decodeDataUri(d.screenshotData) }
                    bmp?.let {
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)).clickable { zoomSs = d.screenshotData }) {
                            Image(it.asImageBitmap(), bi(bn, "প্রমাণ", "Proof"), contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                                Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ZoomIn, null, tint = CreamWhite, modifier = Modifier.size(13.dp))
                                    Text(" ${bi(bn, "জুম", "Zoom")}", color = CreamWhite, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                if (d.status == "OPEN") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        TextButton(onClick = { onResolveDispute(d, "RESOLVED", bi(bn, "অ্যাডমিন যাচাই করে অনুমোদন করেছেন", "Verified and approved by admin")) }) {
                            Text(bi(bn, "অনুমোদন/সমাধান", "Approve / Resolve"), color = EmeraldGreen)
                        }
                        TextButton(onClick = { onResolveDispute(d, "DISMISSED", bi(bn, "প্রমাণ অপর্যাপ্ত", "Insufficient proof")) }) {
                            Text(bi(bn, "বাতিল", "Dismiss"), color = AlertRed)
                        }
                    }
                }
            }
        }

        shownTickets.forEach { t ->
            var replyText by remember(t.id) { mutableStateOf("") }
            FZCard(borderColor = LiveCyan.copy(alpha = 0.4f)) {
                Text("${t.subject} (${t.userIgn}) • ${localizedTicketStatus(t.status, bn)}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                Text(t.message, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                if (t.status == "OPEN") {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(replyText, { replyText = it }, label = { Text(bi(bn, "উত্তর লিখুন", "Write Reply")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        val msg = replyText.ifBlank { bi(bn, "আপনার অনুরোধ পর্যালোচনা করে সমাধান করা হয়েছে।", "Your request has been reviewed and resolved.") }
                        onReplyTicket(t, msg)
                    }) { Text(bi(bn, "উত্তর পাঠান", "Send Reply"), color = EmeraldGreen) }
                }
            }
        }
    }

    zoomSs?.let { ZoomableImageDialog(it, bi(bn, "স্ক্রিনশট প্রমাণ", "Screenshot Proof")) { zoomSs = null } }
}

@Composable
fun AdminBroadcastCmsPanel(
    settings: AppSettings,
    onBroadcast: (String, String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    var bcTitle by remember { mutableStateOf("") }
    var bcBody by remember { mutableStateOf("") }
    var announcement by remember(settings.announcement) { mutableStateOf(settings.announcement) }
    var whatsapp by remember(settings.whatsappUrl) { mutableStateOf(settings.whatsappUrl) }
    var telegram by remember(settings.telegramUrl) { mutableStateOf(settings.telegramUrl) }
    var maint by remember(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FZCard {
            Text(bi(bn, "সকল প্লেয়ারকে ব্রডকাস্ট", "Global Broadcast"), style = MaterialTheme.typography.titleMedium, color = MoltenGold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(bcTitle, { bcTitle = it }, label = { Text(bi(bn, "শিরোনাম", "Title")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(bcBody, { bcBody = it }, label = { Text(bi(bn, "বার্তা", "Message")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            FZGradientButton(
                text = bi(bn, "সবাইকে পাঠান", "SEND TO ALL PLAYERS"),
                onClick = { if (bcTitle.isNotBlank()) { onBroadcast(bcTitle, bcBody); bcTitle = ""; bcBody = "" } },
                modifier = Modifier.fillMaxWidth()
            )
        }
        FZCard {
            Text(bi(bn, "ব্যানার, সোশ্যাল লিংক ও মেইনটেন্যান্স", "Banner, Links & Maintenance"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(announcement, { announcement = it }, label = { Text(bi(bn, "হোম ব্যানার ঘোষণা", "Home Banner Announcement")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(whatsapp, { whatsapp = it }, label = { Text(bi(bn, "হোয়াটসঅ্যাপ লিংক (https://wa.me/...)", "WhatsApp URL")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(telegram, { telegram = it }, label = { Text(bi(bn, "টেলিগ্রাম লিংক (https://t.me/...)", "Telegram URL")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(bi(bn, "মেইনটেন্যান্স মোড", "Maintenance Mode"), color = CreamWhite)
                Switch(checked = maint, onCheckedChange = { maint = it }, colors = SwitchDefaults.colors(checkedTrackColor = AlertRed))
            }
            FZGradientButton(
                text = bi(bn, "সিএমএস সেটিংস সংরক্ষণ", "SAVE CMS SETTINGS"),
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            announcement = announcement,
                            whatsappUrl = whatsapp,
                            telegramUrl = telegram,
                            maintenanceMode = maint
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AdminVersionControlPanel(
    settings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onTestUpdateFeed: (String) -> Unit = {}
) {
    val bn = LocalAppStrings.current.isBangla
    val p = FZTheme.palette
    var verCode by remember(settings.latestVersionCode) { mutableStateOf(settings.latestVersionCode.toString()) }
    var verName by remember(settings.latestVersionName) { mutableStateOf(settings.latestVersionName) }
    var dlUrl by remember(settings.updateDownloadUrl) { mutableStateOf(settings.updateDownloadUrl) }
    var feedUrl by remember(settings.updateFeedUrl) { mutableStateOf(settings.updateFeedUrl) }
    var sha256 by remember(settings.updateSha256) { mutableStateOf(settings.updateSha256) }
    var forceUpdate by remember(settings.forceUpdate) { mutableStateOf(settings.forceUpdate) }
    var notesBn by remember(settings.updateNotesBn) { mutableStateOf(settings.updateNotesBn) }
    var notesEn by remember(settings.updateNotesEn) { mutableStateOf(settings.updateNotesEn) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FZCard(borderColor = LiveCyan.copy(alpha = 0.5f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, null, tint = LiveCyan, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(bi(bn, "বর্তমান ইনস্টলড ভার্সন", "Installed Build Version"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    Text("v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) • fzesports.apk", style = FZTabularStyle.copy(fontSize = 15.sp, color = LiveCyan))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                bi(
                    bn,
                    "GitHub repo বা version.json লিংক দিলে অ্যাপ প্রতিবার নতুন রিলিজ অটো-ডিটেক্ট করে ডাউনলোড ও ইনস্টল করতে পারবে।",
                    "Set your GitHub repo or raw version.json URL so players automatically detect, download, and install new fzesports.apk releases."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
            )
        }

        FZCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(verCode, { verCode = it.filter(Char::isDigit) }, label = { Text(bi(bn, "লেটেস্ট কোড", "Latest Code")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = adminFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(verName, { verName = it }, label = { Text(bi(bn, "ভার্সন নাম", "Version Name")) }, colors = adminFieldColors(), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = feedUrl,
                onValueChange = { feedUrl = it },
                label = { Text(bi(bn, "GitHub Repo বা version.json ফিড লিংক", "GitHub Repo / version.json Feed URL")) },
                placeholder = { Text("https://github.com/nushratnafiz-svg/FZesports", color = MutedGray.copy(alpha = 0.6f)) },
                singleLine = true,
                colors = adminFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("admin_update_feed_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onTestUpdateFeed(feedUrl) },
                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_test_feed_button")
                ) {
                    Text(bi(bn, "ফিড টেস্ট করুন", "Test Feed Now"), color = LiveCyan, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val cleaned = feedUrl.trim().removeSuffix("/")
                        val match = Regex("^https://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$").matchEntire(cleaned)
                        if (match != null) {
                            val owner = match.groupValues[1]
                            val repo = match.groupValues[2].removeSuffix(".git")
                            dlUrl = "https://github.com/$owner/$repo/releases/latest/download/fzesports.apk"
                        } else if (dlUrl.isBlank()) {
                            dlUrl = "https://github.com/nushratnafiz-svg/FZesports/releases/latest/download/fzesports.apk"
                        }
                    },
                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_fill_apk_url_button")
                ) {
                    Text(bi(bn, "APK লিংক পূরণ", "Fill APK URL"), color = p.primary, maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = dlUrl,
                onValueChange = { dlUrl = it },
                label = { Text(bi(bn, "ডিরেক্ট fzesports.apk ডাউনলোড লিংক", "Direct fzesports.apk Download URL")) },
                colors = adminFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("admin_update_url_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = sha256,
                onValueChange = { sha256 = it.trim().take(64) },
                label = { Text(bi(bn, "SHA-256 চেকসাম (ঐচ্ছিক নিরাপত্তা)", "SHA-256 Checksum (Optional)")) },
                singleLine = true,
                colors = adminFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("admin_update_sha_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(bi(bn, "বাধ্যতামূলক আপডেট (Force Block)", "Mandatory Blocking Update"), color = if (forceUpdate) AlertRed else CreamWhite, style = MaterialTheme.typography.titleSmall)
                    Text(bi(bn, "বন্ধ থাকলে প্লেয়ার চাইলে পরে আপডেট করতে পারবে", "Off = Optional popup; On = Full-screen block"), color = MutedGray, style = MaterialTheme.typography.labelSmall)
                }
                Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it }, colors = SwitchDefaults.colors(checkedTrackColor = AlertRed))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notesBn, { notesBn = it }, label = { Text(bi(bn, "রিলিজ নোট (বাংলা)", "Release Notes (Bangla)")) }, minLines = 2, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notesEn, { notesEn = it }, label = { Text(bi(bn, "রিলিজ নোট (English)", "Release Notes (English)")) }, minLines = 2, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            FZGradientButton(
                text = bi(bn, "লাইভ আপডেট প্রকাশ করুন", "PUBLISH LIVE UPDATE"),
                leadingIcon = Icons.Rounded.SystemUpdate,
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            latestVersionCode = verCode.toLongOrNull()?.coerceAtLeast(1L) ?: 1L,
                            latestVersionName = verName.ifBlank { "1.0" },
                            updateDownloadUrl = dlUrl.trim(),
                            updateFeedUrl = feedUrl.trim(),
                            updateSha256 = sha256.trim().lowercase(Locale.US),
                            forceUpdate = forceUpdate,
                            updateNotesBn = notesBn.trim(),
                            updateNotesEn = notesEn.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("admin_publish_update_button")
            )
        }
    }
}

@Composable
fun AdminAuditLogPanel(auditLogs: List<AuditLog>) {
    val bn = LocalAppStrings.current.isBangla
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${bi(bn, "অ্যাডমিন অডিট লগ", "Immutable Admin Audit Log")} (${auditLogs.size})", style = MaterialTheme.typography.titleMedium, color = MoltenGold)
        if (auditLogs.isEmpty()) {
            EmptyStateView(
                title = bi(bn, "কোনো অডিট লগ নেই", "No Audit Entries Yet"),
                subtitle = bi(bn, "প্রতিটি অ্যাডমিন অ্যাকশন এখানে স্থায়ীভাবে সংরক্ষিত হবে।", "Every admin and host action is permanently recorded here.")
            )
        } else {
            auditLogs.forEach { log ->
                FZCard {
                    Text("${log.action} → ${log.target}", style = MaterialTheme.typography.labelLarge, color = CreamWhite)
                    Text(
                        listOf(log.actorEmail.ifBlank { log.actorUid.take(8) }, log.reason)
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                }
            }
        }
    }
}
