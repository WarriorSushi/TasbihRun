package com.tasbihrun.dhikr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.tasbihrun.dhikr.domain.AppThemeMode

private val LightM3Scheme = lightColorScheme(
    primary = LightTasbihPalette.emeraldBrand,
    onPrimary = LightTasbihPalette.onEmerald,
    primaryContainer = LightTasbihPalette.emeraldSoft,
    onPrimaryContainer = LightTasbihPalette.inkPrimary,
    secondary = LightTasbihPalette.amberGold,
    onSecondary = LightTasbihPalette.onAmber,
    secondaryContainer = LightTasbihPalette.amberSoft,
    onSecondaryContainer = LightTasbihPalette.inkPrimary,
    tertiary = DawnApricot,
    background = LightTasbihPalette.bg,
    onBackground = LightTasbihPalette.inkPrimary,
    surface = LightTasbihPalette.card,
    onSurface = LightTasbihPalette.inkPrimary,
    surfaceVariant = LightTasbihPalette.surfaceSubtle,
    onSurfaceVariant = LightTasbihPalette.inkSecondary,
    outline = LightTasbihPalette.border
)

private val DarkM3Scheme = darkColorScheme(
    primary = DarkTasbihPalette.emeraldBrand,
    onPrimary = DarkTasbihPalette.onEmerald,
    primaryContainer = DarkTasbihPalette.emeraldSoft,
    onPrimaryContainer = DarkTasbihPalette.inkPrimary,
    secondary = DarkTasbihPalette.amberGold,
    onSecondary = DarkTasbihPalette.onAmber,
    secondaryContainer = DarkTasbihPalette.amberSoft,
    onSecondaryContainer = DarkTasbihPalette.inkPrimary,
    tertiary = DawnApricot,
    background = DarkTasbihPalette.bg,
    onBackground = DarkTasbihPalette.inkPrimary,
    surface = DarkTasbihPalette.card,
    onSurface = DarkTasbihPalette.inkPrimary,
    surfaceVariant = DarkTasbihPalette.surfaceSubtle,
    onSurfaceVariant = DarkTasbihPalette.inkSecondary,
    outline = DarkTasbihPalette.border
)

object TasbihTheme {
    val colors: TasbihColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTasbihColors.current
}

@Composable
fun TasbihRunTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkTasbihPalette else LightTasbihPalette
    val m3Scheme = if (useDark) DarkM3Scheme else LightM3Scheme

    CompositionLocalProvider(LocalTasbihColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = TasbihTypography,
            content = content
        )
    }
}
