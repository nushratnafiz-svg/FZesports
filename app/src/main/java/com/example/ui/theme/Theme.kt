package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeId(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val descEn: String,
    val descBn: String
) {
    INFERNO_FLAME(
        key = "INFERNO_FLAME",
        labelEn = "Inferno Flame",
        labelBn = "ইনফার্নো ফ্লেম",
        descEn = "Obsidian & blazing flame orange",
        descBn = "অবসিডিয়ান ও ফ্লেম অরেঞ্জ"
    ),
    CRIMSON_VENOM(
        key = "CRIMSON_VENOM",
        labelEn = "Crimson Venom",
        labelBn = "ক্রিমসন ভেনম",
        descEn = "Deep void black & razor crimson",
        descBn = "ডিপ ব্ল্যাক ও ক্রিমসন রেড"
    );

    fun label(bn: Boolean): String = if (bn) labelBn else labelEn
    fun desc(bn: Boolean): String = if (bn) descBn else descEn

    companion object {
        fun from(raw: String?): AppThemeId =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: INFERNO_FLAME
    }
}

data class FZPalette(
    val id: AppThemeId,
    val obsidian: Color,
    val obsidianDeep: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderBright: Color,
    val primary: Color,
    val primaryDeep: Color,
    val secondary: Color,
    val tertiary: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val emberColors: List<Color>,
    val primaryGradient: Brush,
    val primaryHorizontalGradient: Brush,
    val heroGlowColor: Color,
    val walletGradient: Brush,
    val colorScheme: ColorScheme
)

val InfernoFlamePalette = FZPalette(
    id = AppThemeId.INFERNO_FLAME,
    obsidian = Obsidian,
    obsidianDeep = ObsidianDeep,
    surface = SlateSurface,
    surfaceElevated = SlateElevated,
    border = SlateBorder,
    borderBright = SlateBorderBright,
    primary = FlameOrange,
    primaryDeep = EmberRed,
    secondary = MoltenGold,
    tertiary = LiveCyan,
    textPrimary = CreamWhite,
    textMuted = MutedGray,
    emberColors = listOf(FlameOrange, MoltenGold, EmberRed),
    primaryGradient = FlameGradient,
    primaryHorizontalGradient = FlameHorizontalGradient,
    heroGlowColor = FlameOrange,
    walletGradient = WalletCardGradient,
    colorScheme = darkColorScheme(
        primary = FlameOrange,
        onPrimary = CreamWhite,
        primaryContainer = EmberRed,
        onPrimaryContainer = CreamWhite,
        secondary = MoltenGold,
        onSecondary = Obsidian,
        secondaryContainer = SlateElevated,
        onSecondaryContainer = MoltenGold,
        tertiary = LiveCyan,
        onTertiary = Obsidian,
        background = Obsidian,
        onBackground = CreamWhite,
        surface = SlateSurface,
        onSurface = CreamWhite,
        surfaceVariant = SlateElevated,
        onSurfaceVariant = MutedGray,
        surfaceContainerLowest = ObsidianDeep,
        surfaceContainerLow = Obsidian,
        surfaceContainer = SlateSurface,
        surfaceContainerHigh = SlateElevated,
        surfaceContainerHighest = SlateBorder,
        outline = SlateBorder,
        outlineVariant = SlateBorderBright,
        error = AlertRed,
        onError = CreamWhite,
    )
)

private val VenomBg = Color(0xFF0E070A)
private val VenomBgDeep = Color(0xFF070406)
private val VenomSurface = Color(0xFF170C11)
private val VenomElevated = Color(0xFF221118)
private val VenomBorder = Color(0xFF3E1C28)
private val VenomBorderBright = Color(0xFF5A283A)
private val VenomCrimson = Color(0xFFFF1E42)
private val VenomCrimsonDeep = Color(0xFFA80024)
private val VenomAmber = Color(0xFFFF9F1C)
private val VenomRoseText = Color(0xFFFFF0F3)
private val VenomMuted = Color(0xFFA88B96)

val CrimsonVenomPalette = FZPalette(
    id = AppThemeId.CRIMSON_VENOM,
    obsidian = VenomBg,
    obsidianDeep = VenomBgDeep,
    surface = VenomSurface,
    surfaceElevated = VenomElevated,
    border = VenomBorder,
    borderBright = VenomBorderBright,
    primary = VenomCrimson,
    primaryDeep = VenomCrimsonDeep,
    secondary = VenomAmber,
    tertiary = LiveCyan,
    textPrimary = VenomRoseText,
    textMuted = VenomMuted,
    emberColors = listOf(VenomCrimson, Color(0xFFFF5C77), VenomAmber),
    primaryGradient = Brush.linearGradient(listOf(VenomCrimson, VenomCrimsonDeep)),
    primaryHorizontalGradient = Brush.horizontalGradient(listOf(VenomCrimson, VenomCrimsonDeep)),
    heroGlowColor = VenomCrimson,
    walletGradient = Brush.linearGradient(
        listOf(Color(0xFF340B16), Color(0xFF1B0B11), Color(0xFF0E070A))
    ),
    colorScheme = darkColorScheme(
        primary = VenomCrimson,
        onPrimary = VenomRoseText,
        primaryContainer = VenomCrimsonDeep,
        onPrimaryContainer = VenomRoseText,
        secondary = VenomAmber,
        onSecondary = VenomBgDeep,
        secondaryContainer = VenomElevated,
        onSecondaryContainer = VenomAmber,
        tertiary = LiveCyan,
        onTertiary = VenomBgDeep,
        background = VenomBg,
        onBackground = VenomRoseText,
        surface = VenomSurface,
        onSurface = VenomRoseText,
        surfaceVariant = VenomElevated,
        onSurfaceVariant = VenomMuted,
        surfaceContainerLowest = VenomBgDeep,
        surfaceContainerLow = VenomBg,
        surfaceContainer = VenomSurface,
        surfaceContainerHigh = VenomElevated,
        surfaceContainerHighest = VenomBorder,
        outline = VenomBorder,
        outlineVariant = VenomBorderBright,
        error = Color(0xFFFF4D6D),
        onError = VenomRoseText,
    )
)

fun paletteFor(themeId: AppThemeId): FZPalette = when (themeId) {
    AppThemeId.INFERNO_FLAME -> InfernoFlamePalette
    AppThemeId.CRIMSON_VENOM -> CrimsonVenomPalette
}

val LocalFZPalette = staticCompositionLocalOf { InfernoFlamePalette }

object FZTheme {
    val palette: FZPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalFZPalette.current
}

val FZShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FZEsportsTheme(
    isBangla: Boolean = false,
    themeId: AppThemeId = AppThemeId.INFERNO_FLAME,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId)
    CompositionLocalProvider(LocalFZPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.colorScheme,
            typography = buildFZTypography(isBangla),
            shapes = FZShapes,
            content = content
        )
    }
}
