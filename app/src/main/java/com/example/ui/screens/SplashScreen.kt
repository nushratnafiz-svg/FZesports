package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FXAudioEngine
import com.example.data.LocalAppStrings
import com.example.data.SfxType
import com.example.data.bi
import com.example.ui.components.FZEmberParticles
import com.example.ui.components.FZLogoBadge
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.RajdhaniFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SplashScreen(
    liteMode: Boolean,
    soundEnabled: Boolean = true,
    onFinished: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val palette = FZTheme.palette
    val context = LocalContext.current

    // Multi-stage tactical lock-on animation state
    val reticleSpread = remember { Animatable(if (liteMode) 0f else 1f) }
    val reticleRotation = remember { Animatable(if (liteMode) 0f else -42f) }
    val reticleAlpha = remember { Animatable(if (liteMode) 0f else 1f) }
    val lockFlash = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(if (liteMode) 1f else 0.55f) }
    val logoAlpha = remember { Animatable(if (liteMode) 1f else 0f) }
    val textOffset = remember { Animatable(if (liteMode) 0f else 26f) }
    val textAlpha = remember { Animatable(if (liteMode) 1f else 0f) }
    val progress = remember { Animatable(0f) }

    val burstSeeds = remember {
        val rng = Random(77)
        List(24) { idx ->
            val angle = (idx / 24f) * 6.28318f + (rng.nextFloat() - 0.5f) * 0.2f
            val dist = 0.26f + rng.nextFloat() * 0.28f
            val radius = 2.5f + rng.nextFloat() * 3.5f
            Triple(angle, dist, radius)
        }
    }

    LaunchedEffect(Unit) {
        if (liteMode) {
            progress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            delay(140L)
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Crosshair & corner brackets sweep inward & align
        launch {
            reticleSpread.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            reticleRotation.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            progress.animateTo(1f, tween(2050, easing = FastOutSlowInEasing))
        }

        delay(490L)

        // Phase 2: TARGET LOCKED -> Shockwave + Ember Burst + Crest Impact Reveal
        if (soundEnabled) {
            FXAudioEngine.play(context, SfxType.RELOAD_LOCK)
        }
        launch {
            lockFlash.animateTo(1f, tween(90))
            lockFlash.animateTo(0f, tween(260))
        }
        launch {
            reticleAlpha.animateTo(0f, tween(340))
        }
        launch {
            shockwave.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
        launch {
            burstProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
        launch {
            logoAlpha.animateTo(1f, tween(240))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        // Phase 3: Wordmark & tagline slide up
        delay(240L)
        if (soundEnabled) {
            FXAudioEngine.play(context, SfxType.HITMARKER)
        }
        launch {
            textAlpha.animateTo(1f, tween(420))
        }
        launch {
            textOffset.animateTo(0f, tween(440, easing = FastOutSlowInEasing))
        }

        delay(1320L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidianDeep),
        contentAlignment = Alignment.Center
    ) {
        // Ambient rising embers tuned to active theme
        FZEmberParticles(
            modifier = Modifier.fillMaxSize(),
            count = 26,
            liteMode = liteMode
        )

        // Tactical subtle radar grid + Crosshair Lock-On + Shockwave + Burst Canvas
        if (!liteMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.43f

                // Faint tactical radial rings
                val ringColor = palette.primary.copy(alpha = 0.08f)
                drawCircle(color = ringColor, radius = size.minDimension * 0.28f, center = Offset(cx, cy), style = Stroke(1.2f))
                drawCircle(color = ringColor, radius = size.minDimension * 0.42f, center = Offset(cx, cy), style = Stroke(1f))

                // Shockwave rings expanding on crest lock
                val sw = shockwave.value
                if (sw > 0f && sw < 1f) {
                    val swAlpha = (1f - sw).coerceIn(0f, 1f)
                    drawCircle(
                        color = palette.primary.copy(alpha = swAlpha * 0.72f),
                        radius = 48.dp.toPx() + sw * size.minDimension * 0.52f,
                        center = Offset(cx, cy),
                        style = Stroke(width = (8f * (1f - sw) + 1.5f))
                    )
                    drawCircle(
                        color = palette.secondary.copy(alpha = swAlpha * 0.48f),
                        radius = 36.dp.toPx() + sw * size.minDimension * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f * (1f - sw) + 1f)
                    )
                }

                // Radial spark burst on impact
                val bp = burstProgress.value
                if (bp > 0f && bp < 1f) {
                    val bAlpha = (1f - bp).coerceIn(0f, 1f)
                    val maxR = size.minDimension * 0.72f
                    burstSeeds.forEachIndexed { idx, (angle, dist, r) ->
                        val curR = 24.dp.toPx() + bp * dist * maxR
                        val px = cx + cos(angle) * curR
                        val py = cy + sin(angle) * curR
                        val c = if (idx % 3 == 0) palette.secondary else palette.primary
                        drawCircle(
                            color = c.copy(alpha = bAlpha * 0.85f),
                            radius = (r * (1f - bp * 0.5f)) * density * 0.7f,
                            center = Offset(px, py)
                        )
                    }
                }

                // Crosshair & corner lock-on brackets converging onto center
                val rAlpha = reticleAlpha.value
                if (rAlpha > 0.01f) {
                    val baseHalf = 74.dp.toPx()
                    val spreadOffset = reticleSpread.value * 88.dp.toPx()
                    val half = baseHalf + spreadOffset
                    val bracketLen = 20.dp.toPx()
                    val strokeW = 3.2.dp.toPx()
                    val col = palette.primary.copy(alpha = rAlpha * 0.92f)

                    // Four corner brackets
                    listOf(
                        Offset(-1f, -1f),
                        Offset(1f, -1f),
                        Offset(-1f, 1f),
                        Offset(1f, 1f)
                    ).forEach { dir ->
                        val corner = Offset(cx + dir.x * half, cy + dir.y * half)
                        drawLine(
                            color = col,
                            start = corner,
                            end = Offset(corner.x - dir.x * bracketLen, corner.y),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = col,
                            start = corner,
                            end = Offset(corner.x, corner.y - dir.y * bracketLen),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }

                    // Rotating inner reticle ticks
                    val rotRad = Math.toRadians(reticleRotation.value.toDouble())
                    val innerR = 46.dp.toPx() + spreadOffset * 0.45f
                    val outerR = innerR + 18.dp.toPx()
                    for (k in 0 until 4) {
                        val a = rotRad + k * (Math.PI / 2.0)
                        drawLine(
                            color = palette.secondary.copy(alpha = rAlpha * 0.8f),
                            start = Offset(cx + (cos(a) * innerR).toFloat(), cy + (sin(a) * innerR).toFloat()),
                            end = Offset(cx + (cos(a) * outerR).toFloat(), cy + (sin(a) * outerR).toFloat()),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // Center lock dot
                    drawCircle(
                        color = palette.secondary.copy(alpha = rAlpha),
                        radius = 4.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                // Impact lock flash ring
                if (lockFlash.value > 0.01f) {
                    drawCircle(
                        color = palette.secondary.copy(alpha = lockFlash.value * 0.35f),
                        radius = 120.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        // Radial glow behind new fiery shield crest
        Box(
            modifier = Modifier
                .size(290.dp)
                .offset(y = (-42).dp)
                .alpha(logoAlpha.value * 0.72f)
                .background(
                    Brush.radialGradient(
                        listOf(palette.heroGlowColor.copy(alpha = 0.48f), Color.Transparent)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            FZLogoBadge(
                size = 138.dp,
                useFull = false,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            )

            Spacer(Modifier.height(18.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = textOffset.value.dp)
                    .alpha(textAlpha.value)
            ) {
                Text(
                    text = "FZ ESPORTS",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        letterSpacing = 4.sp,
                        color = palette.textPrimary
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.brandSubtitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = if (bn) 0.sp else 3.2.sp,
                        color = palette.primary
                    )
                )
            }

            Spacer(Modifier.height(46.dp))

            // Thin tactical loading sweep
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.primaryHorizontalGradient)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (reticleSpread.value > 0.08f && !liteMode) {
                    bi(bn, "টার্গেট লক হচ্ছে…", "ACQUIRING ARENA LOCK…")
                } else {
                    s.loadingArena
                },
                style = FZTabularStyle.copy(
                    fontSize = 11.sp,
                    letterSpacing = if (bn) 0.sp else 1.8.sp,
                    color = palette.textMuted
                )
            )
        }
    }
}
