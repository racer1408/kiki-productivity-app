package com.kiki.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Blush, Lavender, Baby Blue, Sage, Cream
val CreamBackground = Color(0xFFFFFDF9)
val CreamSurface = Color(0xFFFAF5F0)
val CreamSurfaceVariant = Color(0xFFF4ECF2)

val BlushPink = Color(0xFFF8C8DC)
val BlushPinkDeep = Color(0xFFD86C96)
val BlushPinkSoft = Color(0xFFFCE8F0)

val Lavender = Color(0xFFE6E6FA)
val LavenderDeep = Color(0xFF8C7AE6)
val LavenderSoft = Color(0xFFF1EFFF)

val BabyBlue = Color(0xFFBDE0FE)
val BabyBlueDeep = Color(0xFF5A9BD5)
val BabyBlueSoft = Color(0xFFEBF5FF)

val SageGreen = Color(0xFFCBE4D3)
val SageGreenDeep = Color(0xFF5E9C76)
val SageGreenSoft = Color(0xFFEDF7F0)

val CharcoalInk = Color(0xFF2D2638)
val MutedPlumInk = Color(0xFF6B5E7A)
val SoftOutlineLight = Color(0xFFE8DCE6)

// Dark Palette — Deep Plum / Midnight Velvet with muted pastel accents
val DarkPlumBackground = Color(0xFF17131E)
val DarkPlumSurface = Color(0xFF211B2B)
val DarkPlumSurfaceVariant = Color(0xFF2C2438)

val DarkBlush = Color(0xFFF2A6C4)
val DarkLavender = Color(0xFFC7B8F5)
val DarkBabyBlue = Color(0xFF9ACCF8)
val DarkSage = Color(0xFF9FD4B4)

val CreamInkDark = Color(0xFFF7F1F6)
val MutedLavenderInkDark = Color(0xFFB9AEC9)
val SoftOutlineDark = Color(0xFF3A314A)

@Immutable
data class KikiExtendedColors(
    val blush: Color,
    val blushSoft: Color,
    val blushOn: Color,
    val lavender: Color,
    val lavenderSoft: Color,
    val lavenderOn: Color,
    val babyBlue: Color,
    val babyBlueSoft: Color,
    val babyBlueOn: Color,
    val sage: Color,
    val sageSoft: Color,
    val sageOn: Color,
    val creamCard: Color,
    val subtleBorder: Color,
    val isDark: Boolean
)

val LightKikiColors = KikiExtendedColors(
    blush = BlushPinkDeep,
    blushSoft = BlushPinkSoft,
    blushOn = Color(0xFF4A192C),
    lavender = LavenderDeep,
    lavenderSoft = LavenderSoft,
    lavenderOn = Color(0xFF2B1E5C),
    babyBlue = BabyBlueDeep,
    babyBlueSoft = BabyBlueSoft,
    babyBlueOn = Color(0xFF163654),
    sage = SageGreenDeep,
    sageSoft = SageGreenSoft,
    sageOn = Color(0xFF1B432C),
    creamCard = Color(0xFFFFFEFC),
    subtleBorder = SoftOutlineLight,
    isDark = false
)

val DarkKikiColors = KikiExtendedColors(
    blush = DarkBlush,
    blushSoft = Color(0xFF3A2230),
    blushOn = Color(0xFFFFDCE9),
    lavender = DarkLavender,
    lavenderSoft = Color(0xFF2B2442),
    lavenderOn = Color(0xFFECE6FF),
    babyBlue = DarkBabyBlue,
    babyBlueSoft = Color(0xFF1F2F42),
    babyBlueOn = Color(0xFFE0F0FF),
    sage = DarkSage,
    sageSoft = Color(0xFF1E3328),
    sageOn = Color(0xFFDCF5E5),
    creamCard = DarkPlumSurface,
    subtleBorder = SoftOutlineDark,
    isDark = true
)

val LocalKikiColors = staticCompositionLocalOf { LightKikiColors }
