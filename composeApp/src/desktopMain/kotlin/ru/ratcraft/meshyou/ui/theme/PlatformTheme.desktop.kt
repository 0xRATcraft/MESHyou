package ru.ratcraft.meshyou.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

actual fun extractWallpaperSeedColor(path: String?): Color? = null

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null

@Composable
actual fun ApplyPlatformSystemBars(darkTheme: Boolean) = Unit

@Composable
actual fun rememberScreenHeightPx(): Float = 2400f
