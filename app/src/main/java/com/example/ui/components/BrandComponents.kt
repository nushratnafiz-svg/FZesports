package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.MatchCategory
import com.example.ui.ToastMessage
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppThemeId
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmberRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.FlameGradient
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.Obsidian
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun FZLogoBadge(
    size: Dp = 36.dp,
    useFull: Boolean = false,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(if (useFull) R.drawable.fz_logo_full else R.drawable.fz_logo_shield),
        contentDescription = "FZ Esports flame shield logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
    )
}

@Composable
fun ThemeQuickPill(
    themeId: AppThemeId,
    onToggle: (AppThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FZTheme.palette
    val next = if (themeId == AppThemeId.INFERNO_FLAME) AppThemeId.CRIMSON_VENOM else AppThemeId.INFERNO_FLAME
    val dotColor = if (themeId == AppThemeId.INFERNO_FLAME) FlameOrange else Color(0xFFFF1E42)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onToggle(next) }
            .testTag("theme_quick_pill"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                )
                Text(
                    text = if (themeId == AppThemeId.INFERNO_FLAME) "FLAME" else "VENOM",
                    style = FZTabularStyle.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LanguageTogglePill(
    isBangla: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FZTheme.palette
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onToggle(!isBangla) }
            .testTag("language_toggle_pill"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(
                modifier = Modifier.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isBangla) palette.primary else Color.Transparent)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BN",
                        style = FZTabularStyle.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBangla) palette.textPrimary else palette.textMuted
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (!isBangla) palette.primary else Color.Transparent)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EN",
                        style = FZTabularStyle.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isBangla) palette.textPrimary else palette.textMuted
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun FZCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Unspecified,
    containerColor: Color = Color.Unspecified,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = FZTheme.palette
    val resolvedBorder = if (borderColor == Color.Unspecified) palette.border else borderColor
    val resolvedContainer = if (containerColor == Color.Unspecified) palette.surface else containerColor
    val mod = if (onClick != null) modifier.clickable { onClick() } else modifier
    Surface(
        modifier = mod,
        shape = RoundedCornerShape(cornerRadius),
        color = resolvedContainer,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun FZGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush? = null,
    leadingIcon: ImageVector? = null,
    height: Dp = 48.dp,
    tag: String = "fz_primary_button"
) {
    val palette = FZTheme.palette
    val activeBrush = brush ?: palette.primaryGradient
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) activeBrush else Brush.linearGradient(listOf(palette.surfaceElevated, palette.surfaceElevated)))
            .border(1.dp, if (enabled) Color.White.copy(alpha = 0.16f) else palette.border, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) palette.textPrimary else palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) palette.textPrimary else palette.textMuted
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LivePulseDot(
    color: Color = LiveCyan,
    size: Dp = 8.dp,
    liteMode: Boolean = false
) {
    if (liteMode) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val scale by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size * 2f)) {
        Box(
            modifier = Modifier
                .size(size * scale)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun AnimatedBalanceText(
    amount: Long,
    prefix: String = "৳",
    fontSize: Float = 30f,
    color: Color = CreamWhite,
    modifier: Modifier = Modifier
) {
    val animated by animateIntAsState(
        targetValue = amount.toInt().coerceAtLeast(0),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "balance_countup"
    )
    Text(
        text = "$prefix${String.format(Locale.US, "%,d", animated)}",
        style = FZTabularStyle.copy(fontSize = fontSize.sp, color = color),
        modifier = modifier
    )
}

@Composable
fun TabularCountdown(
    targetTimeMillis: Long,
    color: Color = MoltenGold,
    fontSize: Float = 13f,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(targetTimeMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val diff = (targetTimeMillis - now).coerceAtLeast(0L)
    val totalSec = diff / 1000L
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    val text = if (diff == 0L) s.starting else if (hrs > 0) String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs) else String.format(Locale.US, "%02d:%02d", mins, secs)
    Text(
        text = text,
        style = FZTabularStyle.copy(fontSize = fontSize.sp, color = color),
        modifier = modifier
    )
}

private data class EmberSeed(val x: Float, val speed: Float, val radius: Float, val phase: Float)

@Composable
fun FZEmberParticles(
    modifier: Modifier = Modifier,
    count: Int = 22,
    liteMode: Boolean = false
) {
    if (liteMode) return
    val palette = FZTheme.palette
    val emberColors = palette.emberColors
    val seeds = remember(count) {
        val rng = Random(42)
        List(count) {
            EmberSeed(
                x = rng.nextFloat(),
                speed = 0.25f + rng.nextFloat() * 0.55f,
                radius = 1.6f + rng.nextFloat() * 3.0f,
                phase = rng.nextFloat()
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "embers")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "ember_t"
    )
    Canvas(modifier = modifier) {
        seeds.forEachIndexed { idx, s ->
            val p = (t * s.speed + s.phase) % 1f
            val y = size.height * (1f - p)
            val drift = sin((p * 6.28f + s.phase * 10f)) * 18f
            val x = s.x * size.width + drift
            val alpha = (1f - p).coerceIn(0f, 1f) * 0.72f
            val baseColor = if (s.radius > 3.2f) emberColors.getOrElse(1) { palette.secondary }
            else emberColors.getOrElse(idx % emberColors.size) { palette.primary }
            drawCircle(
                color = baseColor.copy(alpha = alpha),
                radius = s.radius * density * 0.75f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun CelebrationBurst(
    nonce: Long,
    liteMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (liteMode || nonce == 0L) return
    var progress by remember(nonce) { mutableFloatStateOf(0f) }
    var visible by remember(nonce) { mutableStateOf(true) }
    LaunchedEffect(nonce) {
        val steps = 32
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(18L)
        }
        visible = false
    }
    if (!visible) return
    val particles = remember(nonce) {
        val rng = Random(nonce)
        List(28) { idx ->
            val angle = (idx / 28f) * 6.28318f + rng.nextFloat() * 0.2f
            val dist = 0.22f + rng.nextFloat() * 0.35f
            val color = listOf(FlameOrange, MoltenGold, EmberRed, LiveCyan, EmeraldGreen)[idx % 5]
            Triple(angle, dist, color)
        }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.35f
        val maxR = size.minDimension * 0.9f
        val alpha = (1f - progress).coerceIn(0f, 1f)
        particles.forEach { (angle, dist, color) ->
            val r = progress * dist * maxR
            val x = cx + cos(angle) * r
            val y = cy + sin(angle) * r + progress * progress * 120f
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = (1f - progress * 0.5f) * 7f * density * 0.6f,
                center = Offset(x, y)
            )
        }
    }
}

fun categoryAccentColor(category: MatchCategory): Color = when (category) {
    MatchCategory.BR_SOLO, MatchCategory.BR_DUO, MatchCategory.BR_SQUAD -> FlameOrange
    MatchCategory.CLASH_SQUAD -> LiveCyan
    MatchCategory.LONE_WOLF -> VioletAccent
    MatchCategory.CUSTOM -> EmberRed
    MatchCategory.FREE_GIVEAWAY -> EmeraldGreen
    MatchCategory.MEGA_CUP -> MoltenGold
}

@Composable
fun MapBannerArt(
    mapName: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val (drawableRes, bgFallback) = remember(mapName) {
        when (mapName) {
            "Bermuda" -> R.drawable.img_map_bermuda to Color(0xFF0A1418)
            "Bermuda Remastered" -> R.drawable.img_map_bermuda_remastered to Color(0xFF1B120C)
            "Purgatory" -> R.drawable.img_map_purgatory to Color(0xFF0F111A)
            "Kalahari" -> R.drawable.img_map_kalahari to Color(0xFF131116)
            "Alpine" -> R.drawable.img_map_alpine to Color(0xFF0A1624)
            "NeXTerra" -> R.drawable.img_map_nexterra to Color(0xFF0E1420)
            else -> R.drawable.img_map_bermuda to Color(0xFF0F1118)
        }
    }
    Box(modifier = modifier.background(bgFallback)) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = "$mapName arena banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle tactical accent glow + dark bottom scrim for crisp typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.25f),
                        0.55f to accent.copy(alpha = 0.10f),
                        1f to Color.Black.copy(alpha = 0.86f)
                    )
                )
        )
    }
}

@Composable
fun TournamentCrestLogo(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.img_mode_tournament),
        contentDescription = "Tournament crest emblem",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .border(1.dp, MoltenGold.copy(alpha = 0.45f), RoundedCornerShape(size * 0.26f))
    )
}

@Composable
fun ChallengeCrestLogo(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.img_mode_challenge),
        contentDescription = "Challenge vs crest emblem",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .border(1.dp, LiveCyan.copy(alpha = 0.55f), RoundedCornerShape(size * 0.26f))
    )
}

@Composable
fun ModeEmblemBadge(category: MatchCategory, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val accent = categoryAccentColor(category)
    val useChallenge = category == MatchCategory.LONE_WOLF || category == MatchCategory.CUSTOM
    if (useChallenge || category == MatchCategory.MEGA_CUP) {
        val res = if (useChallenge) R.drawable.img_mode_challenge else R.drawable.img_mode_tournament
        Image(
            painter = painterResource(res),
            contentDescription = category.label,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.28f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(size * 0.28f))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.28f))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.28f), SlateElevated)
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(size * 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = category.shortTag.take(4),
                style = FZTabularStyle.copy(
                    fontSize = (size.value * 0.24f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.SportsEsports,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SlateElevated)
                .border(1.dp, SlateBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = FlameOrange, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedGray)
    }
}

@Composable
fun FZToastBanner(
    toast: ToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(3200L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        toast?.let { t ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (t.isError) Color(0xFF2D1214) else Color(0xFF13261E),
                border = BorderStroke(1.dp, if (t.isError) AlertRed else EmeraldGreen),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onDismiss() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (t.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (t.isError) AlertRed else EmeraldGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = t.text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = CreamWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ZoomableImageDialog(
    dataUri: String,
    title: String = "",
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val resolvedTitle = title.ifBlank { s.screenshotProof }
    val bitmap = remember(dataUri) { ImageCompressor.decodeDataUri(dataUri) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Obsidian.copy(alpha = 0.96f))
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = resolvedTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f; offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            } else {
                Text(s.previewUnavailable, color = MutedGray, modifier = Modifier.align(Alignment.Center))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(resolvedTitle, style = MaterialTheme.typography.titleMedium, color = CreamWhite)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = s.close, tint = CreamWhite)
                }
            }
            Text(
                text = "${s.pinchToZoom} • ${String.format(Locale.US, "%.1f", scale)}x",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            )
        }
    }
}
