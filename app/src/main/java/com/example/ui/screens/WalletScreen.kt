package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.DIAMOND_PACKS
import com.example.data.DiamondPack
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.LuckyVoucher
import com.example.data.PaymentProof
import com.example.data.TxMethod
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.bi
import com.example.data.localizedTxMethod
import com.example.data.localizedTxStatus
import com.example.data.localizedTxType
import com.example.ui.components.AnimatedBalanceText
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.FZLogoBadge
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BkashPink
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.Obsidian
import com.example.ui.theme.RocketPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.UpayBlue
import com.example.ui.theme.WalletCardGradient
import kotlinx.coroutines.launch

enum class WalletSubTab { ADD_MONEY, WITHDRAW, DIAMONDS, PROOFS, LEDGER }

@Composable
fun WalletScreen(
    profile: UserProfile?,
    wallet: Wallet?,
    settings: AppSettings,
    transactions: List<WalletTransaction>,
    paymentProofs: List<PaymentProof>,
    luckyVouchers: List<LuckyVoucher> = emptyList(),
    isBusy: Boolean,
    initialTab: WalletSubTab = WalletSubTab.ADD_MONEY,
    onSubmitDeposit: (TxMethod, Long, String, String, String, () -> Unit) -> Unit,
    onRequestWithdraw: (TxMethod, Long, String) -> Unit,
    onCancelWithdraw: (String) -> Unit,
    onRedeemDiamonds: (DiamondPack, String) -> Unit,
    onRedeemPromo: (String) -> Unit = {},
    onOpenLuckyDraw: () -> Unit = {},
    onShowToast: (String, Boolean) -> Unit,
    onToggleLanguage: (Boolean) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var zoomSsUri by remember { mutableStateOf<String?>(null) }

    fun preferredWalletNumber(method: TxMethod): String = when (method) {
        TxMethod.BKASH -> profile?.bkashNumber?.ifBlank { profile.phone }.orEmpty()
        TxMethod.NAGAD -> profile?.nagadNumber?.ifBlank { profile.phone }.orEmpty()
        else -> profile?.phone.orEmpty()
    }

    val knownSavedNumbers = setOf(
        "",
        profile?.phone.orEmpty(),
        profile?.bkashNumber.orEmpty(),
        profile?.nagadNumber.orEmpty()
    )

    // Add money form state
    var depMethod by remember { mutableStateOf(TxMethod.BKASH) }
    var depAmount by remember { mutableStateOf("100") }
    var depSender by remember(profile?.bkashNumber, profile?.nagadNumber, profile?.phone) {
        mutableStateOf(preferredWalletNumber(depMethod))
    }
    var depTrx by remember { mutableStateOf("") }
    var depSsData by remember { mutableStateOf("") }
    var depSsKb by remember { mutableStateOf(0) }
    var isProcessingSs by remember { mutableStateOf(false) }

    // Withdraw state
    var wdMethod by remember { mutableStateOf(TxMethod.BKASH) }
    var wdAmount by remember { mutableStateOf("100") }
    var wdNumber by remember(profile?.bkashNumber, profile?.nagadNumber, profile?.phone) {
        mutableStateOf(preferredWalletNumber(wdMethod))
    }

    // Diamond store state
    var diamondUid by remember(profile?.ffUid) { mutableStateOf(profile?.ffUid.orEmpty()) }
    var ledgerFilter by remember { mutableStateOf("ALL") }
    var promoInput by remember { mutableStateOf("") }

    fun handlePickedScreenshot(uri: Uri?) {
        if (uri == null) return
        isProcessingSs = true
        scope.launch {
            try {
                ImageCompressor.compressUriToDataUri(context, uri)
                    .onSuccess {
                        depSsData = it.dataUri
                        depSsKb = it.sizeKb
                        onShowToast(
                            bi(bn, "স্ক্রিনশট কম্প্রেসড (${it.sizeKb} KB) ও প্রস্তুত!", "Screenshot compressed (${it.sizeKb} KB) & ready!"),
                            false
                        )
                    }
                    .onFailure { err ->
                        val reason = err.localizedMessage?.take(90).orEmpty()
                        onShowToast(
                            bi(
                                bn,
                                "স্ক্রিনশট প্রসেস করা যায়নি${if (reason.isNotBlank()) ": $reason" else "।"}",
                                "Could not process screenshot${if (reason.isNotBlank()) ": $reason" else "."}"
                            ),
                            true
                        )
                    }
            } finally {
                isProcessingSs = false
            }
        }
    }

    val legacyImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        handlePickedScreenshot(uri)
    }

    val ssPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        handlePickedScreenshot(uri)
    }

    fun launchScreenshotPicker() {
        if (isProcessingSs) return
        try {
            ssPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            try {
                legacyImagePicker.launch("image/*")
            } catch (_: Exception) {
                onShowToast(bi(bn, "গ্যালারি খোলা যায়নি।", "Could not open image picker."), true)
            }
        } catch (_: Exception) {
            try {
                legacyImagePicker.launch("image/*")
            } catch (_: Exception) {
                onShowToast(bi(bn, "গ্যালারি খোলা যায়নি।", "Could not open image picker."), true)
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlameOrange,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated,
        focusedLabelColor = FlameOrange,
        unfocusedLabelColor = MutedGray
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Obsidian),
        contentPadding = PaddingValues(bottom = 116.dp)
    ) {
        // Header with compact BN / EN pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.walletTitle, style = MaterialTheme.typography.headlineMedium, color = CreamWhite)
                LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            }
        }
        // Digital Official FZ Wallet Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(WalletCardGradient)
                    .border(1.dp, FlameOrange.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FZLogoBadge(size = 34.dp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(s.walletTitle, style = MaterialTheme.typography.labelLarge.copy(color = MoltenGold))
                                Text(wallet?.walletId ?: "FZW-ACTIVE", style = FZTabularStyle.copy(fontSize = 11.sp, color = MutedGray))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f))
                        ) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Verified, null, tint = EmeraldGreen, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.verifiedBadge, style = MaterialTheme.typography.labelSmall.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold))
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(s.totalBalance, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                    AnimatedBalanceText(wallet?.totalBalance ?: 0L, prefix = "৳", fontSize = 36f, color = CreamWhite)
                    Spacer(Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BucketPill(s.depositBal, wallet?.depositBalance ?: 0L, LiveCyan, Modifier.weight(1f))
                        BucketPill(s.winningBal, wallet?.winningBalance ?: 0L, EmeraldGreen, Modifier.weight(1f))
                        BucketPill(s.bonusBal, wallet?.bonusBalance ?: 0L, MoltenGold, Modifier.weight(1f))
                    }
                }
            }
        }

        // Cashflow Split Analytics Card (Deposited vs Match Winnings vs Spent)
        item {
            val totalDep = remember(transactions) {
                transactions.filter { it.parsedType == TxType.DEPOSIT && it.parsedStatus == TxStatus.APPROVED }.sumOf { it.amount }
            }
            val totalWon = remember(transactions) {
                transactions.filter { it.parsedType == TxType.WINNING && it.parsedStatus == TxStatus.COMPLETED }.sumOf { it.amount }
            }
            val totalSpent = remember(transactions) {
                transactions.filter { it.parsedType == TxType.ENTRY_FEE }.sumOf { it.amount }
            }
            val sumFlow = (totalDep + totalWon + totalSpent).coerceAtLeast(1L).toFloat()
            FZCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                borderColor = LiveCyan.copy(alpha = 0.35f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(66.dp)) {
                            val stroke = 9.dp.toPx()
                            val pad = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            if (totalDep + totalWon + totalSpent == 0L) {
                                drawArc(SlateBorder, 0f, 360f, false, topLeft = Offset(pad, pad), size = arcSize, style = Stroke(stroke))
                            } else {
                                var start = -90f
                                val slices = listOf(
                                    LiveCyan to (totalDep / sumFlow) * 360f,
                                    EmeraldGreen to (totalWon / sumFlow) * 360f,
                                    FlameOrange to (totalSpent / sumFlow) * 360f
                                )
                                slices.forEach { (col, sweep) ->
                                    if (sweep > 1f) {
                                        drawArc(
                                            color = col,
                                            startAngle = start,
                                            sweepAngle = (sweep - 4f).coerceAtLeast(1f),
                                            useCenter = false,
                                            topLeft = Offset(pad, pad),
                                            size = arcSize,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                        start += sweep
                                    }
                                }
                            }
                        }
                        Text("BDT", style = FZTabularStyle.copy(fontSize = 10.sp, color = MutedGray, fontWeight = FontWeight.Bold))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(bi(bn, "ওয়ালেট ক্যাশফ্লো বিশ্লেষণ", "WALLET CASHFLOW ANALYTICS"), style = MaterialTheme.typography.labelLarge.copy(color = CreamWhite, fontWeight = FontWeight.Bold))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "ডিপোজিট", "Deposited"), style = MaterialTheme.typography.labelSmall, color = LiveCyan)
                            Text("৳$totalDep", style = FZTabularStyle.copy(fontSize = 12.sp, color = LiveCyan, fontWeight = FontWeight.Bold))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "ম্যাচ জয়", "Winnings"), style = MaterialTheme.typography.labelSmall, color = EmeraldGreen)
                            Text("৳$totalWon", style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen, fontWeight = FontWeight.Bold))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bi(bn, "এন্ট্রি খরচ", "Entry Spent"), style = MaterialTheme.typography.labelSmall, color = FlameOrange)
                            Text("৳$totalSpent", style = FZTabularStyle.copy(fontSize = 12.sp, color = FlameOrange, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Available Free Match Pass Vouchers Strip
        item {
            val activeVouchers = remember(luckyVouchers) { luckyVouchers.filter { it.status == "AVAILABLE" } }
            FZCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                borderColor = if (activeVouchers.isNotEmpty()) EmeraldGreen.copy(alpha = 0.55f) else MoltenGold.copy(alpha = 0.4f),
                onClick = onOpenLuckyDraw
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            if (activeVouchers.isNotEmpty()) Icons.Rounded.ConfirmationNumber else Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = if (activeVouchers.isNotEmpty()) EmeraldGreen else MoltenGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                if (activeVouchers.isNotEmpty()) bi(bn, "${activeVouchers.size}টি ফ্রি ম্যাচ পাস সক্রিয়", "${activeVouchers.size} Free Match Pass Available")
                                else bi(bn, "লাকি ড্র অ্যারেনা • ৳৫০০+ এ ফ্রি পাস", "Lucky Draw Arena • Free Match at ৳500+"),
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamWhite
                            )
                            Text(
                                if (activeVouchers.isNotEmpty()) activeVouchers.take(3).joinToString(" • ") { "${it.voucherCode} (≤৳${it.maxEntryFee})" }
                                else bi(bn, "৳৫০০+ ম্যাচ খেললেই ফ্রি ম্যাচ পাস ও র‍্যান্ডম স্পিন", "Unlock Guaranteed Pass + Random Spin Wheel"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeVouchers.isNotEmpty()) EmeraldGreen else MoltenGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(bi(bn, "খুলুন →", "OPEN →"), style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold))
                }
            }
        }

        // Promo Code Redemption Card
        item {
            FZCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                borderColor = MoltenGold.copy(alpha = 0.4f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' }.take(24) },
                        label = { Text(bi(bn, "প্রোমো কোড", "Promo Code")) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("wallet_promo_input")
                    )
                    FZGradientButton(
                        text = bi(bn, "রিডিম", "APPLY"),
                        height = 48.dp,
                        enabled = !isBusy && promoInput.length >= 2,
                        onClick = {
                            onRedeemPromo(promoInput)
                            promoInput = ""
                        },
                        modifier = Modifier.width(96.dp),
                        tag = "wallet_promo_apply_button"
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Sub-Tab Selector
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    WalletSubTab.ADD_MONEY to s.addMoney,
                    WalletSubTab.WITHDRAW to s.withdraw,
                    WalletSubTab.DIAMONDS to s.diamondStore,
                    WalletSubTab.PROOFS to s.proofs,
                    WalletSubTab.LEDGER to s.ledger,
                )
                items(tabs) { (tab, label) ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) FlameOrange else SlateSurface,
                        border = BorderStroke(1.dp, if (selected) FlameOrange else SlateBorder),
                        modifier = Modifier.clickable { activeTab = tab }.testTag("wallet_tab_${tab.name}")
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.copy(color = if (selected) CreamWhite else MutedGray, fontSize = 12.sp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        when (activeTab) {
            WalletSubTab.ADD_MONEY -> item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    FZCard {
                        Text(bi(bn, "ম্যানুয়াল ডিপোজিট • স্ক্রিনশট আবশ্যক", "MANUAL DEPOSIT • SCREENSHOT REQUIRED"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                        Spacer(Modifier.height(6.dp))
                        Text(settings.paymentInstructions, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                        Spacer(Modifier.height(12.dp))

                        // Payment Method Picker
                        val methods = listOf(
                            Triple(TxMethod.BKASH, settings.bkashNumber, BkashPink) to settings.bkashType,
                            Triple(TxMethod.NAGAD, settings.nagadNumber, NagadOrange) to settings.nagadType,
                            Triple(TxMethod.ROCKET, settings.rocketNumber, RocketPurple) to settings.rocketType,
                        ) + if (settings.upayNumber.isNotBlank()) listOf(Triple(TxMethod.UPAY, settings.upayNumber, UpayBlue) to settings.upayType) else emptyList()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            methods.forEach { (m, _) ->
                                val selected = depMethod == m.first
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) m.third.copy(alpha = 0.22f) else SlateElevated,
                                    border = BorderStroke(1.dp, if (selected) m.third else SlateBorder),
                                    modifier = Modifier.weight(1f).height(44.dp).clickable {
                                        depMethod = m.first
                                        if (depSender in knownSavedNumbers) {
                                            depSender = preferredWalletNumber(m.first)
                                        }
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(localizedTxMethod(m.first, bn), style = MaterialTheme.typography.labelLarge.copy(color = if (selected) m.third else MutedGray, fontSize = 12.sp))
                                    }
                                }
                            }
                        }

                        val selectedInfo = methods.firstOrNull { it.first.first == depMethod } ?: methods.first()
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = selectedInfo.first.third.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, selectedInfo.first.third.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${localizedTxMethod(depMethod, bn)} (${selectedInfo.second}) • ${bi(bn, "সেন্ড মানি", "Send Money")}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                    Text(selectedInfo.first.second.ifBlank { bi(bn, "সেট করা হয়নি", "Not configured") }, style = FZTabularStyle.copy(fontSize = 19.sp, color = CreamWhite))
                                }
                                IconButton(onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Number", selectedInfo.first.second))
                                    onShowToast(bi(bn, "${localizedTxMethod(depMethod, true)} নম্বর কপি হয়েছে!", "${depMethod.name} number copied!"), false)
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, s.copy, tint = selectedInfo.first.third)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        // Amount preset chips
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("50", "100", "200", "500", "1000").forEach { amt ->
                                val sel = depAmount == amt
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) FlameOrange else SlateElevated,
                                    border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().height(38.dp).clickable { depAmount = amt }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("৳$amt", style = FZTabularStyle.copy(fontSize = 12.sp, color = CreamWhite))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = depAmount,
                            onValueChange = { depAmount = it.filter(Char::isDigit).take(6) },
                            label = { Text(bi(bn, "1. টাকার পরিমাণ (৳${settings.minDeposit}–৳${settings.maxDeposit}) *", "1. Amount (৳${settings.minDeposit}–৳${settings.maxDeposit}) *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = depSender,
                            onValueChange = { depSender = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text(bi(bn, "2. প্রেরকের মোবাইল নম্বর *", "2. Sender Mobile Number *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("deposit_sender_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = depTrx,
                            onValueChange = { depTrx = it.uppercase().take(30) },
                            label = { Text(bi(bn, "3. ট্রানজেকশন আইডি (TrxID) *", "3. Unique Transaction ID (TrxID) *")) },
                            singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("deposit_trx_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        // Mandatory Screenshot Picker
                        OutlinedButton(
                            onClick = { launchScreenshotPicker() },
                            enabled = !isProcessingSs && !isBusy,
                            border = BorderStroke(1.dp, if (depSsData.isNotBlank()) EmeraldGreen else FlameOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("deposit_screenshot_button")
                        ) {
                            if (isProcessingSs) {
                                CircularProgressIndicator(
                                    color = FlameOrange,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    if (depSsData.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                                    null,
                                    tint = if (depSsData.isNotBlank()) EmeraldGreen else FlameOrange
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    isProcessingSs -> bi(bn, "স্ক্রিনশট প্রসেস হচ্ছে…", "Processing screenshot…")
                                    depSsData.isNotBlank() -> bi(bn, "4. স্ক্রিনশট যুক্ত ($depSsKb KB) • বদলাতে ট্যাপ করুন", "4. Screenshot Attached ($depSsKb KB) • Tap to Replace")
                                    else -> bi(bn, "4. পেমেন্ট স্ক্রিনশট আপলোড করুন (আবশ্যক) *", "4. Upload Payment Screenshot (Required) *")
                                },
                                color = if (depSsData.isNotBlank()) EmeraldGreen else CreamWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (depSsData.isNotBlank()) {
                            val bmp = remember(depSsData) { ImageCompressor.decodeDataUri(depSsData) }
                            bmp?.let {
                                Spacer(Modifier.height(8.dp))
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = s.screenshotProof,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { zoomSsUri = depSsData }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        FZGradientButton(
                            text = when {
                                isProcessingSs -> bi(bn, "স্ক্রিনশট প্রস্তুত হচ্ছে…", "PROCESSING IMAGE…")
                                isBusy -> bi(bn, "জমা হচ্ছে…", "SUBMITTING…")
                                else -> bi(bn, "যাচাইয়ের জন্য ডিপোজিট জমা দিন", "SUBMIT DEPOSIT FOR REVIEW")
                            },
                            enabled = !isBusy && !isProcessingSs,
                            onClick = {
                                val amt = depAmount.toLongOrNull() ?: 0L
                                val cleanSender = depSender.trim()
                                val cleanTrx = depTrx.trim()
                                when {
                                    amt < settings.minDeposit || amt > settings.maxDeposit ->
                                        onShowToast(
                                            bi(bn, "টাকার পরিমাণ ৳${settings.minDeposit} থেকে ৳${settings.maxDeposit} এর মধ্যে হতে হবে।", "Amount must be between ৳${settings.minDeposit} and ৳${settings.maxDeposit}."),
                                            true
                                        )
                                    cleanSender.length < 10 ->
                                        onShowToast(bi(bn, "সঠিক প্রেরকের মোবাইল নম্বর দিন।", "Enter a valid sender mobile number."), true)
                                    cleanTrx.length < 4 ->
                                        onShowToast(bi(bn, "সঠিক TrxID দিন (কমপক্ষে 4 অক্ষর)।", "Enter a valid TrxID (at least 4 characters)."), true)
                                    depSsData.isBlank() ->
                                        onShowToast(bi(bn, "পেমেন্ট স্ক্রিনশট অবশ্যই আপলোড করতে হবে।", "Please upload your payment screenshot first."), true)
                                    else -> onSubmitDeposit(depMethod, amt, cleanSender, cleanTrx, depSsData) {
                                        depTrx = ""
                                        depSsData = ""
                                        depSsKb = 0
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "deposit_submit_button"
                        )
                    }
                }
            }

            WalletSubTab.WITHDRAW -> item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    FZCard {
                        Text(bi(bn, "উইনিং উত্তোলন করুন", "WITHDRAW WINNINGS"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                        Text(
                            bi(
                                bn,
                                "উত্তোলনযোগ্য ব্যালেন্স: ৳${wallet?.winningBalance ?: 0L} • ফি: ${settings.withdrawFeePercent}%",
                                "Available Winning Balance: ৳${wallet?.winningBalance ?: 0L} • Fee: ${settings.withdrawFeePercent}%"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldGreen
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(TxMethod.BKASH to BkashPink, TxMethod.NAGAD to NagadOrange, TxMethod.ROCKET to RocketPurple).forEach { (m, c) ->
                                val sel = wdMethod == m
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) c.copy(alpha = 0.22f) else SlateElevated,
                                    border = BorderStroke(1.dp, if (sel) c else SlateBorder),
                                    modifier = Modifier.weight(1f).height(44.dp).clickable {
                                        wdMethod = m
                                        if (wdNumber in knownSavedNumbers) {
                                            wdNumber = preferredWalletNumber(m)
                                        }
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(localizedTxMethod(m, bn), style = MaterialTheme.typography.labelLarge.copy(color = if (sel) c else MutedGray))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("100", "200", "500", "1000").forEach { amt ->
                                val sel = wdAmount == amt
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) EmeraldGreen.copy(alpha = 0.25f) else SlateElevated,
                                    border = BorderStroke(1.dp, if (sel) EmeraldGreen else SlateBorder),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().height(36.dp).clickable { wdAmount = amt }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("৳$amt", style = FZTabularStyle.copy(fontSize = 12.sp, color = CreamWhite))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = wdAmount,
                            onValueChange = { wdAmount = it.filter(Char::isDigit).take(6) },
                            label = { Text(bi(bn, "টাকার পরিমাণ (ন্যূনতম ৳${settings.minWithdraw})", "Amount (Min ৳${settings.minWithdraw})")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val wdGross = wdAmount.toLongOrNull() ?: 0L
                        val feeAmt = (wdGross * settings.withdrawFeePercent) / 100L
                        val netAmt = (wdGross - feeAmt).coerceAtLeast(0L)
                        if (wdGross > 0L) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldGreen.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        bi(bn, "নেট পাবেন (ফি ৳$feeAmt বাদে):", "Net Payout (after ৳$feeAmt fee):"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedGray
                                    )
                                    Text(
                                        "৳$netAmt",
                                        style = FZTabularStyle.copy(fontSize = 14.sp, color = EmeraldGreen, fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = wdNumber,
                            onValueChange = { wdNumber = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text(bi(bn, "আপনার ${localizedTxMethod(wdMethod, true)} নম্বর", "Your ${wdMethod.name} Number")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        FZGradientButton(
                            text = if (isBusy) bi(bn, "প্রসেসিং…", "PROCESSING…") else bi(bn, "উইথড্র অনুরোধ পাঠান", "REQUEST WITHDRAWAL"),
                            enabled = !isBusy,
                            onClick = { onRequestWithdraw(wdMethod, wdAmount.toLongOrNull() ?: 0L, wdNumber) },
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(EmeraldGreen, LiveCyan)),
                            modifier = Modifier.fillMaxWidth(),
                            tag = "withdraw_submit_button"
                        )
                    }
                }
            }

            WalletSubTab.DIAMONDS -> {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        FZCard {
                            Text(bi(bn, "Free Fire ডায়মন্ড টপ-আপ", "FREE FIRE DIAMOND TOP-UP"), style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                            Text(
                                bi(
                                    bn,
                                    "উইনিং ব্যালেন্স (৳${wallet?.winningBalance ?: 0L}) দিয়ে যেকোনো UID-তে সরাসরি ডায়মন্ড নিন।",
                                    "Redeem Winning Balance (৳${wallet?.winningBalance ?: 0L}) directly to any UID."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = diamondUid,
                                onValueChange = { diamondUid = it.filter(Char::isDigit).take(15) },
                                label = { Text(bi(bn, "টার্গেট Free Fire UID", "Target Free Fire UID")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                items(DIAMOND_PACKS.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { pack ->
                            FZCard(
                                modifier = Modifier.weight(1f),
                                borderColor = if (pack.tag.isNotBlank()) LiveCyan.copy(alpha = 0.5f) else SlateBorder,
                                onClick = { onRedeemDiamonds(pack, diamondUid) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.Diamond, null, tint = LiveCyan, modifier = Modifier.size(20.dp))
                                    if (pack.tag.isNotBlank()) {
                                        Text(pack.tag, style = MaterialTheme.typography.labelSmall.copy(color = MoltenGold, fontWeight = FontWeight.Bold))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(pack.title, style = MaterialTheme.typography.titleSmall, color = CreamWhite, maxLines = 1)
                                Text("৳${pack.priceBdt}", style = FZTabularStyle.copy(fontSize = 18.sp, color = EmeraldGreen))
                            }
                        }
                    }
                }
            }

            WalletSubTab.PROOFS -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(bi(bn, "FZ Esports কর্তৃক মোট পরিশোধিত", "TOTAL PAID OUT BY FZ ESPORTS"), style = MaterialTheme.typography.labelSmall, color = EmeraldGreen)
                            AnimatedBalanceText(settings.totalPaidOut, prefix = "৳", fontSize = 30f, color = CreamWhite)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (paymentProofs.isEmpty()) {
                    item {
                        EmptyStateView(
                            bi(bn, "ভেরিফায়েড পে-আউট এখানে দেখাবে", "Verified payouts appear here"),
                            bi(bn, "অনুমোদিত প্লেয়ার উইথড্রগুলো মাস্কড নম্বরসহ দেখানো হয়।", "Approved player withdrawals are shown with masked numbers.")
                        )
                    }
                } else {
                    items(paymentProofs, key = { it.id }) { proof ->
                        FZCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${proof.winnerIgn} • ${proof.maskedPhone}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                                    Text("${localizedTxMethod(proof.method, bn)} • ${proof.matchTitle}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                }
                                Text("৳${proof.amount}", style = FZTabularStyle.copy(fontSize = 18.sp, color = EmeraldGreen))
                            }
                        }
                    }
                }
            }

            WalletSubTab.LEDGER -> {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listOf("ALL", "DEPOSIT", "WITHDRAWAL", "WINNING", "ENTRY_FEE", "REFUND", "BONUS")) { f ->
                            val sel = ledgerFilter == f
                            val label = if (f == "ALL") s.all else localizedTxType(f, bn)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) FlameOrange.copy(alpha = 0.22f) else SlateSurface,
                                border = BorderStroke(1.dp, if (sel) FlameOrange else SlateBorder),
                                modifier = Modifier.clickable { ledgerFilter = f }
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = if (sel) FlameOrange else MutedGray), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                val filtered = transactions.filter { ledgerFilter == "ALL" || it.type == ledgerFilter }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            bi(bn, "এখনো কোনো লেনদেন নেই", "No transactions yet"),
                            bi(bn, "ডিপোজিট, এন্ট্রি ফি, উইনিং ও রিফান্ড এখানে দেখাবে।", "Deposits, entry fees, winnings, and refunds show up here.")
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { tx ->
                        val isCredit = tx.parsedType in listOf(TxType.DEPOSIT, TxType.WINNING, TxType.REFUND, TxType.BONUS)
                        val stColor = when (tx.parsedStatus) {
                            TxStatus.APPROVED, TxStatus.PAID, TxStatus.COMPLETED -> EmeraldGreen
                            TxStatus.PENDING -> MoltenGold
                            else -> AlertRed
                        }
                        FZCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${localizedTxType(tx.type, bn)} • ${localizedTxMethod(tx.method, bn)}", style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                                    Text(tx.note.ifBlank { tx.trxId }, style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1)
                                    if (tx.rejectionReason.isNotBlank()) {
                                        Text("${bi(bn, "বাতিলের কারণ", "Rejected")}: ${tx.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = AlertRed)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${if (isCredit) "+" else "-"}৳${tx.amount}",
                                        style = FZTabularStyle.copy(fontSize = 17.sp, color = if (isCredit) EmeraldGreen else CreamWhite)
                                    )
                                    Text(localizedTxStatus(tx.status, bn), style = MaterialTheme.typography.labelSmall.copy(color = stColor, fontWeight = FontWeight.Bold))
                                }
                            }
                            if (tx.parsedType == TxType.WITHDRAWAL && tx.parsedStatus == TxStatus.PENDING) {
                                TextButton(onClick = { onCancelWithdraw(tx.id) }) {
                                    Text(bi(bn, "পেন্ডিং অনুরোধ বাতিল করুন", "Cancel Pending Request"), color = AlertRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomSsUri?.let { ZoomableImageDialog(it, s.screenshotProof) { zoomSsUri = null } }
}

@Composable
private fun BucketPill(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1)
        Text(String.format(Locale.US, "৳%,d", amount), style = FZTabularStyle.copy(fontSize = 15.sp, color = color), maxLines = 1)
    }
}
