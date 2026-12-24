package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BracketSlot
import com.example.data.Guild
import com.example.data.ImageCompressor
import com.example.data.LobbyChatMessage
import com.example.data.LocalAppStrings
import com.example.data.LuckyVoucher
import com.example.data.MatchCategory
import com.example.data.MatchStatus
import com.example.data.Registration
import com.example.data.RoomVault
import com.example.data.Tournament
import com.example.data.TournamentStanding
import com.example.data.UserProfile
import com.example.data.VictoryClaim
import com.example.data.Wallet
import com.example.data.bi
import com.example.data.localizedCategoryLabel
import com.example.data.localizedDeviceRule
import com.example.data.localizedMapName
import com.example.data.localizedPerspective
import com.example.data.localizedRegStatus
import com.example.data.localizedRoomType
import com.example.data.rankLabelBn
import com.example.data.rankLabelEn
import com.example.ui.UiState
import com.example.ui.components.BracketRoundView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.HostAnnouncementPin
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LobbyChatPanel
import com.example.ui.components.MapBannerArt
import com.example.ui.components.MatchPhaseTimeline
import com.example.ui.components.TabularCountdown
import com.example.ui.components.VictoryClaimDialog
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameGradient
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun copyText(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun MatchDetailScreen(
    tournament: Tournament,
    registration: Registration?,
    profile: UserProfile?,
    wallet: Wallet?,
    standings: List<TournamentStanding> = emptyList(),
    myVictoryClaims: List<VictoryClaim> = emptyList(),
    luckyVouchers: List<LuckyVoucher> = emptyList(),
    guilds: List<Guild>,
    roomVaultState: UiState<RoomVault>?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onJoin: (teamMembers: List<String>, voucher: LuckyVoucher?) -> Unit,
    onOpenWalletAdd: () -> Unit = {},
    onCheckIn: () -> Unit,
    onLoadRoomVault: () -> Unit,
    onSubmitDispute: (reason: String, ssData: String) -> Unit,
    onSubmitKillProof: (claimedKills: Long, note: String, ssData: String) -> Unit = { _, _, _ -> },
    onSubmitVictoryClaim: (ffUid: String, ign: String, rank: Long, kills: Long, ssData: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _, done -> done() },
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    bracketSlots: List<BracketSlot> = emptyList(),
    isStaff: Boolean = false,
    onPostHostAnnouncement: (String) -> Unit = {},
    onSetArchived: (Boolean) -> Unit = {},
    onSaveBracketSlot: (BracketSlot) -> Unit = {},
    onDeleteBracketSlot: (String) -> Unit = {},
    chatMessages: List<LobbyChatMessage> = emptyList(),
    currentUserId: String = "",
    onSendChat: (String, Boolean) -> Unit = { _, _ -> },
    onPinChat: (LobbyChatMessage, Boolean) -> Unit = { _, _ -> },
    onDeleteChat: (LobbyChatMessage) -> Unit = {},
    onShowToast: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {}
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = categoryAccentColor(tournament.parsedCategory)
    val isRegistered = registration != null && registration.status in listOf("JOINED", "CHECKED_IN", "COMPLETED", "WAITLIST")
    val isCheckedIn = registration?.status == "CHECKED_IN"
    val isTeamMode = tournament.parsedCategory in listOf(MatchCategory.BR_DUO, MatchCategory.BR_SQUAD, MatchCategory.CLASH_SQUAD)
    val currentBalance = wallet?.totalBalance ?: 0L
    val eligibleVouchers = remember(luckyVouchers, tournament) {
        if (tournament.entryFee > 0L) luckyVouchers.filter { it.matchesTournament(tournament) } else emptyList()
    }
    val balanceShort = tournament.entryFee > 0L && currentBalance < tournament.entryFee && eligibleVouchers.isEmpty()
    val existingClaim = myVictoryClaims.firstOrNull { it.sourceId == tournament.id }

    var showJoinConfirm by remember { mutableStateOf(false) }
    var showDisputeDialog by remember { mutableStateOf(false) }
    var showKillProofDialog by remember { mutableStateOf(false) }
    var showVictoryClaimDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showBracketDialog by remember { mutableStateOf(false) }
    var announcementDraft by remember(tournament.hostAnnouncement) { mutableStateOf(tournament.hostAnnouncement) }
    var brRound by remember { mutableStateOf("1") }
    var brLabel by remember { mutableStateOf("Quarterfinal") }
    var brTeamA by remember { mutableStateOf("") }
    var brTeamB by remember { mutableStateOf("") }
    var brScoreA by remember { mutableStateOf("0") }
    var brScoreB by remember { mutableStateOf("0") }
    var brWinner by remember { mutableStateOf("") }
    var disputeReason by remember { mutableStateOf("") }
    var disputeSsData by remember { mutableStateOf("") }
    var isProcessingDisputeSs by remember { mutableStateOf(false) }
    var killClaimInput by remember { mutableStateOf("0") }
    var killNoteInput by remember { mutableStateOf("") }
    var killSsData by remember { mutableStateOf("") }
    var isProcessingKillSs by remember { mutableStateOf(false) }
    val selectedTeammates = remember { mutableStateListOf<String>() }

    fun handleDisputeUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isProcessingDisputeSs = true
            ImageCompressor.compressUriToDataUri(context, uri)
                .onSuccess {
                    disputeSsData = it.dataUri
                    onShowToast(bi(bn, "স্ক্রিনশট যুক্ত হয়েছে (${it.sizeKb} KB)", "Screenshot attached (${it.sizeKb} KB)"))
                }
                .onFailure { err ->
                    onShowToast(bi(bn, "স্ক্রিনশট পড়া যায়নি: ${err.message.orEmpty()}", "Could not read screenshot: ${err.message.orEmpty()}"))
                }
            isProcessingDisputeSs = false
        }
    }

    fun handleKillUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            isProcessingKillSs = true
            ImageCompressor.compressUriToDataUri(context, uri)
                .onSuccess {
                    killSsData = it.dataUri
                    onShowToast(bi(bn, "কিল প্রুফ যুক্ত হয়েছে (${it.sizeKb} KB)", "Kill proof attached (${it.sizeKb} KB)"))
                }
                .onFailure { err ->
                    onShowToast(bi(bn, "স্ক্রিনশট পড়া যায়নি: ${err.message.orEmpty()}", "Could not read screenshot: ${err.message.orEmpty()}"))
                }
            isProcessingKillSs = false
        }
    }

    val ssPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handleDisputeUri(it) }
    val ssFallbackPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { handleDisputeUri(it) }
    val killSsPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handleKillUri(it) }
    val killFallbackPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { handleKillUri(it) }

    LaunchedEffect(isRegistered, tournament.roomReleased) {
        if (isRegistered && tournament.roomReleased) {
            onLoadRoomVault()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            // Hero Banner
            item {
                Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    MapBannerArt(mapName = tournament.mapName, accent = accent, modifier = Modifier.matchParentSize())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CreamWhite)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("detail_bookmark_button")
                            ) {
                                Icon(
                                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = bi(bn, "ম্যাচ রিমাইন্ডার", "Match reminder"),
                                    tint = if (isBookmarked) FlameOrange else CreamWhite
                                )
                            }
                            if (isRegistered) {
                                IconButton(onClick = { showDisputeDialog = true }) {
                                    Icon(Icons.Rounded.Flag, bi(bn, "রিপোর্ট বা ডিসপিউট", "Report or dispute"), tint = MoltenGold)
                                }
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        bi(
                                            bn,
                                            "FZ Esports-এ ${tournament.title} (#${tournament.matchCode})-এ জয়েন করুন! প্রাইজ পুল: ৳${tournament.prizePool}",
                                            "Join ${tournament.title} (#${tournament.matchCode}) on FZ Esports! Prize Pool: ৳${tournament.prizePool}"
                                        )
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, bi(bn, "ম্যাচ শেয়ার করুন", "Share Match")))
                            }) {
                                Icon(Icons.Rounded.Share, s.share, tint = CreamWhite)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            "#${tournament.matchCode} • ${localizedCategoryLabel(tournament.parsedCategory, bn)} • ${localizedMapName(tournament.mapName, bn)}",
                            style = FZTabularStyle.copy(fontSize = 12.sp, color = accent)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(tournament.title, style = MaterialTheme.typography.headlineMedium, color = CreamWhite)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()).format(Date(tournament.startTimeMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamWhite.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.width(10.dp))
                            TabularCountdown(tournament.startTimeMillis, color = MoltenGold, fontSize = 13f)
                        }
                    }
                }
            }

            // Prize Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpecTile(s.prizePool, "৳${tournament.prizePool}", MoltenGold, Modifier.weight(1f))
                    SpecTile(s.perKill, "৳${tournament.perKill}", FlameOrange, Modifier.weight(1f))
                    SpecTile(s.slotsLabel, "${tournament.joinedCount}/${tournament.maxPlayers}", LiveCyan, Modifier.weight(1f))
                }
            }

            // Live Host Announcement Pin
            if (tournament.hostAnnouncement.isNotBlank()) {
                item {
                    HostAnnouncementPin(
                        message = tournament.hostAnnouncement,
                        bn = bn,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Staff Quick Actions (Pin Announcement, Add Bracket, Archive/Restore)
            if (isStaff) {
                item {
                    FZCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        borderColor = MoltenGold.copy(alpha = 0.45f)
                    ) {
                        Text(bi(bn, "হোস্ট / অ্যাডমিন কুইক কন্ট্রোল", "STAFF QUICK CONTROLS"), style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showAnnouncementDialog = true },
                                border = BorderStroke(1.dp, MoltenGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Campaign, null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(bn, "ঘোষণা", "Pin Note"), color = MoltenGold, fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showBracketDialog = true },
                                border = BorderStroke(1.dp, LiveCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AccountTree, null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(bn, "ব্র্যাকেট", "Bracket"), color = LiveCyan, fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onSetArchived(!tournament.archived) },
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (tournament.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, null, tint = CreamWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (tournament.archived) bi(bn, "রিস্টোর", "Restore") else bi(bn, "আর্কাইভ", "Archive"), color = CreamWhite, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Up to 5 Prize Holder Tiers Breakdown
            val tiers = tournament.resolvedPrizeTiers
            if (tiers.isNotEmpty()) {
                item {
                    FZCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        borderColor = MoltenGold.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                bi(bn, "প্রাইজ ব্রেকডাউন (${tiers.size} জন বিজয়ী)", "PRIZE BREAKDOWN (${tiers.size} WINNERS)"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MoltenGold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        tiers.forEach { tier ->
                            val rankColor = when (tier.rank) {
                                1L -> MoltenGold
                                2L -> Color(0xFFD0D5DD)
                                3L -> Color(0xFFCD7F32)
                                else -> LiveCyan
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SlateElevated)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    if (bn) tier.labelBn.ifBlank { rankLabelBn(tier.rank) }
                                    else tier.labelEn.ifBlank { rankLabelEn(tier.rank) },
                                    style = MaterialTheme.typography.labelLarge.copy(color = rankColor, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "৳${tier.amount}",
                                    style = FZTabularStyle.copy(fontSize = 15.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Signature Perforated Match Ticket (If Registered)
            if (isRegistered && registration != null) {
                item {
                    PerforatedMatchTicket(
                        tournament = tournament,
                        registration = registration,
                        onCheckIn = onCheckIn,
                        isCheckedIn = isCheckedIn,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Locked Room ID & Password Vault
                item {
                    FZCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        borderColor = if (tournament.roomReleased) EmeraldGreen.copy(alpha = 0.6f) else MoltenGold.copy(alpha = 0.45f),
                        containerColor = SlateSurface
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (tournament.roomReleased) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (tournament.roomReleased) EmeraldGreen else MoltenGold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bi(bn, "রুম আইডি ও পাসওয়ার্ড ভল্ট", "ROOM ID & PASSWORD VAULT"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamWhite,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!tournament.roomReleased) {
                            Text(
                                bi(
                                    bn,
                                    "ম্যাচ শুরুর 15 মিনিট আগে পর্যন্ত সুরক্ষিতভাবে লক থাকবে। রিলিজ অ্যালার্টের জন্য অপেক্ষা করুন।",
                                    "Strictly locked until T-15 mins before match start. Check back here or wait for the release alert."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                            Spacer(Modifier.height(6.dp))
                            TabularCountdown(tournament.startTimeMillis - 15 * 60_000L, color = MoltenGold, fontSize = 15f)
                        } else {
                            when (val v = roomVaultState) {
                                is UiState.Success -> {
                                    RoomCredentialRow(bi(bn, "রুম আইডি", "ROOM ID"), v.data.roomId) {
                                        copyText(context, "Room ID", v.data.roomId)
                                        onShowToast(bi(bn, "রুম আইডি কপি হয়েছে!", "Room ID copied!"))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    RoomCredentialRow(bi(bn, "পাসওয়ার্ড", "PASSWORD"), v.data.roomPassword) {
                                        copyText(context, "Room Password", v.data.roomPassword)
                                        onShowToast(bi(bn, "পাসওয়ার্ড কপি হয়েছে!", "Password copied!"))
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    FZGradientButton(
                                        text = bi(bn, "Free Fire খুলুন", "OPEN FREE FIRE"),
                                        leadingIcon = Icons.Rounded.OpenInNew,
                                        onClick = {
                                            val ffIntent = context.packageManager.getLaunchIntentForPackage("com.dts.freefireth")
                                                ?: context.packageManager.getLaunchIntentForPackage("com.dts.freefiremax")
                                            if (ffIntent != null) context.startActivity(ffIntent)
                                            else onShowToast(bi(bn, "এই ডিভাইসে Free Fire ইনস্টল নেই।", "Free Fire app not installed on this device."))
                                        },
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(EmeraldGreen, LiveCyan)),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                is UiState.Error -> Text(v.message, color = AlertRed, style = MaterialTheme.typography.bodySmall)
                                else -> Text(bi(bn, "ভল্ট আনলক হচ্ছে…", "Unlocking vault…"), color = MutedGray, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Live Match Lobby Chat (Registered players & Staff only)
            item {
                LobbyChatPanel(
                    canAccess = isRegistered || isStaff,
                    messages = chatMessages,
                    currentUserId = currentUserId,
                    isStaff = isStaff,
                    onSend = onSendChat,
                    onTogglePin = onPinChat,
                    onDelete = onDeleteChat,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(14.dp))
            }

            // Stream Link (if live)
            if (tournament.streamUrl.isNotBlank()) {
                item {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tournament.streamUrl)))
                        },
                        border = BorderStroke(1.dp, LiveCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = LiveCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(bi(bn, "লাইভ স্ট্রিম দেখুন", "WATCH LIVE STREAM"), color = LiveCyan, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Full Free Fire Custom Room Specs
            item {
                FZCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Text(bi(bn, "কাস্টম রুম স্পেসিফিকেশন", "CUSTOM ROOM SPECIFICATIONS"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                    Spacer(Modifier.height(10.dp))
                    val specs = listOf(
                        bi(bn, "ম্যাপ", "Map") to localizedMapName(tournament.mapName, bn),
                        bi(bn, "ভিউ", "Perspective") to localizedPerspective(tournament.perspective, bn),
                        bi(bn, "এইচপি (HP)", "HP") to tournament.hp.toString(),
                        bi(bn, "লিমিটেড অ্যামো", "Limited Ammo") to if (tournament.limitedAmmo) s.yes else s.no,
                        bi(bn, "ক্যারেক্টার স্কিল", "Character Skill") to if (tournament.characterSkill) s.on else s.off,
                        bi(bn, "গান অ্যাট্রিবিউট", "Gun Attributes") to if (tournament.gunAttributes) s.on else s.off,
                        bi(bn, "লোডআউট", "Loadout") to if (bn && tournament.loadout.equals("Standard", true)) "স্ট্যান্ডার্ড" else tournament.loadout,
                        bi(bn, "ডিভাইস নিয়ম", "Device Rule") to localizedDeviceRule(tournament.deviceRule, bn),
                        bi(bn, "রুম টাইপ", "Room Type") to localizedRoomType(tournament.roomType, bn),
                        bi(bn, "ন্যূনতম প্লেয়ার", "Min Players") to bi(bn, "${tournament.minPlayers} (কম হলে অটো-রিফান্ড)", "${tournament.minPlayers} (auto-refund if below)")
                    )
                    specs.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (k, v) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SlateElevated)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(k, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                    Text(v, style = MaterialTheme.typography.labelMedium, color = CreamWhite, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Mode-Specific Rules, Payment Guide & How to Claim
            item {
                FZCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    borderColor = FlameOrange.copy(alpha = 0.35f)
                ) {
                    Text(bi(bn, "ম্যাচের নিয়ম ও ফেয়ার প্লে", "MATCH RULES & FAIR PLAY"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tournament.rulesText(bn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(bi(bn, "পেমেন্ট ও প্রাইজ নীতি", "PAYMENT & PRIZE GUIDE"), style = MaterialTheme.typography.labelLarge, color = MoltenGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tournament.paymentGuide(bn),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamWhite.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(bi(bn, "কীভাবে পুরস্কার ক্লেইম করবেন", "HOW TO CLAIM YOUR PRIZE"), style = MaterialTheme.typography.labelLarge, color = LiveCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tournament.claimGuide(bn),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamWhite.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        bi(
                            bn,
                            "• ম্যাচ বাতিল হলে বা ${tournament.minPlayers} জনের কম প্লেয়ার থাকলে সব এন্ট্রি ফি অটো-রিফান্ড হবে।",
                            "• If canceled or below ${tournament.minPlayers} players at cutoff, all entry fees auto-refund to your Deposit Balance."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldGreen
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            // Victory Prize Claim & Kill Proof Upload CTAs (Registered players only)
            if (isRegistered) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val claimPending = existingClaim?.status == "PENDING"
                        val claimApproved = existingClaim?.status == "APPROVED"
                        FZGradientButton(
                            text = when {
                                claimApproved -> bi(bn, "পুরস্কার পরিশোধিত (৳${existingClaim?.awardedPrize ?: 0L})", "PRIZE PAID (৳${existingClaim?.awardedPrize ?: 0L})")
                                claimPending -> bi(bn, "ভিক্টরি ক্লেইম যাচাইয়ে আছে", "VICTORY CLAIM PENDING REVIEW")
                                else -> bi(bn, "বিজয়ী পুরস্কার ক্লেইম করুন (UID + SS)", "CLAIM VICTORY PRIZE (UID + SS)")
                            },
                            leadingIcon = Icons.Rounded.EmojiEvents,
                            enabled = !isBusy && !claimPending && !claimApproved,
                            brush = Brush.horizontalGradient(listOf(MoltenGold, FlameOrange)),
                            onClick = { showVictoryClaimDialog = true },
                            tag = "match_claim_victory_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { showKillProofDialog = true },
                            border = BorderStroke(1.dp, EmeraldGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(bi(bn, "কিল প্রুফ স্ক্রিনশট জমা দিন", "Upload Kill Proof Screenshot"), color = EmeraldGreen, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            // Live Points Table (real Firestore standings only)
            item {
                FZCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    borderColor = LiveCyan.copy(alpha = 0.4f)
                ) {
                    Text(bi(bn, "লাইভ পয়েন্ট টেবিল", "LIVE POINTS TABLE"), style = MaterialTheme.typography.titleMedium, color = LiveCyan)
                    Spacer(Modifier.height(8.dp))
                    if (standings.isEmpty()) {
                        Text(
                            bi(bn, "ম্যাচ ফলাফল প্রকাশের সাথে সাথে লাইভ পয়েন্ট টেবিল এখানে দেখাবে।", "Points table populates live once results are published."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    } else {
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            Text("#", style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.width(28.dp))
                            Text(bi(bn, "প্লেয়ার", "Player"), style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.weight(1f))
                            Text(bi(bn, "কিল", "K"), style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.width(34.dp))
                            Text(bi(bn, "পয়েন্ট", "Pts"), style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.width(42.dp))
                            Text(bi(bn, "জয়", "Won"), style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.width(56.dp))
                        }
                        standings.forEachIndexed { idx, row ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${if (row.rank > 0) row.rank else idx + 1}", style = FZTabularStyle.copy(fontSize = 13.sp, color = if (idx < 3) MoltenGold else CreamWhite), modifier = Modifier.width(28.dp))
                                Text(row.ign, style = MaterialTheme.typography.bodySmall, color = CreamWhite, maxLines = 1, modifier = Modifier.weight(1f))
                                Text(row.kills.toString(), style = FZTabularStyle.copy(fontSize = 12.sp, color = FlameOrange), modifier = Modifier.width(34.dp))
                                Text(row.totalPoints.toString(), style = FZTabularStyle.copy(fontSize = 12.sp, color = LiveCyan), modifier = Modifier.width(42.dp))
                                Text("৳${row.totalWon}", style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen), modifier = Modifier.width(56.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Match Phase Timeline
            item {
                FZCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    borderColor = FlameOrange.copy(alpha = 0.35f)
                ) {
                    Text(bi(bn, "ম্যাচ টাইমলাইন ও আপডেট", "MATCH TIMELINE & UPDATES"), style = MaterialTheme.typography.titleMedium, color = FlameOrange)
                    Spacer(Modifier.height(10.dp))
                    MatchPhaseTimeline(tournament = tournament, bn = bn)
                }
                Spacer(Modifier.height(14.dp))
            }

            // Bracket View
            item {
                FZCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    borderColor = LiveCyan.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(bi(bn, "ম্যাচআপ ব্র্যাকেট", "MATCH BRACKET"), style = MaterialTheme.typography.titleMedium, color = LiveCyan)
                        if (isStaff) {
                            TextButton(onClick = { showBracketDialog = true }) {
                                Text(bi(bn, "+ রাউন্ড যোগ", "+ Add Slot"), color = MoltenGold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    BracketRoundView(slots = bracketSlots, bn = bn)
                    if (isStaff && bracketSlots.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        bracketSlots.forEach { slot ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("R${slot.roundNumber}: ${slot.teamA} vs ${slot.teamB}", style = MaterialTheme.typography.labelSmall, color = MutedGray, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onDeleteBracketSlot(slot.id) }) {
                                    Text(bi(bn, "মুছুন", "Remove"), color = AlertRed, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Join Action Bar (Blocks both open & Waitlist join when wallet balance is short)
        if (!isRegistered && tournament.parsedStatus in listOf(MatchStatus.UPCOMING, MatchStatus.FULL, MatchStatus.WAITLIST)) {
            Surface(
                color = SlateSurface,
                border = BorderStroke(1.dp, if (balanceShort) AlertRed.copy(alpha = 0.6f) else SlateBorder),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${s.entryFee}: ${if (tournament.entryFee == 0L) s.free else "৳${tournament.entryFee}"}",
                            style = FZTabularStyle.copy(fontSize = 15.sp, color = if (tournament.entryFee == 0L) EmeraldGreen else MoltenGold)
                        )
                        if (eligibleVouchers.isNotEmpty()) {
                            Text(
                                bi(bn, "ফ্রি ম্যাচ পাস রেডি! (${eligibleVouchers.size} টি)", "Free Match Pass Ready! (${eligibleVouchers.size})"),
                                style = FZTabularStyle.copy(fontSize = 11.5.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Text(
                                bi(bn, "ওয়ালেট ব্যালেন্স: ৳$currentBalance", "Wallet Balance: ৳$currentBalance"),
                                style = FZTabularStyle.copy(fontSize = 11.5.sp, color = if (balanceShort) AlertRed else EmeraldGreen)
                            )
                        }
                    }
                    if (balanceShort) {
                        FZGradientButton(
                            text = bi(bn, "টাকা যোগ করুন", "ADD MONEY"),
                            onClick = onOpenWalletAdd,
                            modifier = Modifier.width(178.dp),
                            tag = "detail_add_money_button"
                        )
                    } else {
                        FZGradientButton(
                            text = if (isBusy) bi(bn, "প্রসেসিং…", "PROCESSING…") else if (tournament.isFull) s.joinWaitlist else s.joinNow,
                            enabled = !isBusy,
                            onClick = { showJoinConfirm = true },
                            modifier = Modifier.width(178.dp),
                            tag = "detail_join_button"
                        )
                    }
                }
            }
        }
    }

    // Exact IGN Mismatch Warning, Free Pass Voucher & Squad Picker Dialog
    if (showJoinConfirm) {
        val guildMembers = guilds.flatMap { it.members }.distinct()
        val cashShort = tournament.entryFee > 0L && currentBalance < tournament.entryFee
        var useVoucher by remember(showJoinConfirm, eligibleVouchers) {
            mutableStateOf(eligibleVouchers.isNotEmpty() && cashShort)
        }
        var selectedVoucherId by remember(showJoinConfirm, eligibleVouchers) {
            mutableStateOf(eligibleVouchers.firstOrNull()?.id.orEmpty())
        }
        val activeVoucher = if (useVoucher) eligibleVouchers.firstOrNull { it.id == selectedVoucherId } ?: eligibleVouchers.firstOrNull() else null
        val effectiveCashShort = activeVoucher == null && cashShort

        AlertDialog(
            onDismissRequest = { showJoinConfirm = false },
            containerColor = SlateSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = MoltenGold)
                    Spacer(Modifier.width(8.dp))
                    Text(bi(bn, "সঠিক IGN নিশ্চিত করুন", "Confirm Exact IGN"), style = MaterialTheme.typography.titleLarge, color = CreamWhite)
                }
            },
            text = {
                Column {
                    Text(
                        bi(
                            bn,
                            "আপনার Free Fire নাম অবশ্যই \"${profile?.ign.orEmpty()}\" (UID: ${profile?.ffUid.orEmpty()}) এর সাথে হুবহু মিলতে হবে, নতুবা কিল গণনা হবে না।",
                            "Make sure your Free Fire name matches \"${profile?.ign.orEmpty()}\" (UID: ${profile?.ffUid.orEmpty()}) or kills won't be counted."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreamWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${s.entryFee}: ${
                            when {
                                activeVoucher != null -> bi(bn, "৳০ (ফ্রি পাস: ${activeVoucher.voucherCode})", "৳0 (Free Pass: ${activeVoucher.voucherCode})")
                                tournament.entryFee == 0L -> s.free
                                else -> "৳${tournament.entryFee}"
                            }
                        } • ${bi(bn, "ব্যালেন্স", "Balance")}: ৳$currentBalance",
                        style = FZTabularStyle.copy(
                            fontSize = 14.sp,
                            color = if (activeVoucher != null) EmeraldGreen else if (effectiveCashShort) AlertRed else MoltenGold
                        )
                    )
                    if (eligibleVouchers.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (useVoucher) EmeraldGreen.copy(alpha = 0.14f) else SlateElevated,
                            border = BorderStroke(1.dp, if (useVoucher) EmeraldGreen else SlateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { useVoucher = !useVoucher }
                                .testTag("join_voucher_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = useVoucher, onCheckedChange = { useVoucher = it })
                                Icon(Icons.Rounded.ConfirmationNumber, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        bi(bn, "ফ্রি ম্যাচ পাস ব্যবহার করুন (৳০)", "Apply Free Match Pass (৳0 Entry)"),
                                        style = MaterialTheme.typography.labelLarge.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        activeVoucher?.let { "${it.voucherCode} • Max ৳${it.maxEntryFee}" }
                                            ?: bi(bn, "${eligibleVouchers.size}টি উপযুক্ত ভাউচার আছে", "${eligibleVouchers.size} eligible voucher(s)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedGray
                                    )
                                }
                            }
                        }
                        if (useVoucher && eligibleVouchers.size > 1) {
                            Spacer(Modifier.height(6.dp))
                            eligibleVouchers.forEach { v ->
                                val picked = v.id == (activeVoucher?.id ?: "")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedVoucherId = v.id }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Checkbox(checked = picked, onCheckedChange = { if (it) selectedVoucherId = v.id })
                                    Text("${v.voucherCode} (≤ ৳${v.maxEntryFee})", style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                                }
                            }
                        }
                    }
                    if (isTeamMode && guildMembers.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(bi(bn, "স্কোয়াড টিমমেট নির্বাচন করুন:", "Quick-pick Squad Teammates:"), style = MaterialTheme.typography.labelMedium, color = LiveCyan)
                        guildMembers.take(4).forEach { member ->
                            val checked = member in selectedTeammates
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (checked) selectedTeammates.remove(member)
                                    else if (selectedTeammates.size < 3) selectedTeammates.add(member)
                                }
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it && selectedTeammates.size < 3) selectedTeammates.add(member)
                                    else selectedTeammates.remove(member)
                                })
                                Text(member, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = if (effectiveCashShort) bi(bn, "ব্যালেন্স কম", "LOW BALANCE") else bi(bn, "জয়েন নিশ্চিত করুন", "CONFIRM JOIN"),
                    height = 42.dp,
                    enabled = !effectiveCashShort,
                    onClick = {
                        showJoinConfirm = false
                        onJoin(selectedTeammates.toList(), activeVoucher)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showJoinConfirm = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }

    // Report / Dispute Dialog
    if (showDisputeDialog) {
        AlertDialog(
            onDismissRequest = { showDisputeDialog = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "ম্যাচ রিপোর্ট / ডিসপিউট", "Report / Dispute Match"), style = MaterialTheme.typography.titleLarge, color = CreamWhite) },
            text = {
                Column {
                    OutlinedTextField(
                        value = disputeReason,
                        onValueChange = { disputeReason = it },
                        label = { Text(bi(bn, "সমস্যা বা হ্যাকারের IGN/UID লিখুন", "Describe issue or hacker IGN/UID")) },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FlameOrange,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = CreamWhite,
                            unfocusedTextColor = CreamWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        enabled = !isProcessingDisputeSs,
                        onClick = {
                            try {
                                ssPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } catch (_: Exception) {
                                ssFallbackPicker.launch("image/*")
                            }
                        },
                        border = BorderStroke(1.dp, LiveCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isProcessingDisputeSs) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LiveCyan)
                        } else {
                            Icon(Icons.Rounded.Upload, null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isProcessingDisputeSs -> bi(bn, "স্ক্রিনশট প্রসেস হচ্ছে…", "Processing screenshot…")
                                disputeSsData.isNotBlank() -> bi(bn, "স্ক্রিনশট যুক্ত হয়েছে", "Screenshot Attached")
                                else -> bi(bn, "প্রমাণের স্ক্রিনশট দিন", "Attach Proof Screenshot")
                            },
                            color = LiveCyan
                        )
                    }
                    TextButton(
                        onClick = { ssFallbackPicker.launch("image/*") },
                        enabled = !isProcessingDisputeSs,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(bi(bn, "গ্যালারি ফাইল থেকে নিন", "Pick from files"), color = MutedGray, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "জমা দিন", "SUBMIT"),
                    height = 40.dp,
                    enabled = !isProcessingDisputeSs,
                    onClick = {
                        onSubmitDispute(disputeReason, disputeSsData)
                        disputeReason = ""; disputeSsData = ""
                        showDisputeDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDisputeDialog = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }

    // Kill Proof Screenshot Upload Dialog
    if (showKillProofDialog) {
        AlertDialog(
            onDismissRequest = { showKillProofDialog = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "কিল প্রুফ স্ক্রিনশট আপলোড", "Upload Kill Proof"), color = CreamWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = killClaimInput,
                        onValueChange = { killClaimInput = it.filter(Char::isDigit).take(2) },
                        label = { Text(bi(bn, "মোট কিল সংখ্যা", "Claimed Kills")) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen, unfocusedBorderColor = SlateBorder,
                            focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = killNoteInput,
                        onValueChange = { killNoteInput = it },
                        label = { Text(bi(bn, "নোট (ঐচ্ছিক)", "Optional Note")) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldGreen, unfocusedBorderColor = SlateBorder,
                            focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        enabled = !isProcessingKillSs,
                        onClick = {
                            try {
                                killSsPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } catch (_: Exception) {
                                killFallbackPicker.launch("image/*")
                            }
                        },
                        border = BorderStroke(1.dp, EmeraldGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isProcessingKillSs) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldGreen)
                        } else {
                            Icon(Icons.Rounded.Upload, null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isProcessingKillSs -> bi(bn, "স্ক্রিনশট প্রসেস হচ্ছে…", "Processing screenshot…")
                                killSsData.isNotBlank() -> bi(bn, "স্ক্রিনশট যুক্ত হয়েছে", "Screenshot Attached")
                                else -> bi(bn, "স্কোরবোর্ড স্ক্রিনশট দিন", "Attach Scoreboard Screenshot")
                            },
                            color = EmeraldGreen
                        )
                    }
                    TextButton(
                        onClick = { killFallbackPicker.launch("image/*") },
                        enabled = !isProcessingKillSs,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(bi(bn, "গ্যালারি ফাইল থেকে নিন", "Pick from files"), color = MutedGray, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "জমা দিন", "SUBMIT"),
                    height = 40.dp,
                    enabled = !isProcessingKillSs,
                    onClick = {
                        val kills = killClaimInput.toLongOrNull() ?: 0L
                        if (killSsData.isBlank()) {
                            onShowToast(bi(bn, "অনুগ্রহ করে স্কোরবোর্ড স্ক্রিনশট যুক্ত করুন।", "Please attach a scoreboard screenshot."))
                        } else {
                            onSubmitKillProof(kills, killNoteInput, killSsData)
                            killClaimInput = "0"; killNoteInput = ""; killSsData = ""
                            showKillProofDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showKillProofDialog = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }

    // Staff Live Room Announcement Dialog
    if (showAnnouncementDialog) {
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "লাইভ হোস্ট ঘোষণা পিন করুন", "Pin Live Host Announcement"), color = MoltenGold) },
            text = {
                OutlinedTextField(
                    value = announcementDraft,
                    onValueChange = { announcementDraft = it },
                    label = { Text(bi(bn, "সব প্লেয়ারের জন্য বার্তা", "Message for all players")) },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoltenGold, unfocusedBorderColor = SlateBorder,
                        focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "পিন করুন", "PIN UPDATE"),
                    height = 40.dp,
                    onClick = {
                        onPostHostAnnouncement(announcementDraft.trim())
                        showAnnouncementDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }

    // Staff Bracket Slot Builder Dialog
    if (showBracketDialog) {
        AlertDialog(
            onDismissRequest = { showBracketDialog = false },
            containerColor = SlateSurface,
            title = { Text(bi(bn, "ব্র্যাকেট ম্যাচআপ যোগ করুন", "Add Bracket Matchup"), color = LiveCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = brRound,
                            onValueChange = { brRound = it.filter(Char::isDigit).take(1) },
                            label = { Text(bi(bn, "রাউন্ড", "Round")) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LiveCyan, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                            modifier = Modifier.weight(0.7f)
                        )
                        OutlinedTextField(
                            value = brLabel,
                            onValueChange = { brLabel = it },
                            label = { Text(bi(bn, "লেবেল", "Label")) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LiveCyan, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    OutlinedTextField(
                        value = brTeamA, onValueChange = { brTeamA = it },
                        label = { Text(bi(bn, "টিম / প্লেয়ার A", "Team / Player A")) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LiveCyan, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = brTeamB, onValueChange = { brTeamB = it },
                        label = { Text(bi(bn, "টিম / প্লেয়ার B", "Team / Player B")) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LiveCyan, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = brScoreA, onValueChange = { brScoreA = it.filter(Char::isDigit).take(3) },
                            label = { Text(bi(bn, "স্কোর A", "Score A")) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MoltenGold, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = brScoreB, onValueChange = { brScoreB = it.filter(Char::isDigit).take(3) },
                            label = { Text(bi(bn, "স্কোর B", "Score B")) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MoltenGold, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = brWinner, onValueChange = { brWinner = it },
                        label = { Text(bi(bn, "বিজয়ী (ঐচ্ছিক)", "Winner (optional)")) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldGreen, unfocusedBorderColor = SlateBorder, focusedTextColor = CreamWhite, unfocusedTextColor = CreamWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "সংরক্ষণ করুন", "SAVE SLOT"),
                    height = 40.dp,
                    onClick = {
                        if (brTeamA.isNotBlank() && brTeamB.isNotBlank()) {
                            onSaveBracketSlot(
                                BracketSlot(
                                    roundNumber = (brRound.toLongOrNull() ?: 1L).coerceIn(1L, 8L),
                                    roundLabel = brLabel.trim().ifBlank { "Round $brRound" },
                                    teamA = brTeamA.trim(),
                                    teamB = brTeamB.trim(),
                                    scoreA = brScoreA.toLongOrNull() ?: 0L,
                                    scoreB = brScoreB.toLongOrNull() ?: 0L,
                                    winner = brWinner.trim(),
                                    status = if (brWinner.isNotBlank()) "DONE" else "UPCOMING"
                                )
                            )
                            brTeamA = ""; brTeamB = ""; brScoreA = "0"; brScoreB = "0"; brWinner = ""
                            showBracketDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showBracketDialog = false }) { Text(s.cancel, color = MutedGray) }
            }
        )
    }

    // Victory Prize Claim Dialog (UID, IGN, Rank 1-5, Kills, Victory Screenshot)
    if (showVictoryClaimDialog) {
        VictoryClaimDialog(
            sourceTitle = "${tournament.title} (#${tournament.matchCode})",
            defaultUid = profile?.ffUid.orEmpty(),
            defaultIgn = profile?.ign.orEmpty(),
            maxRank = tournament.prizeHoldersCount.toInt().coerceIn(1, 5),
            isBusy = isBusy,
            onSubmit = { uid, ign, rank, kills, ssData ->
                onSubmitVictoryClaim(uid, ign, rank, kills, ssData) {
                    showVictoryClaimDialog = false
                }
            },
            onShowToast = onShowToast,
            onDismiss = { showVictoryClaimDialog = false }
        )
    }
}

@Composable
private fun SpecTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray)
            Spacer(Modifier.height(2.dp))
            Text(value, style = FZTabularStyle.copy(fontSize = 18.sp, color = color))
        }
    }
}

@Composable
private fun RoomCredentialRow(label: String, value: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateElevated)
            .border(1.dp, EmeraldGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray)
            Text(value, style = FZTabularStyle.copy(fontSize = 20.sp, color = CreamWhite, letterSpacing = 1.sp))
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, "Copy $label", tint = EmeraldGreen)
        }
    }
}

@Composable
private fun PerforatedMatchTicket(
    tournament: Tournament,
    registration: Registration,
    isCheckedIn: Boolean,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1A1513),
        border = BorderStroke(1.dp, FlameOrange.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FZLogoBadge(size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(bi(bn, "অফিশিয়াল ম্যাচ টিকিট", "OFFICIAL MATCH TICKET"), style = MaterialTheme.typography.labelLarge.copy(color = MoltenGold))
                }
                Text("#${tournament.matchCode}", style = FZTabularStyle.copy(fontSize = 14.sp, color = FlameOrange))
            }
            Spacer(Modifier.height(10.dp))
            // Perforated dashed tear line
            Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                drawLine(
                    color = SlateBorder,
                    start = Offset(0f, 1f),
                    end = Offset(size.width, 1f),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(bi(bn, "স্লট নম্বর", "SLOT NUMBER"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    Text("#%02d".format(registration.slotNumber), style = FZTabularStyle.copy(fontSize = 26.sp, color = MoltenGold))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(bi(bn, "সঠিক IGN", "EXACT IGN"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    Text(registration.ign, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(bi(bn, "অবস্থা", "STATUS"), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    Text(localizedRegStatus(registration.status, bn), style = MaterialTheme.typography.labelLarge.copy(color = if (isCheckedIn) EmeraldGreen else LiveCyan))
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!isCheckedIn) {
                FZGradientButton(
                    text = bi(bn, "আমি প্রস্তুত • চেক-ইন", "I'M READY • CHECK IN"),
                    leadingIcon = Icons.Rounded.CheckCircle,
                    onClick = onCheckIn,
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "ticket_check_in_button"
                )
            } else {
                Text(bi(bn, "চেক-ইন সম্পন্ন • রুম রিলিজের জন্য লকড", "Checked in & locked for Room Release"), style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
            }
        }
    }
}
