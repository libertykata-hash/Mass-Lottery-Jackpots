package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BillboardDarkColorScheme = darkColorScheme(
    primary = AcrylicBlueTop,
    onPrimary = BannerTextLight,
    secondary = LedRedBright,
    onSecondary = BannerTextLight,
    tertiary = MegaGoldMid,
    background = ObsidianBottom,
    onBackground = BannerTextLight,
    surface = BannerMid,
    onSurface = BannerTextLight,
    surfaceVariant = LedWellMid,
    onSurfaceVariant = BannerTextDim,
)

@Composable
fun MassLotteryJackpotsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BillboardDarkColorScheme,
        typography = AppTypography,
        content = content,
    )
}
