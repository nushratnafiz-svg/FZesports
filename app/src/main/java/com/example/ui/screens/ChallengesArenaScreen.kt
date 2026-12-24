package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ALL_FF_MAPS
import com.example.data.AppSettings
import com.example.data.Challenge
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.data.UserProfile
import com.example.data.VictoryClaim
import com.example.data.Wallet
import com.example.data.bi
import com.example.data.localizedCategoryLabel
import com.example.data.localizedMapName
import com.example.ui.components.ChallengeCrestLogo
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MapBannerArt
import com.example.ui.components.VictoryClaimDialog
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.AlertRed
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
import com.example.ui.theme.VioletAccent

private enum class ChallengeFilter(val en: String, val bn: String) {
    ALL("All", "সব"),
    ADMIN("Admin", "অ্যাডমিন"),
    PLAYER("Player", "প্লেয়ার"),
    MINE("Mine", "আমার")
}

private fun copyChallengeText(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun ChallengesArenaScreen(
    currentUserId: String,
    isStaff: Boolean,
    profile: UserProfile?,
    wallet: Wallet?,
    settings: AppSettings,
    challenges: List<Challenge>,
    myVictoryClaims: List<VictoryClaim>,
    isBusy: Boolean,
    onCreatePlayerChallenge: (mode: MatchCategory, mapName: String, title: String, entryStake: Long, rulesBn: String, rulesEn: String, onDone: () -> Unit) -> Unit,
    onAcceptChallenge: (Challenge) -> Unit,
    onCancelChallenge: (Challenge) -> Unit,
    onSubmitVictoryClaim: (sourceType: String, sourceId: String, sourceTitle: String, category: String, ffUid: String, ign: String, rank: Long, kills: Long, ssData: String, onDone: () -> Unit) -> Unit,
    onOpenWalletAdd: () -> Unit,
    onShowToast: (String) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val feePercent = settings.challengeFeePercent.coerceIn(0L, 30L)
    val currentBalance = wallet?.totalBalance ?: 0L

    var filter by remember { mutableStateOf(ChallengeFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var claimTarget by remember { mutableStateOf<Challenge?>(null) }

    val filtered = remember(challenges, filter, currentUserId) {
        when (filter) {
            ChallengeFilter.ALL -> challenges
            ChallengeFilter.ADMIN -> challenges.filter { it.isAdmin }
            ChallengeFilter.PLAYER -> challenges.filter { !it.isAdmin }
            ChallengeFilter.MINE -> challenges.filter { it.creatorUid == currentUserId || it.opponentUid == currentUserId }
        }
    }

    val openCount = challenges.count { it.status == "OPEN" }
    val activeMineCount = challenges.count {
        (it.creatorUid == currentUserId || it.opponentUid == currentUserId) &&
            it.status in listOf("OPEN", "ACCEPTED", "CLAIM_PENDING")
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
            IconButton(onClick = onBack, modifier = Modifier.testTag("challenges_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = CreamWhite)
            }
            Text(
                bi(bn, "চ্যালেঞ্জ অ্যারেনা", "Challenges Arena"),
                style = MaterialTheme.typography.headlineMedium,
                color = CreamWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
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
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChallengeCrestLogo(size = 54.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        bi(bn, "1v1 ও ইউনিক চ্যালেঞ্জ", "1v1 & Unique Challenges"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CreamWhite
                                    )
                                    Text(
                                        bi(
                                            bn,
                                            "অ্যাডমিন ও প্লেয়ার-মেড চ্যালেঞ্জ • ফিক্সড রুলস • বিজয়ী পান ${100 - feePercent}% পট",
                                            "Admin & Player-made duels • Fixed rules • Winner takes ${100 - feePercent}% pot"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LiveCyan
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniChallengeKpi(bi(bn, "খোলা", "Open"), openCount.toString(), LiveCyan, Modifier.weight(1f))
                                MiniChallengeKpi(bi(bn, "আমার", "Mine"), activeMineCount.toString(), MoltenGold, Modifier.weight(1f))
                                MiniChallengeKpi(bi(bn, "প্ল্যাটফর্ম ফি", "Fee"), "$feePercent%", FlameOrange, Modifier.weight(1f))
                                MiniChallengeKpi(bi(bn, "ব্যালেন্স", "Wallet"), "৳$currentBalance", EmeraldGreen, Modifier.weight(1.2f))
                            }
                            FZGradientButton(
                                text = bi(bn, "+ নতুন প্লেয়ার চ্যালেঞ্জ তৈরি করুন", "+ CREATE PLAYER CHALLENGE"),
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { showCreateDialog = true },
                                tag = "create_player_challenge_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Fixed Rules Notice
            item {
                FZCard(borderColor = SlateBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            bi(bn, "চ্যালেঞ্জের স্থায়ী নিয়ম ও পেমেন্ট নীতি", "Fixed Challenge Rules & Payout Policy"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MoltenGold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        bi(
                            bn,
                            "• উভয় প্লেয়ারের স্টেক এসক্রোতে লক থাকে। খোলা চ্যালেঞ্জ বাতিল করলে সাথে সাথে অটো-রিফান্ড।\n• প্লেয়ার চ্যালেঞ্জে মোট পটের $feePercent% প্ল্যাটফর্ম ফি কেটে বাকি ${100 - feePercent}% বিজয়ী পান।\n• জয়ের পর UID, IGN ও ভিক্টরি স্ক্রিনশট জমা দিন — অ্যাডমিন যাচাই করে FZ ওয়ালেটে পেমেন্ট দেবেন।",
                            "• Both stakes are locked in escrow. Canceling an OPEN challenge refunds immediately.\n• Player Challenges deduct a fixed $feePercent% platform fee; the winner takes ${100 - feePercent}% of the total pot.\n• After winning, submit UID, IGN & victory screenshot — Admin verifies and pays your FZ Wallet."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                }
            }

            // Filters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChallengeFilter.entries.forEach { f ->
                        val selected = filter == f
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) LiveCyan.copy(alpha = 0.22f) else SlateSurface,
                            border = BorderStroke(1.dp, if (selected) LiveCyan else SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { filter = f }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    if (bn) f.bn else f.en,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) LiveCyan else MutedGray
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // List
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = bi(bn, "এখনো কোনো চ্যালেঞ্জ নেই", "No Challenges Yet"),
                        subtitle = bi(
                            bn,
                            "প্রথম প্লেয়ার হিসেবে একটি 1v1 চ্যালেঞ্জ তৈরি করুন বা অ্যাডমিন চ্যালেঞ্জের জন্য অপেক্ষা করুন।",
                            "Be the first to post a 1v1 player challenge or wait for an official Admin Challenge."
                        ),
                        icon = Icons.Rounded.SportsMma
                    )
                }
            } else {
                items(filtered, key = { it.id }) { ch ->
                    val hasMyPendingClaim = myVictoryClaims.any { it.sourceId == ch.id && it.status == "PENDING" }
                    ChallengeCard(
                        challenge = ch,
                        currentUserId = currentUserId,
                        isStaff = isStaff,
                        currentBalance = currentBalance,
                        hasMyPendingClaim = hasMyPendingClaim,
                        isBusy = isBusy,
                        bn = bn,
                        onAccept = { onAcceptChallenge(ch) },
                        onCancel = { onCancelChallenge(ch) },
                        onClaim = { claimTarget = ch },
                        onOpenWalletAdd = onOpenWalletAdd,
                        onCopy = { label, text ->
                            copyChallengeText(context, label, text)
                            onShowToast(bi(bn, "$label কপি হয়েছে!", "$label copied!"))
                        },
                        onOpenFreeFire = {
                            val ff = context.packageManager.getLaunchIntentForPackage("com.dts.freefireth")
                                ?: context.packageManager.getLaunchIntentForPackage("com.dts.freefiremax")
                            if (ff != null) context.startActivity(ff)
                            else onShowToast(bi(bn, "এই ডিভাইসে Free Fire ইনস্টল নেই।", "Free Fire is not installed on this device."))
                        }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlayerChallengeDialog(
            walletBalance = currentBalance,
            feePercent = feePercent,
            isBusy = isBusy,
            onCreate = { mode, map, title, stake, rBn, rEn ->
                onCreatePlayerChallenge(mode, map, title, stake, rBn, rEn) {
                    showCreateDialog = false
                }
            },
            onOpenWalletAdd = {
                showCreateDialog = false
                onOpenWalletAdd()
            },
            onShowToast = onShowToast,
            onDismiss = { showCreateDialog = false }
        )
    }

    claimTarget?.let { target ->
        VictoryClaimDialog(
            sourceTitle = target.title,
            defaultUid = profile?.ffUid.orEmpty(),
            defaultIgn = profile?.ign.orEmpty(),
            maxRank = 1,
            isBusy = isBusy,
            onSubmit = { uid, ign, rank, kills, ssData ->
                onSubmitVictoryClaim(
                    "CHALLENGE",
                    target.id,
                    target.title,
                    target.mode,
                    uid,
                    ign,
                    rank,
                    kills,
                    ssData
                ) { claimTarget = null }
            },
            onShowToast = onShowToast,
            onDismiss = { claimTarget = null }
        )
    }
}

@Composable
private fun MiniChallengeKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MutedGray, maxLines = 1)
            Text(value, style = FZTabularStyle.copy(fontSize = 13.sp, color = color), maxLines = 1)
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: Challenge,
    currentUserId: String,
    isStaff: Boolean,
    currentBalance: Long,
    hasMyPendingClaim: Boolean,
    isBusy: Boolean,
    bn: Boolean,
    onAccept: () -> Unit,
    onCancel: () -> Unit,
    onClaim: () -> Unit,
    onOpenWalletAdd: () -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenFreeFire: () -> Unit
) {
    val parsedMode = runCatching { MatchCategory.valueOf(challenge.mode) }.getOrDefault(MatchCategory.LONE_WOLF)
    val accent = if (challenge.isAdmin) MoltenGold else categoryAccentColor(parsedMode)
    val isCreator = challenge.creatorUid == currentUserId
    val isOpponent = challenge.opponentUid == currentUserId
    val isParticipant = isCreator || isOpponent
    val canSeeRoom = (isParticipant || isStaff) && challenge.roomId.isNotBlank()
    val canAccept = challenge.status == "OPEN" && !isCreator && !challenge.isAdmin
    val balanceShort = challenge.entryStake > 0L && currentBalance < challenge.entryStake

    val statusColor = when (challenge.status) {
        "OPEN" -> LiveCyan
        "ACCEPTED" -> FlameOrange
        "CLAIM_PENDING" -> MoltenGold
        "COMPLETED" -> EmeraldGreen
        else -> AlertRed
    }
    val statusLabel = when (challenge.status) {
        "OPEN" -> bi(bn, "খোলা", "OPEN")
        "ACCEPTED" -> bi(bn, "চলমান", "ACTIVE")
        "CLAIM_PENDING" -> bi(bn, "ক্লেইম যাচাইয়ে", "CLAIM REVIEW")
        "COMPLETED" -> bi(bn, "সম্পন্ন", "COMPLETED")
        "CANCELED" -> bi(bn, "বাতিল", "CANCELED")
        else -> challenge.status
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                MapBannerArt(mapName = challenge.mapName, accent = accent, modifier = Modifier.matchParentSize())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (challenge.isAdmin) MoltenGold.copy(alpha = 0.9f) else VioletAccent.copy(alpha = 0.85f)
                    ) {
                        Text(
                            if (challenge.isAdmin) bi(bn, "অফিশিয়াল অ্যাডমিন", "ADMIN CHALLENGE")
                            else bi(bn, "প্লেয়ার চ্যালেঞ্জ", "PLAYER DUEL"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (challenge.isAdmin) Color.Black else CreamWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.22f), border = BorderStroke(1.dp, statusColor)) {
                        Text(
                            statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(challenge.title, style = MaterialTheme.typography.titleMedium, color = CreamWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${localizedCategoryLabel(parsedMode, bn)} • ${localizedMapName(challenge.mapName, bn)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Versus strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateElevated)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        challenge.creatorIgn.ifBlank { if (challenge.isAdmin) "FZ Admin" else "Player" },
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamWhite,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "VS",
                        style = FZTabularStyle.copy(fontSize = 13.sp, color = FlameOrange, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(
                        challenge.opponentIgn.ifBlank { bi(bn, "প্রতিপক্ষ অপেক্ষায়…", "Waiting opponent…") },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (challenge.opponentIgn.isNotBlank()) LiveCyan else MutedGray,
                        maxLines = 1
                    )
                }

                // Money split row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniChallengeKpi(bi(bn, "এন্ট্রি", "Stake"), "৳${challenge.entryStake}", MoltenGold, Modifier.weight(1f))
                    MiniChallengeKpi(bi(bn, "মোট পট", "Pot"), "৳${challenge.totalPot}", CreamWhite, Modifier.weight(1f))
                    if (!challenge.isAdmin) {
                        MiniChallengeKpi(bi(bn, "ফি ${challenge.platformFeePercent}%", "Fee ${challenge.platformFeePercent}%"), "৳${challenge.platformFeeAmount}", FlameOrange, Modifier.weight(1f))
                    }
                    MiniChallengeKpi(bi(bn, "বিজয়ী", "Winner"), "৳${challenge.winnerPrize}", EmeraldGreen, Modifier.weight(1f))
                }

                val ruleText = if (bn) challenge.rulesBn.ifBlank { challenge.rulesEn } else challenge.rulesEn.ifBlank { challenge.rulesBn }
                if (ruleText.isNotBlank()) {
                    Text(ruleText, style = MaterialTheme.typography.bodySmall, color = MutedGray, maxLines = 3)
                }

                // Room credentials (only participants or staff)
                if (isParticipant || isStaff) {
                    if (canSeeRoom) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldGreen.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LockOpen, null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(bi(bn, "রুম আইডি ও পাসওয়ার্ড", "Room Credentials"), style = MaterialTheme.typography.labelMedium, color = EmeraldGreen)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("ID: ${challenge.roomId}", style = FZTabularStyle.copy(fontSize = 14.sp, color = CreamWhite))
                                    IconButton(onClick = { onCopy("Room ID", challenge.roomId) }) {
                                        Icon(Icons.Rounded.ContentCopy, "Copy Room ID", tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Pass: ${challenge.roomPassword}", style = FZTabularStyle.copy(fontSize = 14.sp, color = CreamWhite))
                                    IconButton(onClick = { onCopy("Room Password", challenge.roomPassword) }) {
                                        Icon(Icons.Rounded.ContentCopy, "Copy Password", tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenFreeFire,
                                    border = BorderStroke(1.dp, LiveCyan),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(bi(bn, "Free Fire খুলুন", "Open Free Fire"), color = LiveCyan, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    } else if (challenge.status == "ACCEPTED") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = MoltenGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                bi(bn, "অ্যাডমিন শীঘ্রই রুম আইডি ও পাসওয়ার্ড পাঠাবেন।", "Waiting for Admin to share Room ID & Password."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MoltenGold
                            )
                        }
                    }
                }

                // Completed winner banner
                if (challenge.status == "COMPLETED" && challenge.winnerIgn.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldGreen.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = MoltenGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                bi(bn, "বিজয়ী: ${challenge.winnerIgn} • পুরস্কার ৳${challenge.winnerPrize}", "Winner: ${challenge.winnerIgn} • Paid ৳${challenge.winnerPrize}"),
                                style = MaterialTheme.typography.labelMedium.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Action buttons
                if (canAccept) {
                    if (balanceShort) {
                        FZGradientButton(
                            text = bi(bn, "ব্যালেন্স কম (৳$currentBalance) — টাকা যোগ করুন", "LOW BALANCE (৳$currentBalance) — ADD MONEY"),
                            onClick = onOpenWalletAdd,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        FZGradientButton(
                            text = if (isBusy) bi(bn, "প্রসেসিং…", "PROCESSING…")
                            else bi(bn, "চ্যালেঞ্জ গ্রহণ করুন (৳${challenge.entryStake})", "ACCEPT CHALLENGE (৳${challenge.entryStake})"),
                            enabled = !isBusy,
                            onClick = onAccept,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else if (isCreator && challenge.status == "OPEN" && !challenge.isAdmin) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AlertRed),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, null, tint = AlertRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi(bn, "বাতিল ও ৳${challenge.entryStake} রিফান্ড নিন", "Cancel & Refund ৳${challenge.entryStake}"), color = AlertRed)
                    }
                }

                if (isParticipant && challenge.status in listOf("ACCEPTED", "CLAIM_PENDING")) {
                    FZGradientButton(
                        text = if (hasMyPendingClaim) bi(bn, "ক্লেইম যাচাইয়ের অপেক্ষায়", "CLAIM PENDING REVIEW")
                        else bi(bn, "বিজয়ী পুরস্কার ক্লেইম করুন", "CLAIM VICTORY PRIZE"),
                        leadingIcon = Icons.Rounded.EmojiEvents,
                        enabled = !isBusy && !hasMyPendingClaim,
                        brush = Brush.horizontalGradient(listOf(MoltenGold, FlameOrange)),
                        onClick = onClaim,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatePlayerChallengeDialog(
    walletBalance: Long,
    feePercent: Long,
    isBusy: Boolean,
    onCreate: (MatchCategory, String, String, Long, String, String) -> Unit,
    onOpenWalletAdd: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val modes = listOf(MatchCategory.LONE_WOLF, MatchCategory.CLASH_SQUAD, MatchCategory.CUSTOM, MatchCategory.BR_SOLO)

    var selectedMode by remember { mutableStateOf(MatchCategory.LONE_WOLF) }
    var selectedMap by remember { mutableStateOf("Bermuda") }
    var titleInput by remember { mutableStateOf("") }
    var stakeAmount by remember { mutableLongStateOf(50L) }
    var stakeText by remember { mutableStateOf("50") }
    var rulesNote by remember { mutableStateOf("") }

    val totalPot = stakeAmount * 2L
    val platformFee = (totalPot * feePercent) / 100L
    val winnerPrize = (totalPot - platformFee).coerceAtLeast(0L)
    val balanceShort = stakeAmount > 0L && walletBalance < stakeAmount

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LiveCyan,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChallengeCrestLogo(size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Text(bi(bn, "নতুন প্লেয়ার চ্যালেঞ্জ", "Create Player Challenge"), style = MaterialTheme.typography.titleLarge, color = CreamWhite)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi(bn, "মোড নির্বাচন করুন", "Select Mode"), style = MaterialTheme.typography.labelMedium, color = LiveCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(modes) { m ->
                        val sel = selectedMode == m
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) FlameOrange else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { selectedMode = m }
                        ) {
                            Text(
                                localizedCategoryLabel(m, bn),
                                style = MaterialTheme.typography.labelSmall.copy(color = if (sel) CreamWhite else MutedGray, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Text(bi(bn, "ম্যাপ নির্বাচন করুন", "Select Map"), style = MaterialTheme.typography.labelMedium, color = LiveCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ALL_FF_MAPS) { m ->
                        val sel = selectedMap == m
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) LiveCyan.copy(alpha = 0.25f) else SlateElevated,
                            border = BorderStroke(1.dp, if (sel) LiveCyan else SlateBorder),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { selectedMap = m }
                        ) {
                            Text(
                                localizedMapName(m, bn),
                                style = MaterialTheme.typography.labelSmall.copy(color = if (sel) LiveCyan else MutedGray, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it.take(48) },
                    label = { Text(bi(bn, "চ্যালেঞ্জের নাম", "Challenge Title")) },
                    placeholder = { Text(bi(bn, "যেমন: ওয়ান ট্যাপ হেডশট 1v1", "e.g. One-Tap Headshot 1v1")) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("challenge_title_input")
                )

                Text(bi(bn, "এন্ট্রি স্টেক (৳)", "Entry Stake (৳)"), style = MaterialTheme.typography.labelMedium, color = MoltenGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(20L, 50L, 100L, 200L, 500L)) { preset ->
                        val sel = stakeAmount == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) MoltenGold else SlateElevated,
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                stakeAmount = preset
                                stakeText = preset.toString()
                            }
                        ) {
                            Text(
                                "৳$preset",
                                style = FZTabularStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.Black else CreamWhite),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = stakeText,
                    onValueChange = {
                        val clean = it.filter(Char::isDigit).take(5)
                        stakeText = clean
                        stakeAmount = clean.toLongOrNull() ?: 0L
                    },
                    label = { Text(bi(bn, "কাস্টম স্টেক (সর্বনিম্ন ৳10)", "Custom Stake (min ৳10)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )

                // Live 10% platform fee & pot breakdown
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, if (balanceShort) AlertRed else EmeraldGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "মোট পট (2× ৳$stakeAmount)", "Total Pot (2× ৳$stakeAmount)"), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                            Text("৳$totalPot", style = FZTabularStyle.copy(fontSize = 13.sp, color = CreamWhite))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "প্ল্যাটফর্ম ফি ($feePercent%)", "Platform Fee ($feePercent%)"), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                            Text("-৳$platformFee", style = FZTabularStyle.copy(fontSize = 13.sp, color = FlameOrange))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "বিজয়ীর পুরস্কার (${100 - feePercent}%)", "Winner Prize (${100 - feePercent}%)"), style = MaterialTheme.typography.labelMedium, color = EmeraldGreen)
                            Text("৳$winnerPrize", style = FZTabularStyle.copy(fontSize = 15.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold))
                        }
                        Text(
                            bi(bn, "আপনার FZ ওয়ালেট ব্যালেন্স: ৳$walletBalance", "Your FZ Wallet Balance: ৳$walletBalance"),
                            style = FZTabularStyle.copy(fontSize = 11.sp, color = if (balanceShort) AlertRed else LiveCyan)
                        )
                    }
                }

                OutlinedTextField(
                    value = rulesNote,
                    onValueChange = { rulesNote = it.take(180) },
                    label = { Text(bi(bn, "অতিরিক্ত নিয়ম (ঐচ্ছিক)", "Extra Rules (Optional)")) },
                    placeholder = { Text(bi(bn, "ফিক্সড রুলস অটো যুক্ত হবে।", "Fixed challenge rules apply automatically.")) },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (balanceShort) {
                FZGradientButton(
                    text = bi(bn, "টাকা যোগ করুন", "ADD MONEY"),
                    height = 42.dp,
                    onClick = onOpenWalletAdd
                )
            } else {
                FZGradientButton(
                    text = if (isBusy) bi(bn, "পোস্ট হচ্ছে…", "POSTING…") else bi(bn, "পোস্ট করুন (৳$stakeAmount)", "POST (৳$stakeAmount)"),
                    enabled = !isBusy,
                    height = 42.dp,
                    tag = "challenge_post_confirm_button",
                    onClick = {
                        when {
                            stakeAmount < 10L -> onShowToast(bi(bn, "ন্যূনতম এন্ট্রি স্টেক ৳10।", "Minimum entry stake is ৳10."))
                            else -> {
                                val resolvedTitle = titleInput.trim().ifBlank { "${localizedCategoryLabel(selectedMode, false)} 1v1" }
                                val baseRulesBn = "স্থায়ী নিয়ম: হ্যাক, টিমিং, প্যানেল নিষিদ্ধ। জয়ের পর UID, IGN ও ভিক্টরি স্ক্রিনশট জমা দিন। ${rulesNote.trim()}".trim()
                                val baseRulesEn = "Fixed rules: No hacks, teaming, or panels. Submit UID, IGN & victory screenshot to claim. ${rulesNote.trim()}".trim()
                                onCreate(selectedMode, selectedMap, resolvedTitle, stakeAmount, baseRulesBn, baseRulesEn)
                            }
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel, color = MutedGray) }
        }
    )
}
