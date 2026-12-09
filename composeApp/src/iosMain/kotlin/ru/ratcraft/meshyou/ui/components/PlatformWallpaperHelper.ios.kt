package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap

private class IosPlatformWallpaperHelper : PlatformWallpaperHelper {
    override fun fileExists(path: String): Boolean = false
    override fun getScreenAspectRatio(): Float = 9f / 19.5f
    override fun getScreenSizePx(): Pair<Int, Int> = 1179 to 2556
    override suspend fun decodePreview(uriOrPath: String, maxDim: Int): ImageBitmap? = null
    override suspend fun createBlurredWallpaper(
        wallpaperPath: String,
        blurRadius: Float,
        screenW: Int,
        screenH: Int
    ): ImageBitmap? = null
    override suspend fun cropAndSave(
        uriOrPath: String,
        frameW: Float,
        frameH: Float,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        stretchToScreen: Boolean
    ): String? = null
}

@Composable
actual fun rememberPlatformWallpaperHelper(): PlatformWallpaperHelper {
    return remember { IosPlatformWallpaperHelper() }
}
