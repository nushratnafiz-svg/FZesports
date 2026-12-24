package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val RajdhaniFontFamily = FontFamily(
    Font(R.font.rajdhani, FontWeight.Normal),
    Font(R.font.rajdhani, FontWeight.Medium),
    Font(R.font.rajdhani, FontWeight.SemiBold),
    Font(R.font.rajdhani, FontWeight.Bold),
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

val HindSiliguriFontFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
    Font(R.font.hind_siliguri, FontWeight.Medium),
    Font(R.font.hind_siliguri, FontWeight.SemiBold),
    Font(R.font.hind_siliguri, FontWeight.Bold),
)

fun bodyFontFor(isBangla: Boolean): FontFamily =
    if (isBangla) HindSiliguriFontFamily else InterFontFamily

val FZTabularStyle = TextStyle(
    fontFamily = RajdhaniFontFamily,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum"
)

fun buildFZTypography(isBangla: Boolean): Typography {
    val bodyFamily = bodyFontFor(isBangla)
    val displayFamily = if (isBangla) HindSiliguriFontFamily else RajdhaniFontFamily
    val lhBoost = if (isBangla) 4 else 0
    val ls = if (isBangla) 0.sp else 0.15.sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = (40 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.5.sp,
            color = CreamWhite
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = (32 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.25.sp,
            color = CreamWhite
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = (28 + lhBoost).sp,
            letterSpacing = ls,
            color = CreamWhite
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = (24 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.1.sp,
            color = CreamWhite
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = (22 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.1.sp,
            color = CreamWhite
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = (18 + lhBoost).sp,
            color = CreamWhite
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = (22 + lhBoost).sp,
            color = CreamWhite
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = (19 + lhBoost).sp,
            color = CreamWhite
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = (17 + lhBoost).sp,
            color = MutedGray
        ),
        labelLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = (19 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.5.sp,
            color = CreamWhite
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = (15 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.4.sp,
            color = CreamWhite
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = (14 + lhBoost).sp,
            letterSpacing = if (isBangla) 0.sp else 0.3.sp,
            color = MutedGray
        ),
    )
}

val Typography = buildFZTypography(isBangla = true)
