package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.Challenge
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ClanWar
import com.example.data.Dispute
import com.example.data.FZAdminRepository
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.ModeTemplate
import com.example.data.PlatformRevenue
import com.example.data.PlayerDirectoryEntry
import com.example.data.PrizeTier
import com.example.data.PromoCode
import com.example.data.Registration
import com.example.data.Ticket
import com.example.data.Tournament
import com.example.data.TxStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VictoryClaim
import com.example.data.WalletTransaction
import com.example.data.bi
import com.example.data.localizedCategoryLabel
import com.example.data.localizedMapName
import com.example.data.localizedMatchStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.LanguageTogglePill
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminModule(
    val enTitle: String,
    val bnTitle: String,
    val enSub: String,
    val bnSub: String,
    val icon: ImageVector,
    val accent: Color
) {
    OVERVIEW("Analytics", "অ্যানালিটিক্স", "Live KPIs & 7-day chart", "লাইভ কেপিআই ও চার্ট", Icons.Rounded.BarChart, LiveCyan),
    ROOMS("Rooms & Drafts", "রুম ও ড্রাফট", "Drafts, tiers & release", "ড্রাফট, টিয়ার ও রিলিজ", Icons.Rounded.SportsEsports, FlameOrange),
    VICTORY_CLAIMS("Victory Claims", "ভিক্টরি ক্লেইম", "Verify SS & auto-pay", "স্ক্রিনশট যাচাই ও পে", Icons.Rounded.Verified, EmeraldGreen),
    CHALLENGES("Challenges 10%", "চ্যালেঞ্জ ও ১০%", "Admin & player pots", "অ্যাডমিন ও প্লেয়ার পট", Icons.Rounded.SportsMma, MoltenGold),
    CLAN_WARS("Clan Wars", "ক্ল্যান ওয়ার", "4v4 rooms & winners", "৪v৪ রুম ও বিজয়ী", Icons.Rounded.Shield, FlameOrange),
    RESULTS("Results & Pay", "ফলাফল ও পেআউট", "Bulk scores & CSV", "বাল্ক স্কোর ও CSV", Icons.Rounded.EmojiEvents, EmeraldGreen),
    PAYMENTS("Payments Queue", "পেমেন্ট কিউ", "Approve deposits & W/D", "ডিপোজিট ও উইথড্র", Icons.Rounded.Payments, MoltenGold),
    MODE_DEFAULTS("Mode Defaults", "মোড ডিফল্ট", "Rules, min & 1-5 tiers", "রুলস, মিন ও প্রাইজ", Icons.Rounded.Settings, LiveCyan),
    PAY_CONFIG("Pay Config", "পে সেটিংস", "Numbers & limits", "নম্বর ও সীমা", Icons.Rounded.AccountBalanceWallet, LiveCyan),
    PROMOS("Promo Codes", "প্রোমো কোড", "Bonuses & usage", "বোনাস ও ব্যবহার", Icons.Rounded.LocalOffer, FlameOrange),
    USERS("Users & Anti-Cheat", "ইউজার ও নিরাপত্তা", "Dup flags, roles & ban", "ফ্ল্যাগ, রোল ও ব্যান", Icons.Rounded.Groups, EmeraldGreen),
    DISPUTES("Kill Proofs", "কিল প্রুফ ও অভিযোগ", "Proofs, disputes, tickets", "প্রুফ, অভিযোগ, টিকিট", Icons.Rounded.Security, AlertRed),
    SUPPORT_INBOX("Support Inbox", "সাপোর্ট ইনবক্স", "Live E2EE player chats", "এনক্রিপ্টেড প্লেয়ার চ্যাট", Icons.Rounded.SupportAgent, EmeraldGreen),
    CMS("Broadcast & CMS", "ব্রডকাস্ট ও সিএমএস", "Alerts, banners & links", "অ্যালার্ট ও ব্যানার", Icons.Rounded.Campaign, MoltenGold),
    VERSION("App Update", "অ্যাপ আপডেট", "Version & force gate", "ভার্সন ও ফোর্স গেট", Icons.Rounded.SystemUpdate, LiveCyan),
    AUDIT("Audit Log", "অডিট লগ", "Immutable history", "স্থায়ী কার্যবিবরণী", Icons.Rounded.History, MutedGray);

    fun title(bn: Boolean): String = if (bn) bnTitle else enTitle
    fun sub(bn: Boolean): String = if (bn) bnSub else enSub
}

@Composable
fun AdminDashboardScreen(
    role: UserRole,
    currentUserId: String = "",
    tournaments: List<Tournament>,
    users: List<UserProfile>,
    transactions: List<WalletTransaction>,
    registrations: List<Registration>,
    disputes: List<Dispute>,
    tickets: List<Ticket>,
    auditLogs: List<AuditLog>,
    promoCodes: List<PromoCode>,
    victoryClaims: List<VictoryClaim> = emptyList(),
    challenges: List<Challenge> = emptyList(),
    clanWars: List<ClanWar> = emptyList(),
    platformRevenue: List<PlatformRevenue> = emptyList(),
    modeTemplates: List<ModeTemplate> = emptyList(),
    supportThreads: List<ChatThread> = emptyList(),
    playerDirectory: List<PlayerDirectoryEntry> = emptyList(),
    settings: AppSettings,
    e2eeReady: Boolean = true,
    isSendingChat: Boolean = false,
    chatSendError: String? = null,
    onClearChatSendError: () -> Unit = {},
    observeChatMessages: (String) -> Flow<List<ChatMessage>> = { emptyFlow() },
    decryptChatText: (ChatThread, ChatMessage) -> String = { _, m -> m.ciphertext },
    decryptChatMedia: (ChatThread, ChatMessage) -> ByteArray? = { _, _ -> null },
    onOpenSupportThreadForStaff: (ChatThread, (String) -> Unit) -> Unit = { t, done -> done(t.id) },
    onSendSupportMessage: (ChatThread, String, String, ByteArray?, Long, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _, d -> d() },
    onDeleteSupportMessage: (String, ChatMessage) -> Unit = { _, _ -> },
    onToggleSupportReaction: (String, ChatMessage, String) -> Unit = { _, _, _ -> },
    onMarkSupportRead: (ChatThread, List<ChatMessage>) -> Unit = { _, _ -> },
    onSetSupportDisappearing: (String, Long) -> Unit = { _, _ -> },
    onSetSupportTyping: (ChatThread, Boolean) -> Unit = { _, _ -> },
    onOpenMatch: (String) -> Unit = {},
    onSaveTournamentWithTiers: (String?, String, String, MatchCategory, String, Long, Long, Long, Long, Long, Long, Long, Boolean, Boolean, String, String, String, Int, List<PrizeTier>, String, String, String, String, String, String, Boolean, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onPublishDraft: (Tournament) -> Unit = {},
    onSetArchived: (Tournament, Boolean) -> Unit = { _, _ -> },
    onDeleteTournament: (Tournament) -> Unit,
    onReleaseRoom: (Tournament, String, String) -> Unit,
    onNotifyNonJoined: (Tournament) -> Unit,
    onCancelRefund: (Tournament, String) -> Unit,
    onBulkPublishScores: (Tournament, List<FZAdminRepository.BulkScoreInput>) -> Unit,
    onBuildCsv: (Tournament, List<Registration>) -> String,
    onReviewTx: (WalletTransaction, Boolean, String) -> Unit,
    onReviewVictoryClaim: (VictoryClaim, Boolean, Long, Long, Long, String) -> Unit = { _, _, _, _, _, _ -> },
    onCreateAdminChallenge: (MatchCategory, String, String, Long, Long, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onSetChallengeRoom: (Challenge, String, String) -> Unit = { _, _, _ -> },
    onSetClanWarRoom: (ClanWar, String, String) -> Unit = { _, _, _ -> },
    onCompleteClanWar: (ClanWar, Boolean) -> Unit = { _, _ -> },
    onSaveModeTemplate: (ModeTemplate) -> Unit = {},
    onCreatePromo: (String, Long, Long, String) -> Unit,
    onTogglePromo: (PromoCode, Boolean) -> Unit,
    onDeletePromo: (String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onTestUpdateFeed: (String) -> Unit = {},
    onToggleBan: (UserProfile, Boolean, String) -> Unit,
    onToggleHost: (UserProfile, Boolean) -> Unit,
    onAdjustBalance: (UserProfile, Long, String) -> Unit,
    onReplyTicket: (Ticket, String) -> Unit,
    onResolveDispute: (Dispute, String, String) -> Unit,
    onBroadcast: (String, String) -> Unit,
    onToastMessage: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val bn = LocalAppStrings.current.isBangla
    val isSuperAdmin = role == UserRole.SUPER_ADMIN
    var selectedModule by remember { mutableStateOf<AdminModule?>(null) }
    var activeSupportThreadId by remember { mutableStateOf<String?>(null) }

    val activeSupportThread = remember(supportThreads, activeSupportThreadId) {
        supportThreads.firstOrNull { it.id == activeSupportThreadId }
    }

    // Direct full-screen E2EE Support Conversation when staff selects a player thread
    if (selectedModule == AdminModule.SUPPORT_INBOX && activeSupportThread != null) {
        val msgFlow = remember(activeSupportThread.id) { observeChatMessages(activeSupportThread.id) }
        val supportMsgs by msgFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        LaunchedEffect(activeSupportThread.id, supportMsgs.size) {
            onMarkSupportRead(activeSupportThread, supportMsgs)
        }
        ChatThreadScreen(
            thread = activeSupportThread,
            currentUserId = currentUserId,
            directory = playerDirectory,
            tournaments = tournaments,
            messages = supportMsgs,
            e2eeReady = e2eeReady,
            isSending = isSendingChat,
            sendError = chatSendError,
            onClearSendError = onClearChatSendError,
            decryptText = { msg -> decryptChatText(activeSupportThread, msg) },
            decryptMedia = { msg -> decryptChatMedia(activeSupportThread, msg) },
            onSendMessage = { type, text, bytes, dur, tourId, replyId, replyPrev, done ->
                onSendSupportMessage(activeSupportThread, type, text, bytes, dur, tourId, replyId, replyPrev, done)
            },
            onDeleteMessage = { msg -> onDeleteSupportMessage(activeSupportThread.id, msg) },
            onToggleReaction = { msg, emoji -> onToggleSupportReaction(activeSupportThread.id, msg, emoji) },
            onSetDisappearingHours = { hrs -> onSetSupportDisappearing(activeSupportThread.id, hrs) },
            onSetTyping = { typing -> onSetSupportTyping(activeSupportThread, typing) },
            onAddGroupMember = {},
            onOpenMatch = onOpenMatch,
            onShowToast = { msg, _ -> onToastMessage(msg) },
            onBack = {
                onClearChatSendError()
                activeSupportThreadId = null
            }
        )
        return
    }

    // Sub-page BackHandler returns to Command Center Grid; Grid BackHandler exits Admin
    BackHandler {
        if (selectedModule != null) selectedModule = null else onBack()
    }

    var releaseTarget by remember { mutableStateOf<Tournament?>(null) }
    var roomIdInput by remember { mutableStateOf("") }
    var roomPassInput by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingDraft by remember { mutableStateOf<Tournament?>(null) }
    var isCloneMode by remember { mutableStateOf(false) }

    val gridModules = remember(isSuperAdmin) {
        if (isSuperAdmin) listOf(
            AdminModule.OVERVIEW, AdminModule.SUPPORT_INBOX,
            AdminModule.ROOMS, AdminModule.VICTORY_CLAIMS,
            AdminModule.CHALLENGES, AdminModule.CLAN_WARS,
            AdminModule.RESULTS, AdminModule.PAYMENTS,
            AdminModule.MODE_DEFAULTS, AdminModule.PAY_CONFIG,
            AdminModule.PROMOS, AdminModule.USERS,
            AdminModule.DISPUTES, AdminModule.CMS,
            AdminModule.VERSION, AdminModule.AUDIT
        ) else listOf(AdminModule.SUPPORT_INBOX, AdminModule.ROOMS, AdminModule.VICTORY_CLAIMS, AdminModule.CLAN_WARS, AdminModule.RESULTS)
    }

    val pendingTxCount = transactions.count { it.parsedStatus == TxStatus.PENDING }
    val pendingClaimCount = victoryClaims.count { it.status == "PENDING" }
    val openProofCount = disputes.count { it.status == "OPEN" } + tickets.count { it.status == "OPEN" }
    val activeRoomCount = tournaments.count { !it.isAutoArchived && it.status in listOf("UPCOMING", "LIVE", "FULL", "WAITLIST") }
    val draftCount = tournaments.count { it.status == "DRAFT" }
    val activePromoCount = promoCodes.count { it.active }
    val openChallengeCount = challenges.count { it.status in listOf("OPEN", "ACCEPTED", "CLAIM_PENDING") }
    val activeWarCount = clanWars.count { it.status in listOf("OPEN", "ACCEPTED", "ROOM_READY") }
    val supportUnreadCount = supportThreads.sumOf { (it.unreadCounts[currentUserId] ?: 0L).coerceAtLeast(0L) }.toInt()

    fun badgeFor(m: AdminModule): Int = when (m) {
        AdminModule.PAYMENTS -> pendingTxCount
        AdminModule.VICTORY_CLAIMS -> pendingClaimCount
        AdminModule.CHALLENGES -> openChallengeCount
        AdminModule.CLAN_WARS -> activeWarCount
        AdminModule.DISPUTES -> openProofCount
        AdminModule.SUPPORT_INBOX -> if (supportUnreadCount > 0) supportUnreadCount else supportThreads.size
        AdminModule.ROOMS -> activeRoomCount + draftCount
        AdminModule.PROMOS -> activePromoCount
        else -> 0
    }

    Column(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (selectedModule != null) selectedModule = null else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, bi(bn, "ফিরে যান", "Back"), tint = CreamWhite)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    selectedModule?.title(bn)
                        ?: if (isSuperAdmin) bi(bn, "কমান্ড সেন্টার", "COMMAND CENTER")
                        else bi(bn, "ম্যাচ হোস্ট প্যানেল", "MATCH HOST PANEL"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MoltenGold,
                    maxLines = 1
                )
                Text(
                    selectedModule?.sub(bn)
                        ?: if (isSuperAdmin) bi(bn, "সুপার অ্যাডমিন • মডিউল নির্বাচন করুন", "Super Admin • Select a module")
                        else bi(bn, "শুধু রুম ও স্কোরবোর্ড অ্যাক্সেস", "Rooms & Scoreboards Only"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGray
                )
            }
            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            if (isSuperAdmin && selectedModule == AdminModule.ROOMS) {
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, bi(bn, "রুম তৈরি করুন", "Create Room"), tint = FlameOrange)
                }
            }
        }

        AnimatedContent(
            targetState = selectedModule,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "admin_module_nav"
        ) { module ->
            if (module == null) {
                // Sleek 2-column Command Center Navigation Grid
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        // Live Status Strip
                        FZCard(borderColor = MoltenGold.copy(alpha = 0.4f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniStatusStat(bi(bn, "ক্লেইম", "Claims"), pendingClaimCount.toString(), EmeraldGreen, Modifier.weight(1f))
                                MiniStatusStat(bi(bn, "ড্রাফট", "Drafts"), draftCount.toString(), FlameOrange, Modifier.weight(1f))
                                MiniStatusStat(bi(bn, "পেন্ডিং পে", "Pending"), pendingTxCount.toString(), MoltenGold, Modifier.weight(1f))
                                MiniStatusStat(bi(bn, "চ্যালেঞ্জ", "1v1"), openChallengeCount.toString(), LiveCyan, Modifier.weight(1f))
                            }
                        }
                    }

                    // 2-column visual grid rows
                    val rows = gridModules.chunked(2)
                    items(rows) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { mod ->
                                CommandTile(
                                    module = mod,
                                    badgeCount = badgeFor(mod),
                                    isBangla = bn,
                                    onClick = { selectedModule = mod },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else if (module == AdminModule.VICTORY_CLAIMS) {
                AdminVictoryClaimsPanel(
                    claims = victoryClaims,
                    tournaments = tournaments,
                    challenges = challenges,
                    onReviewClaim = onReviewVictoryClaim
                )
            } else if (module == AdminModule.CHALLENGES) {
                AdminChallengesAndRevenuePanel(
                    challenges = challenges,
                    revenueLogs = platformRevenue,
                    onCreateAdminChallenge = onCreateAdminChallenge,
                    onSetChallengeRoom = onSetChallengeRoom
                )
            } else if (module == AdminModule.MODE_DEFAULTS) {
                AdminModeDefaultsPanel(
                    modeTemplates = modeTemplates,
                    onSaveTemplate = onSaveModeTemplate
                )
            } else {
                // Sub-page view
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        when (module) {
                            AdminModule.OVERVIEW -> AdminOverviewPanel(users, tournaments, transactions, platformRevenue, victoryClaims)
                            AdminModule.ROOMS -> AdminRoomsPanel(
                                isSuperAdmin = isSuperAdmin,
                                tournaments = tournaments,
                                isBangla = bn,
                                onCreateClick = { editingDraft = null; isCloneMode = false; showCreateDialog = true },
                                onEditDraft = { d -> editingDraft = d; isCloneMode = false; showCreateDialog = true },
                                onCloneClick = { src -> editingDraft = src; isCloneMode = true; showCreateDialog = true },
                                onPublishDraft = onPublishDraft,
                                onSetArchived = onSetArchived,
                                onReleaseClick = { t -> releaseTarget = t; roomIdInput = ""; roomPassInput = "" },
                                onNotifyNonJoined = onNotifyNonJoined,
                                onCancelRefund = onCancelRefund,
                                onDeleteTournament = onDeleteTournament
                            )
                            AdminModule.CLAN_WARS -> AdminClanWarsPanel(
                                clanWars = clanWars,
                                isBangla = bn,
                                onSetWarRoom = onSetClanWarRoom,
                                onCompleteWar = onCompleteClanWar
                            )
                            AdminModule.RESULTS -> AdminResultsBulkPanel(
                                tournaments = tournaments,
                                registrations = registrations,
                                onBulkPublish = onBulkPublishScores,
                                onBuildCsv = onBuildCsv,
                                onCopiedToast = onToastMessage
                            )
                            AdminModule.PAYMENTS -> AdminPaymentsQueuePanel(transactions, onReviewTx)
                            AdminModule.PAY_CONFIG -> AdminPaymentConfigPanel(settings, onSaveSettings)
                            AdminModule.PROMOS -> AdminPromoCodesPanel(promoCodes, onCreatePromo, onTogglePromo, onDeletePromo)
                            AdminModule.USERS -> AdminUsersAndLogsPanel(
                                users = users,
                                disputes = disputes,
                                tickets = tickets,
                                auditLogs = auditLogs,
                                victoryClaims = victoryClaims,
                                onToggleBan = onToggleBan,
                                onToggleHost = onToggleHost,
                                onAdjustBalance = onAdjustBalance,
                                onReplyTicket = onReplyTicket,
                                onResolveDispute = onResolveDispute
                            )
                            AdminModule.DISPUTES -> AdminDisputesTicketsPanel(disputes, tickets, onResolveDispute, onReplyTicket)
                            AdminModule.SUPPORT_INBOX -> AdminSupportInboxPanel(
                                threads = supportThreads,
                                currentUserId = currentUserId,
                                directory = playerDirectory,
                                isBangla = bn,
                                onOpenThread = { thread ->
                                    onOpenSupportThreadForStaff(thread) { id ->
                                        activeSupportThreadId = id
                                    }
                                }
                            )
                            AdminModule.CMS -> AdminBroadcastCmsPanel(settings, onBroadcast, onSaveSettings)
                            AdminModule.VERSION -> AdminVersionControlPanel(settings, onSaveSettings, onTestUpdateFeed)
                            AdminModule.AUDIT -> AdminAuditLogPanel(auditLogs)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    // Release Room Modal
    releaseTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { releaseTarget = null },
            containerColor = SlateSurface,
            title = { Text("${bi(bn, "রুম রিলিজ", "Release Room")} • #${t.matchCode}", color = CreamWhite) },
            text = {
                Column {
                    OutlinedTextField(roomIdInput, { roomIdInput = it }, label = { Text(bi(bn, "ফ্রি ফায়ার রুম আইডি", "Free Fire Room ID")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(roomPassInput, { roomPassInput = it }, label = { Text(bi(bn, "রুম পাসওয়ার্ড", "Room Password")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "রিলিজ ও অ্যালার্ট", "RELEASE & ALERT"),
                    height = 40.dp,
                    onClick = {
                        if (roomIdInput.isNotBlank()) {
                            onReleaseRoom(t, roomIdInput, roomPassInput)
                            releaseTarget = null
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { releaseTarget = null }) { Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray) } }
        )
    }

    // Upgraded Match Builder with Drafts, Mode Defaults & Up-to-5 Prize Tiers
    if (showCreateDialog) {
        AdminMatchBuilderDialog(
            editingDraft = editingDraft,
            isClone = isCloneMode,
            modeTemplates = modeTemplates,
            onDismiss = { showCreateDialog = false; editingDraft = null; isCloneMode = false },
            onSave = { exId, title, code, cat, map, prize, kill, fee, minP, maxP, hrs, hp, lim, skill, rType, rId, rPass, holders, tiers, rBn, rEn, pBn, pEn, cBn, cEn, isAdmCh, asDraft ->
                onSaveTournamentWithTiers(
                    exId, title, code, cat, map, prize, kill, fee, minP, maxP, hrs, hp, lim, skill, rType, rId, rPass, holders, tiers, rBn, rEn, pBn, pEn, cBn, cEn, isAdmCh, asDraft
                )
                showCreateDialog = false
                editingDraft = null
                isCloneMode = false
            }
        )
    }
}

@Composable
private fun MiniStatusStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = FZTabularStyle.copy(fontSize = 19.sp, color = color, fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MutedGray)
    }
}

@Composable
private fun CommandTile(
    module: AdminModule,
    badgeCount: Int,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, module.accent.copy(alpha = 0.35f)),
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(module.accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(14.dp)
        ) {
            if (badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = module.accent,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        badgeCount.toString(),
                        color = if (module.accent == MoltenGold || module.accent == LiveCyan || module.accent == EmeraldGreen) Color.Black else Color.White,
                        style = FZTabularStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(module.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(module.icon, module.title(isBangla), tint = module.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(module.title(isBangla), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CreamWhite, maxLines = 1)
                Text(module.sub(isBangla), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MutedGray, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AdminRoomsPanel(
    isSuperAdmin: Boolean,
    tournaments: List<Tournament>,
    isBangla: Boolean,
    onCreateClick: () -> Unit,
    onEditDraft: (Tournament) -> Unit,
    onCloneClick: (Tournament) -> Unit,
    onPublishDraft: (Tournament) -> Unit,
    onSetArchived: (Tournament, Boolean) -> Unit,
    onReleaseClick: (Tournament) -> Unit,
    onNotifyNonJoined: (Tournament) -> Unit,
    onCancelRefund: (Tournament, String) -> Unit,
    onDeleteTournament: (Tournament) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("LIVE") }
    val draftList = tournaments.filter { it.status == "DRAFT" }
    val archivedList = tournaments.filter { it.isAutoArchived }
    val liveList = tournaments.filter { it.status != "DRAFT" && !it.isAutoArchived }
    val base = when (filterMode) {
        "DRAFTS" -> draftList
        "ARCHIVED" -> archivedList
        else -> liveList
    }
    val filtered = base.filter {
        val q = search.trim().lowercase()
        q.isEmpty() || it.matchCode.lowercase().contains(q) || it.title.lowercase().contains(q) || it.mapName.lowercase().contains(q)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isSuperAdmin) {
            FZGradientButton(
                text = bi(isBangla, "নতুন ম্যাচ / ড্রাফট তৈরি করুন", "CREATE NEW MATCH / DRAFT"),
                leadingIcon = Icons.Rounded.Add,
                onClick = onCreateClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "LIVE" to bi(isBangla, "সক্রিয় (${liveList.size})", "Active (${liveList.size})"),
                "DRAFTS" to bi(isBangla, "ড্রাফট (${draftList.size})", "Drafts (${draftList.size})"),
                "ARCHIVED" to bi(isBangla, "আর্কাইভ (${archivedList.size})", "Archive (${archivedList.size})")
            ).forEach { (key, lbl) ->
                val sel = filterMode == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) FlameOrange else SlateSurface,
                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                    modifier = Modifier.weight(1f).height(48.dp).clickable { filterMode = key }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text(bi(isBangla, "ম্যাচ কোড বা ম্যাপ খুঁজুন", "Search match code or map")) },
            colors = adminFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (filtered.isEmpty()) {
            EmptyStateView(
                title = if (filterMode == "DRAFTS") bi(isBangla, "কোনো ড্রাফট নেই", "No Drafts Saved") else bi(isBangla, "কোনো রুম পাওয়া যায়নি", "No Rooms Found"),
                subtitle = bi(isBangla, "উপরের বাটনে ক্লিক করে নতুন ম্যাচ বা ড্রাফট তৈরি করুন।", "Tap the button above to create a match or save a draft.")
            )
        } else {
            filtered.forEach { t ->
                FZCard(borderColor = if (t.isDraft) MoltenGold.copy(alpha = 0.6f) else if (t.belowMin) MoltenGold.copy(alpha = 0.4f) else SlateBorder) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("#${t.matchCode} • ${t.title}", style = MaterialTheme.typography.titleSmall, color = CreamWhite, modifier = Modifier.weight(1f))
                        Text(
                            localizedMatchStatus(t.status, isBangla),
                            style = MaterialTheme.typography.labelSmall.copy(color = if (t.isDraft) MoltenGold else if (t.status == "LIVE") LiveCyan else FlameOrange, fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        "${localizedCategoryLabel(t.parsedCategory, isBangla)} • ${localizedMapName(t.mapName, isBangla)} • ${t.joinedCount}/${t.maxPlayers} (Min ${t.minPlayers}) • ৳${t.entryFee} • ${t.prizeHoldersCount} Tiers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                    Spacer(Modifier.height(8.dp))
                    if (t.isDraft && isSuperAdmin) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onEditDraft(t) },
                                border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(isBangla, "এডিট", "Edit"), color = LiveCyan)
                            }
                            FZGradientButton(
                                text = bi(isBangla, "পাবলিশ লাইভ", "Publish"),
                                leadingIcon = Icons.Rounded.Publish,
                                height = 48.dp,
                                onClick = { onPublishDraft(t) },
                                modifier = Modifier.weight(1.2f)
                            )
                            IconButton(onClick = { onDeleteTournament(t) }) {
                                Icon(Icons.Rounded.Delete, bi(isBangla, "মুছুন", "Delete"), tint = AlertRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FZGradientButton(
                                text = bi(isBangla, "রুম রিলিজ", "RELEASE"),
                                leadingIcon = Icons.Rounded.VpnKey,
                                height = 48.dp,
                                onClick = { onReleaseClick(t) },
                                modifier = Modifier.weight(1f)
                            )
                            if (isSuperAdmin && t.belowMin) {
                                OutlinedButton(
                                    onClick = { onNotifyNonJoined(t) },
                                    border = BorderStroke(1.dp, MoltenGold),
                                    modifier = Modifier.minimumInteractiveComponentSize().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, bi(isBangla, "অ্যালার্ট পাঠান", "Alert"), tint = MoltenGold, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (isSuperAdmin && t.status != "CANCELED" && t.status != "RESULT") {
                                OutlinedButton(
                                    onClick = { onCancelRefund(t, bi(isBangla, "অ্যাডমিন বাতিল", "Admin cancel")) },
                                    border = BorderStroke(1.dp, AlertRed),
                                    modifier = Modifier.minimumInteractiveComponentSize().height(48.dp)
                                ) { Text(bi(isBangla, "রিফান্ড", "Refund"), color = AlertRed, fontSize = 11.sp) }
                            }
                            if (isSuperAdmin) {
                                IconButton(onClick = { onCloneClick(t) }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        bi(isBangla, "ক্লোন করুন", "Clone match"),
                                        tint = MoltenGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onSetArchived(t, !t.archived) }) {
                                    Icon(
                                        if (t.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        bi(isBangla, "আর্কাইভ টগল", "Toggle archive"),
                                        tint = LiveCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteTournament(t) }) {
                                    Icon(Icons.Rounded.Delete, bi(isBangla, "মুছুন", "Delete"), tint = AlertRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminClanWarsPanel(
    clanWars: List<ClanWar>,
    isBangla: Boolean,
    onSetWarRoom: (ClanWar, String, String) -> Unit,
    onCompleteWar: (ClanWar, Boolean) -> Unit
) {
    var roomTarget by remember { mutableStateOf<ClanWar?>(null) }
    var roomId by remember { mutableStateOf("") }
    var roomPass by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (clanWars.isEmpty()) {
            EmptyStateView(
                bi(isBangla, "কোনো ক্ল্যান ওয়ার নেই", "No Clan Wars Yet"),
                bi(isBangla, "স্কোয়াড ক্যাপ্টেনরা চ্যালেঞ্জ পোস্ট করলে এখানে পরিচালনা করা যাবে।", "Squad captains can post 4v4 wars from My Squad to manage here."),
                icon = Icons.Rounded.Shield
            )
        } else {
            clanWars.forEach { war ->
                val statusColor = when (war.status) {
                    "OPEN" -> LiveCyan
                    "ACCEPTED" -> MoltenGold
                    "LIVE", "COMPLETED" -> EmeraldGreen
                    else -> AlertRed
                }
                FZCard(borderColor = statusColor.copy(alpha = 0.5f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${war.challengerGuildName} [${war.challengerTag}] vs ${war.opponentGuildName.ifBlank { "OPEN" }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Text(war.status, style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.Bold))
                    }
                    Text("${war.title} • ${war.mode} • ${war.mapName} • ${war.stakePoints} PTS", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    if (war.roomId.isNotBlank()) {
                        Text("Room: ${war.roomId} / ${war.roomPassword}", style = FZTabularStyle.copy(fontSize = 12.sp, color = LiveCyan))
                    }
                    if (war.status in listOf("ACCEPTED", "LIVE")) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { roomTarget = war; roomId = war.roomId; roomPass = war.roomPassword },
                                border = BorderStroke(1.dp, LiveCyan),
                                modifier = Modifier.weight(1f)
                            ) { Text(bi(isBangla, "রুম সেট", "Set Room"), color = LiveCyan, fontSize = 11.sp) }
                            FZGradientButton(
                                text = "${war.challengerTag} Win",
                                height = 40.dp,
                                onClick = { onCompleteWar(war, true) },
                                modifier = Modifier.weight(1f)
                            )
                            FZGradientButton(
                                text = "${war.opponentTag.ifBlank { "OPP" }} Win",
                                height = 40.dp,
                                onClick = { onCompleteWar(war, false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else if (war.status == "COMPLETED" && war.winnerGuildName.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(bi(isBangla, "বিজয়ী: ${war.winnerGuildName}", "Winner: ${war.winnerGuildName}"), color = EmeraldGreen, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    roomTarget?.let { war ->
        AlertDialog(
            onDismissRequest = { roomTarget = null },
            containerColor = SlateSurface,
            title = { Text(bi(isBangla, "ক্ল্যান ওয়ার রুম সেট করুন", "Set Clan War Room"), color = CreamWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(roomId, { roomId = it }, label = { Text(bi(isBangla, "রুম আইডি", "Room ID")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(roomPass, { roomPass = it }, label = { Text(bi(isBangla, "পাসওয়ার্ড", "Password")) }, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(isBangla, "পাঠান", "SEND ROOM"),
                    height = 40.dp,
                    onClick = {
                        if (roomId.isNotBlank()) {
                            onSetWarRoom(war, roomId.trim(), roomPass.trim())
                            roomTarget = null
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { roomTarget = null }) { Text(bi(isBangla, "বাতিল", "Cancel"), color = MutedGray) } }
        )
    }
}

@Composable
private fun AdminSupportInboxPanel(
    threads: List<ChatThread>,
    currentUserId: String,
    directory: List<PlayerDirectoryEntry>,
    isBangla: Boolean,
    onOpenThread: (ChatThread) -> Unit
) {
    var filterUnread by remember { mutableStateOf(false) }
    val totalUnread = remember(threads, currentUserId) {
        threads.sumOf { (it.unreadCounts[currentUserId] ?: 0L).coerceAtLeast(0L) }.toInt()
    }
    val visibleThreads = remember(threads, filterUnread, currentUserId) {
        if (filterUnread) threads.filter { (it.unreadCounts[currentUserId] ?: 0L) > 0L } else threads
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (threads.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!filterUnread) EmeraldGreen.copy(alpha = 0.2f) else FZTheme.palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (!filterUnread) EmeraldGreen else SlateBorder),
                    modifier = Modifier.height(48.dp).clickable { filterUnread = false }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            bi(isBangla, "সব (${threads.size})", "All (${threads.size})"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (!filterUnread) EmeraldGreen else MutedGray
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (filterUnread) MoltenGold.copy(alpha = 0.2f) else FZTheme.palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (filterUnread) MoltenGold else SlateBorder),
                    modifier = Modifier.height(48.dp).clickable { filterUnread = true }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            bi(isBangla, "অপঠিত ($totalUnread)", "Unread ($totalUnread)"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (filterUnread) MoltenGold else MutedGray
                        )
                    }
                }
            }
        }
        if (visibleThreads.isEmpty()) {
            EmptyStateView(
                title = if (filterUnread) bi(isBangla, "সব মেসেজ পড়া হয়েছে!", "All Caught Up!")
                else bi(isBangla, "কোনো সাপোর্ট চ্যাট নেই", "No Support Chats Yet"),
                subtitle = bi(
                    isBangla,
                    "প্লেয়াররা Chat Hub থেকে লাইভ সাপোর্টে মেসেজ করলে এখানে দেখাবে।",
                    "Player chats to Official Support will appear here in real time."
                ),
                icon = Icons.Rounded.SupportAgent
            )
        } else {
            visibleThreads.forEach { thread ->
                val unread = (thread.unreadCounts[currentUserId] ?: 0L).toInt()
                val ownerEntry = directory.firstOrNull { it.userId == thread.supportOwnerUid }
                val playerName = ownerEntry?.ign?.ifBlank { thread.title } ?: thread.title.ifBlank { "Player" }
                val timeText = thread.updatedAt?.toDate()?.let {
                    SimpleDateFormat("hh:mm a", Locale.US).format(it)
                } ?: ""
                FZCard(
                    borderColor = if (unread > 0) EmeraldGreen else SlateBorder,
                    onClick = { onOpenThread(thread) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(EmeraldGreen.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SupportAgent, null, tint = EmeraldGreen)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(playerName, style = MaterialTheme.typography.titleSmall, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Rounded.Lock, null, tint = EmeraldGreen, modifier = Modifier.size(12.dp))
                            }
                            if (ownerEntry != null) {
                                Text("FF UID: ${ownerEntry.ffUid}", style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan))
                            }
                            Text(
                                thread.lastMessagePreview.ifBlank { bi(isBangla, "এনক্রিপ্টেড চ্যাট খুলুন", "Open E2EE thread") },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (timeText.isNotBlank()) {
                                Text(timeText, style = MaterialTheme.typography.labelSmall, color = if (unread > 0) EmeraldGreen else MutedGray)
                            }
                            if (unread > 0) {
                                Surface(shape = CircleShape, color = EmeraldGreen) {
                                    Text(
                                        unread.coerceAtMost(99).toString(),
                                        style = FZTabularStyle.copy(fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

