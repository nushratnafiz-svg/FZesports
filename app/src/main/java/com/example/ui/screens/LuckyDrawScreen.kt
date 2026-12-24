package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LUCKY_WHEEL_SEGMENTS
import com.example.data.LocalAppStrings
import com.example.data.LuckyDrawRecord
import com.example.data.LuckyVoucher
import com.example.data.LuckyWheelSegment
import com.example.data.MatchCategory
import com.example.data.UserProfile
import com.example.data.bi
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LuckyDrawScreen(
    profile: UserProfile?,
    vouchers: List<LuckyVoucher>,
    draws: List<LuckyDrawRecord>,
    isBusy: Boolean,
    liteMode: Boolean,
    onClaimMilestone500: (onWon: (LuckyVoucher) -> Unit) -> Unit,
    onClaimSpin: (tierIndex: Long, segment: LuckyWheelSegment, onWon: (LuckyVoucher) -> Unit) -> Unit,
    onOpenMatches: () -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = FZTheme.palette
    val bn = LocalAppStrings.current.isBangla
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val spendBdt = profile?.luckySpendBdt ?: 0L
    val milestone500Claimed = draws.any { it.drawType == "MILESTONE_500" }
    val claimedSpinTiers = remember(draws) {
        draws.filter { it.drawType == "SPIN_TIER" }.map { it.tierIndex }.toSet()
    }
    val unlockedSpinTiers = (spendBdt / 500L).coerceAtLeast(0L)
    val availableSpinTiers = remember(unlockedSpinTiers, claimedSpinTiers) {
        if (unlockedSpinTiers <= 0L) emptyList()
        else (1L..unlockedSpinTiers).filter { it !in claimedSpinTiers }
    }
    val nextSpinTierToClaim = availableSpinTiers.firstOrNull()
    val nextMilestoneTarget = ((unlockedSpinTiers + 1L) * 500L)
    val bracketFloor = unlockedSpinTiers * 500L
    val bracketProgress = ((spendBdt - bracketFloor).toFloat() / 500f).coerceIn(0f, 1f)

    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var wonVoucherDialog by remember { mutableStateOf<LuckyVoucher?>(null) }

    fun spinWheel() {
        val tierIdx = nextSpinTierToClaim ?: return
        if (isSpinning || isBusy) return
        isSpinning = true
        val winningIdx = Random.nextInt(LUCKY_WHEEL_SEGMENTS.size)
        val segment = LUCKY_WHEEL_SEGMENTS[winningIdx]
        val sliceSweep = 360f / LUCKY_WHEEL_SEGMENTS.size.toFloat()
        // Pointer sits at 270° (12 o'clock). Slice i starts at (i * sliceSweep - 90°) in base coordinates.
        // Rotating by targetMod aligns slice midpoint with top pointer (270° / -90°).
        val targetSliceOffset = -(winningIdx * sliceSweep + sliceSweep / 2f) + Random.nextFloat() * 18f - 9f
        val currentMod = wheelRotation.value % 360f
        val deltaToTarget = ((targetSliceOffset - currentMod) % 360f + 360f) % 360f
        val extraTurns = if (liteMode) 360f else 360f * 6f
        val targetAngle = wheelRotation.value + extraTurns + deltaToTarget

        scope.launch {
            wheelRotation.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(
                    durationMillis = if (liteMode) 350 else 3200,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1f)
                )
            )
            isSpinning = false
            onClaimSpin(tierIdx, segment) { won ->
                wonVoucherDialog = won
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidian),
        contentPadding = PaddingValues(bottom = 44.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lucky_draw_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, bi(bn, "ফিরে যান", "Back"), tint = CreamWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Casino, null, tint = MoltenGold, modifier = Modifier.size(20.dp))
                        Text(
                            bi(bn, "লাকি ড্র অ্যারেনা", "LUCKY DRAW ARENA"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MoltenGold
                        )
                    }
                    Text(
                        bi(bn, "৳৫০০+ ম্যাচ খেলে ফ্রি এন্ট্রি পাস ও লাকি স্পিন জিতুন", "Play ৳500+ matches to win Free Match Passes & Random Spins"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            }
        }

        // Spend Progress Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(MoltenGold.copy(alpha = 0.16f), palette.primary.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    bi(bn, "মোট ম্যাচ এন্ট্রি খরচ", "TOTAL PAID MATCH PLAY"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGray
                                )
                                Text(
                                    "৳$spendBdt",
                                    style = FZTabularStyle.copy(fontSize = 30.sp, color = MoltenGold, fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldGreen.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "${availableSpinTiers.size}",
                                        style = FZTabularStyle.copy(fontSize = 18.sp, color = EmeraldGreen, fontWeight = FontWeight.ExtraBold)
                                    )
                                    Text(
                                        bi(bn, "স্পিন বাকি", "SPINS READY"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = EmeraldGreen)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                bi(
                                    bn,
                                    "পরবর্তী লাকি স্পিন টিয়ার: ৳$nextMilestoneTarget",
                                    "Next Lucky Spin Tier: ৳$nextMilestoneTarget"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamWhite
                            )
                            Text(
                                "৳$spendBdt / ৳$nextMilestoneTarget",
                                style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.surfaceElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bracketProgress.coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.primary, MoltenGold)))
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Milestone 1: 500+ BDT Guaranteed 1 Free Match Pass
        item {
            val unlocked500 = spendBdt >= 500L
            val pct500 = (spendBdt.toFloat() / 500f).coerceIn(0f, 1f)
            FZCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                borderColor = when {
                    milestone500Claimed -> EmeraldGreen.copy(alpha = 0.5f)
                    unlocked500 -> MoltenGold
                    else -> palette.border
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (unlocked500) MoltenGold else MutedGray).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (milestone500Claimed) Icons.Rounded.CheckCircle else if (unlocked500) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (milestone500Claimed) EmeraldGreen else if (unlocked500) MoltenGold else MutedGray
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            bi(bn, "মাইলস্টোন ১: ৳৫০০+ ম্যাচ খেলুন", "MILESTONE 1: PLAY ৳500+ MATCHES"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CreamWhite
                        )
                        Text(
                            bi(
                                bn,
                                "যেকোনো মোডে ১টি নিশ্চিত ফ্রি ম্যাচ পাস (৳২০০ পর্যন্ত) পান",
                                "Guaranteed 1 Free Match Entry Pass (up to ৳200 entry, any mode)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct500.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (unlocked500) EmeraldGreen else MoltenGold)
                    )
                }
                Spacer(Modifier.height(10.dp))

                when {
                    milestone500Claimed -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldGreen.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    bi(bn, "নিশ্চিত ফ্রি ম্যাচ পাস ক্লেইম সম্পন্ন!", "Guaranteed Free Match Pass Claimed!"),
                                    style = MaterialTheme.typography.labelLarge.copy(color = EmeraldGreen)
                                )
                            }
                        }
                    }
                    unlocked500 -> {
                        FZGradientButton(
                            text = if (isBusy) bi(bn, "প্রসেসিং…", "CLAIMING…") else bi(bn, "১টি ফ্রি ম্যাচ পাস ক্লেইম করুন", "CLAIM 1 FREE MATCH PASS"),
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            enabled = !isBusy && !isSpinning,
                            brush = Brush.horizontalGradient(listOf(MoltenGold, palette.primary)),
                            onClick = {
                                onClaimMilestone500 { won -> wonVoucherDialog = won }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            tag = "lucky_claim_milestone_500_button"
                        )
                    }
                    else -> {
                        Text(
                            bi(
                                bn,
                                "আনলক করতে আর মাত্র ৳${500L - spendBdt} পেইড ম্যাচ বা চ্যালেঞ্জ খেলুন।",
                                "Play ৳${500L - spendBdt} more in paid tournaments or challenges to unlock."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MoltenGold
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Milestone 2: 500–1000+ BDT Spend Bracket Lucky Spin Wheel
        item {
            FZCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                borderColor = LiveCyan.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            bi(bn, "র‍্যান্ডম ফ্রি ম্যাচ লাকি হুইল", "RANDOM FREE MATCH LUCKY WHEEL"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = LiveCyan
                        )
                        Text(
                            bi(
                                bn,
                                "৳৫০০–৳১,০০০+ প্রতিটি ধাপে ১টি স্পিন জিতে নিন র‍্যান্ডম ফ্রি ম্যাচ!",
                                "Every ৳500–৳1,000+ bracket unlocks a wheel spin for a random free match!"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LiveCyan.copy(alpha = 0.16f)
                    ) {
                        Text(
                            "${availableSpinTiers.size}x",
                            style = FZTabularStyle.copy(fontSize = 15.sp, color = LiveCyan, fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Wheel Canvas + Top Pointer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(246.dp)) {
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val sliceSweep = 360f / LUCKY_WHEEL_SEGMENTS.size.toFloat()

                        // Outer metallic rim
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(MoltenGold, palette.primary, LiveCyan, MoltenGold)),
                            radius = radius,
                            center = center
                        )

                        val innerRadius = radius - 10.dp.toPx()
                        rotate(degrees = wheelRotation.value, pivot = center) {
                            LUCKY_WHEEL_SEGMENTS.forEachIndexed { idx, seg ->
                                val startAngle = idx * sliceSweep - 90f
                                val segColor = Color(seg.colorHex)
                                drawArc(
                                    color = segColor.copy(alpha = 0.88f),
                                    startAngle = startAngle,
                                    sweepAngle = sliceSweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                                    size = Size(innerRadius * 2f, innerRadius * 2f)
                                )
                                drawArc(
                                    color = Color(0xFF0E1016),
                                    startAngle = startAngle,
                                    sweepAngle = sliceSweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                                    size = Size(innerRadius * 2f, innerRadius * 2f),
                                    style = Stroke(width = 2.5.dp.toPx())
                                )

                                // Label along wedge angle
                                val midRad = Math.toRadians((startAngle + sliceSweep / 2f).toDouble())
                                val textR = innerRadius * 0.64f
                                val tx = center.x + (textR * cos(midRad)).toFloat()
                                val ty = center.y + (textR * sin(midRad)).toFloat()
                                val label = if (bn) seg.titleBn else seg.titleEn
                                drawContext.canvas.nativeCanvas.apply {
                                    save()
                                    rotate((startAngle + sliceSweep / 2f + 90f), tx, ty)
                                    val paint = Paint().apply {
                                        color = android.graphics.Color.WHITE
                                        textSize = 10.5.sp.toPx()
                                        textAlign = Paint.Align.CENTER
                                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                        setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
                                    }
                                    drawText(label.take(14), tx, ty, paint)
                                    paint.textSize = 9.5.sp.toPx()
                                    paint.color = android.graphics.Color.parseColor("#FFF4C2")
                                    drawText("৳${seg.maxEntryFee}", tx, ty + 13.dp.toPx(), paint)
                                    restore()
                                }
                            }
                        }

                        // Center hub
                        drawCircle(color = Color(0xFF141821), radius = 26.dp.toPx(), center = center)
                        drawCircle(
                            color = MoltenGold,
                            radius = 26.dp.toPx(),
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    // Top Pointer Needle (pointing down into 12 o'clock)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 28.dp, height = 26.dp)
                    ) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2f, size.height)
                            close()
                        }
                        drawPath(path, color = MoltenGold)
                        drawPath(path, color = Color.Black, style = Stroke(width = 2f))
                    }

                    // Center Spin Button
                    Surface(
                        shape = CircleShape,
                        color = if (nextSpinTierToClaim != null) MoltenGold else palette.surfaceElevated,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(enabled = nextSpinTierToClaim != null && !isSpinning && !isBusy) { spinWheel() }
                            .testTag("lucky_wheel_center_spin")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "FZ",
                                style = FZTabularStyle.copy(
                                    fontSize = 13.sp,
                                    color = if (nextSpinTierToClaim != null) Color.Black else MutedGray,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Segment Preview Chips
                LUCKY_WHEEL_SEGMENTS.chunked(3).forEach { rowSegs ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowSegs.forEach { seg ->
                            val segColor = Color(seg.colorHex)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = segColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, segColor.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        if (bn) seg.titleBn else seg.titleEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, color = CreamWhite, fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "≤ ৳${seg.maxEntryFee}",
                                        style = FZTabularStyle.copy(fontSize = 10.sp, color = segColor)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FZGradientButton(
                    text = when {
                        isSpinning -> bi(bn, "হুইল ঘুরছে…", "SPINNING WHEEL…")
                        nextSpinTierToClaim != null -> bi(
                            bn,
                            "লাকি হুইল স্পিন করুন (টিয়ার #$nextSpinTierToClaim)",
                            "SPIN LUCKY WHEEL (TIER #$nextSpinTierToClaim)"
                        )
                        else -> bi(
                            bn,
                            "৳$nextMilestoneTarget খরচে স্পিন আনলক হবে",
                            "REACH ৳$nextMilestoneTarget PLAY SPEND TO SPIN"
                        )
                    },
                    leadingIcon = Icons.Rounded.Casino,
                    enabled = nextSpinTierToClaim != null && !isSpinning && !isBusy,
                    brush = Brush.horizontalGradient(listOf(LiveCyan, MoltenGold)),
                    onClick = { spinWheel() },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "lucky_spin_wheel_button"
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // Voucher Vault Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.ConfirmationNumber, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                    Text(
                        bi(bn, "ফ্রি ম্যাচ পাস ভাউচার ভল্ট", "FREE MATCH PASS VAULT"),
                        style = MaterialTheme.typography.titleMedium,
                        color = CreamWhite
                    )
                }
                Text(
                    "${vouchers.count { it.status == "AVAILABLE" }} ${bi(bn, "টি সক্রিয়", "Active")}",
                    style = FZTabularStyle.copy(fontSize = 12.sp, color = EmeraldGreen)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (vouchers.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateView(
                        title = bi(bn, "এখনো কোনো ফ্রি পাস নেই", "No Free Match Passes Yet"),
                        subtitle = bi(
                            bn,
                            "৳৫০০+ ম্যাচ খেলে মাইলস্টোন ও লাকি হুইল থেকে ফ্রি এন্ট্রি ভাউচার জিতে নিন।",
                            "Reach ৳500+ total match play to claim your guaranteed pass & Lucky Wheel spins."
                        ),
                        icon = Icons.Rounded.ConfirmationNumber
                    )
                }
            }
        } else {
            items(vouchers, key = { it.id }) { v ->
                val available = v.status == "AVAILABLE"
                val accent = if (available) EmeraldGreen else MutedGray
                val catLabel = if (v.category == "ANY") {
                    bi(bn, "যেকোনো ম্যাচ মোড", "Any Match Mode")
                } else {
                    val cat = MatchCategory.entries.firstOrNull { it.name.equals(v.category, true) }
                    if (cat != null) (if (bn) cat.bnLabel else cat.label) else v.category
                }
                FZCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    borderColor = if (available) EmeraldGreen.copy(alpha = 0.55f) else palette.border
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    v.voucherCode,
                                    style = FZTabularStyle.copy(fontSize = 17.sp, color = accent, fontWeight = FontWeight.ExtraBold)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        if (available) bi(bn, "সক্রিয়", "AVAILABLE") else bi(bn, "ব্যবহৃত", "USED"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = accent, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "$catLabel • ${bi(bn, "সর্বোচ্চ এন্ট্রি", "Max Entry")}: ৳${v.maxEntryFee}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamWhite
                            )
                        }
                        if (available) {
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Voucher Code", v.voucherCode))
                                    onShowToast(bi(bn, "ভাউচার কোড ${v.voucherCode} কপি হয়েছে!", "Voucher ${v.voucherCode} copied!"), false)
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, bi(bn, "কোড কপি করুন", "Copy voucher"), tint = LiveCyan)
                            }
                        }
                    }
                    if (available) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = onOpenMatches,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(bi(bn, "ম্যাচে ব্যবহার করুন →", "Use on a Match →"), color = MoltenGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Draw History
        if (draws.isNotEmpty()) {
            item {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.History, null, tint = MutedGray, modifier = Modifier.size(16.dp))
                    Text(
                        bi(bn, "লাকি ড্র ইতিহাস", "DRAW HISTORY"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MutedGray
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            items(draws, key = { it.id }) { d ->
                val dateText = d.createdAt?.toDate()?.let {
                    SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
                } ?: ""
                FZCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.rewardTitle, style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                            Text(
                                "${d.drawType} • ${bi(bn, "খরচ", "Spend")}: ৳${d.spendSnapshot}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGray
                            )
                        }
                        if (dateText.isNotBlank()) {
                            Text(dateText, style = MaterialTheme.typography.labelSmall, color = LiveCyan)
                        }
                    }
                }
            }
        }
    }

    wonVoucherDialog?.let { won ->
        AlertDialog(
            onDismissRequest = { wonVoucherDialog = null },
            containerColor = palette.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MoltenGold)
                    Text(bi(bn, "ফ্রি ম্যাচ পাস জিতেছেন!", "Free Match Pass Won!"), color = MoltenGold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        bi(
                            bn,
                            "অভিনন্দন! আপনার ফ্রি এন্ট্রি ভাউচার ভল্টে যোগ হয়েছে। যেকোনো উপযুক্ত টুর্নামেন্টে জয়েন করার সময় এটি সিলেক্ট করে ৳০ টাকায় খেলতে পারবেন।",
                            "Congratulations! Your Free Entry Voucher is saved in your Vault. Select it inside any eligible tournament's Join sheet to enter for ৳0."
                        ),
                        color = CreamWhite,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(won.voucherCode, style = FZTabularStyle.copy(fontSize = 22.sp, color = EmeraldGreen, fontWeight = FontWeight.ExtraBold))
                            Text(
                                "${won.category} • ${bi(bn, "সর্বোচ্চ ফি", "Max Entry")} ৳${won.maxEntryFee}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamWhite
                            )
                        }
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "ম্যাচ দেখুন", "BROWSE MATCHES"),
                    height = 44.dp,
                    onClick = {
                        wonVoucherDialog = null
                        onOpenMatches()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { wonVoucherDialog = null }) {
                    Text(bi(bn, "ঠিক আছে", "OK"), color = MutedGray)
                }
            }
        )
    }
}
