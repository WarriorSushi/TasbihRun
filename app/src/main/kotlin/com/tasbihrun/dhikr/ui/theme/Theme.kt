package com.tasbihrun.dhikr.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AndalusianTwilightScheme = darkColorScheme(
    primary = FajrGold,
    onPrimary = TwilightIndigoDeep,
    primaryContainer = TwilightIndigoElevated,
    onPrimaryContainer = FajrGoldBright,
    secondary = OasisEmeraldLight,
    onSecondary = TwilightIndigoDeep,
    secondaryContainer = OasisEmerald,
    onSecondaryContainer = TravertineIvory,
    tertiary = DawnApricot,
    onTertiary = TwilightIndigoDeep,
    background = TwilightIndigoDeep,
    onBackground = TravertineIvory,
    surface = TwilightIndigoSurface,
    onSurface = TravertineIvory,
    surfaceVariant = TwilightIndigoElevated,
    onSurfaceVariant = TravertineSubtle,
    outline = FajrGoldBorder
)

@Composable
fun TasbihRunTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AndalusianTwilightScheme,
        typography = TasbihTypography,
        content = content
    )
}
