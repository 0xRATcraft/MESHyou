package ru.mesh.expressive.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

interface PlatformWallpaperHelper {
    fun fileExists(path: String): Boolean
    fun getScreenAspectRatio(): Float
    suspend fun decodePreview(uriOrPath: String, maxDim: Int): ImageBitmap?
    suspend fun cropAndSave(
        uriOrPath: String,
        frameW: Float,
        frameH: Float,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        stretchToScreen: Boolean
    ): String?
}

@Composable
expect fun rememberPlatformWallpaperHelper(): PlatformWallpaperHelper
