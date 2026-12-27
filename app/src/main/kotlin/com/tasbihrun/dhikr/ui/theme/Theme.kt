package com.tasbihrun.dhikr.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CleanAlabasterMinimalScheme = lightColorScheme(
    primary = EmeraldBrand,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDark,
    secondary = AmberGold,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = DawnApricot,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = PureCardWhite,
    onSurface = InkPrimary,
    surfaceVariant = StoneSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = StoneBorder
)

@Composable
fun TasbihRunTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CleanAlabasterMinimalScheme,
        typography = TasbihTypography,
        content = content
    )
}
