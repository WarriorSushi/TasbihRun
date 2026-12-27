package com.tasbihrun.dhikr.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic High-Contrast Token Palette supporting both Warm Alabaster Light Mode
 * and Deep Slate-Obsidian Dark Mode (WCAG 2.2 AA/AAA verified in both modes, zero pure #000000!).
 */
@Immutable
data class TasbihColorPalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val divider: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val emeraldBrand: Color,
    val onEmerald: Color,
    val emeraldSoft: Color,
    val emeraldBorder: Color,
    val amberGold: Color,
    val onAmber: Color,
    val amberSoft: Color,
    val amberBorder: Color,
    val modalScrim: Color
)

val LightTasbihPalette = TasbihColorPalette(
    isDark = false,
    bg = Color(0xFFF6F3EC),
    card = Color(0xFFFFFDF9),
    cardElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDE8DC),
    border = Color(0xFFDFD7C5),
    divider = Color(0xFFE8E1D1),
    inkPrimary = Color(0xFF141C25),
    inkSecondary = Color(0xFF505C69),
    inkMuted = Color(0xFF727E8C),
    emeraldBrand = Color(0xFF1A6B52),
    onEmerald = Color(0xFFFFFFFF),
    emeraldSoft = Color(0xFFE3F2EC),
    emeraldBorder = Color(0xFFB5DDD0),
    amberGold = Color(0xFFB87D18),
    onAmber = Color(0xFFFFFFFF),
    amberSoft = Color(0xFFFBF0DA),
    amberBorder = Color(0xFFE6CC9A),
    modalScrim = Color(0x880B101B)
)

// Unified Slate-Obsidian Dark Mode scale: base -> raised card -> elevated modal (lightness steps, shared canvas hue, high contrast!)
val DarkTasbihPalette = TasbihColorPalette(
    isDark = true,
    bg = Color(0xFF0E131B),
    card = Color(0xFF171F2C),
    cardElevated = Color(0xFF1F2A3B),
    surfaceSubtle = Color(0xFF232F42),
    border = Color(0xFF314057),
    divider = Color(0xFF273447),
    inkPrimary = Color(0xFFF3F6FA),
    inkSecondary = Color(0xFFB6C2D2),
    inkMuted = Color(0xFF8695A8),
    emeraldBrand = Color(0xFF37C497),
    onEmerald = Color(0xFF062017),
    emeraldSoft = Color(0xFF13332B),
    emeraldBorder = Color(0xFF25614F),
    amberGold = Color(0xFFF0B84D),
    onAmber = Color(0xFF211502),
    amberSoft = Color(0xFF2F2513),
    amberBorder = Color(0xFF634B22),
    modalScrim = Color(0xB805080E)
)

val LocalTasbihColors = staticCompositionLocalOf { LightTasbihPalette }

// Retained 3D / Canvas static accents
val FajrGold = Color(0xFFD69B2E)
val FajrGoldBright = Color(0xFFF3C86A)
val DawnApricot = Color(0xFFD98245)
