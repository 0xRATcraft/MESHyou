package ru.ratcraft.meshyou.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

expect fun extractWallpaperSeedColor(path: String?): Color?

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun ApplyPlatformSystemBars(darkTheme: Boolean)

@Composable
expect fun rememberScreenHeightPx(): Float
