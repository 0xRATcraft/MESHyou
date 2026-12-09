package ru.ratcraft.meshyou.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MdPrimaryLight,
    onPrimary = MdOnPrimaryLight,
    primaryContainer = MdPrimaryContainerLight,
    onPrimaryContainer = MdOnPrimaryContainerLight,
    secondary = MdSecondaryLight,
    onSecondary = MdOnSecondaryLight,
    secondaryContainer = MdSecondaryContainerLight,
    onSecondaryContainer = MdOnSecondaryContainerLight,
    tertiary = MdTertiaryLight,
    onTertiary = MdOnTertiaryLight,
    tertiaryContainer = MdTertiaryContainerLight,
    onTertiaryContainer = MdOnTertiaryContainerLight,
    surface = MdSurfaceLight,
    onSurface = MdOnSurfaceLight,
    surfaceVariant = MdSurfaceVariantLight,
    onSurfaceVariant = MdOnSurfaceVariantLight,
    surfaceContainer = MdSurfaceContainerLight,
    surfaceContainerHigh = MdSurfaceContainerHighLight,
    surfaceContainerHighest = MdSurfaceContainerHighestLight,
    surfaceContainerLow = MdSurfaceContainerLowLight,
    surfaceContainerLowest = MdSurfaceContainerLowestLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MdPrimaryDark,
    onPrimary = MdOnPrimaryDark,
    primaryContainer = MdPrimaryContainerDark,
    onPrimaryContainer = MdOnPrimaryContainerDark,
    secondary = MdSecondaryDark,
    onSecondary = MdOnSecondaryDark,
    secondaryContainer = MdSecondaryContainerDark,
    onSecondaryContainer = MdOnSecondaryContainerDark,
    tertiary = MdTertiaryDark,
    onTertiary = MdOnTertiaryDark,
    tertiaryContainer = MdTertiaryContainerDark,
    onTertiaryContainer = MdOnTertiaryContainerDark,
    surface = MdSurfaceDark,
    onSurface = MdOnSurfaceDark,
    surfaceVariant = MdSurfaceVariantDark,
    onSurfaceVariant = MdOnSurfaceVariantDark,
    surfaceContainer = MdSurfaceContainerDark,
    surfaceContainerHigh = MdSurfaceContainerHighDark,
    surfaceContainerHighest = MdSurfaceContainerHighestDark,
    surfaceContainerLow = MdSurfaceContainerLowDark,
    surfaceContainerLowest = MdSurfaceContainerLowestDark
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun MeshExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    amoledDark: Boolean = false,
    accentId: String = ACCENT_MONET_ID,
    customAccentArgb: Int = 0xFF6750A4.toInt(),
    wallpaperAccentArgb: Int = 0xFF6750A4.toInt(),
    translucentCards: Boolean = false,
    cardAlpha: Float = 0.75f,
    hasWallpaper: Boolean = false,
    appFontId: String = APP_FONT_SYSTEM,
    appFontScale: Float = 1.0f,
    appFontWeightDelta: Int = 0,
    content: @Composable () -> Unit
) {
    val baseColorScheme = when {
        accentId == ACCENT_MONET_ID -> {
            (if (dynamicColor) platformDynamicColorScheme(darkTheme) else null)
                ?: if (darkTheme) DarkColorScheme else LightColorScheme
        }
        accentId == ACCENT_WALLPAPER_ID -> generateM3ColorScheme(Color(wallpaperAccentArgb), darkTheme)
        accentId == ACCENT_CUSTOM_ID -> generateM3ColorScheme(Color(customAccentArgb), darkTheme)
        else -> {
            val preset = PRESET_ACCENTS.find { it.id == accentId }
            if (preset != null) {
                generateM3ColorScheme(preset.seedColor, darkTheme)
            } else {
                if (darkTheme) DarkColorScheme else LightColorScheme
            }
        }
    }

    val amoledColorScheme = if (darkTheme && amoledDark) {
        baseColorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceContainerHighest = Color(0xFF222222),
            surfaceVariant = Color(0xFF161616)
        )
    } else {
        baseColorScheme
    }

    val translucentColorScheme = if (translucentCards) {
        val clampedAlpha = cardAlpha.coerceIn(0.35f, 1f)
        amoledColorScheme.copy(
            surfaceContainerLowest = amoledColorScheme.surfaceContainerLowest.copy(alpha = clampedAlpha),
            surfaceContainerLow = amoledColorScheme.surfaceContainerLow.copy(alpha = clampedAlpha),
            surfaceContainer = amoledColorScheme.surfaceContainer.copy(alpha = clampedAlpha),
            surfaceContainerHigh = amoledColorScheme.surfaceContainerHigh.copy(alpha = clampedAlpha),
            surfaceContainerHighest = amoledColorScheme.surfaceContainerHighest.copy(alpha = clampedAlpha),
            surfaceVariant = amoledColorScheme.surfaceVariant.copy(alpha = clampedAlpha)
        )
    } else {
        amoledColorScheme
    }

    val colorScheme = if (hasWallpaper) {
        translucentColorScheme.copy(
            background = Color.Transparent,
            surface = Color.Transparent
        )
    } else {
        translucentColorScheme
    }

    ApplyPlatformSystemBars(darkTheme = darkTheme)

    @OptIn(ExperimentalMaterial3Api::class)
    val customRippleConfiguration = remember(colorScheme.primary) {
        RippleConfiguration(
            color = colorScheme.primary,
            rippleAlpha = RippleAlpha(
                draggedAlpha = 0.08f,
                focusedAlpha = 0.08f,
                hoveredAlpha = 0.06f,
                pressedAlpha = 0.10f
            )
        )
    }

    val fontFamily = appFontFamily(appFontId, appFontWeightDelta)
    val typography = remember(fontFamily, appFontScale, appFontWeightDelta) {
        buildAppTypography(fontFamily, appFontScale, appFontWeightDelta)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    CompositionLocalProvider(
        LocalRippleConfiguration provides customRippleConfiguration,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
