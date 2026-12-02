package ru.mesh.expressive.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private class AndroidPlatformWallpaperHelper(
    private val context: Context,
    private val screenAspect: Float
) : PlatformWallpaperHelper {

    private var cachedBitmap: Bitmap? = null
    private var cachedUri: String? = null

    override fun fileExists(path: String): Boolean = File(path).exists()

    override fun getScreenAspectRatio(): Float = screenAspect

    override suspend fun decodePreview(uriOrPath: String, maxDim: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val bmp = decodeSampledBitmap(Uri.parse(uriOrPath), maxDim) ?: return@withContext null
        cachedUri = uriOrPath
        cachedBitmap = bmp
        bmp.asImageBitmap()
    }

    override suspend fun cropAndSave(
        uriOrPath: String,
        frameW: Float,
        frameH: Float,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        stretchToScreen: Boolean
    ): String? = withContext(Dispatchers.IO) {
        val bitmap = if (cachedUri == uriOrPath && cachedBitmap != null) {
            cachedBitmap!!
        } else {
            decodeSampledBitmap(Uri.parse(uriOrPath), 3840) ?: return@withContext null
        }
        try {
            val safeFrameW = frameW.coerceAtLeast(1f)
            val safeFrameH = frameH.coerceAtLeast(1f)
            val finalBitmap = if (stretchToScreen) {
                val aspect = safeFrameW / safeFrameH
                val targetH = max(bitmap.height, 2160).coerceAtMost(3200)
                val targetW = (targetH * aspect).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                val bmpW = bitmap.width.toFloat()
                val bmpH = bitmap.height.toFloat()
                val baseScale = max(safeFrameW / bmpW, safeFrameH / bmpH)
                val totalScale = (baseScale * scale).coerceAtLeast(0.001f)

                val visBmpW = (safeFrameW / totalScale).coerceIn(1f, bmpW)
                val visBmpH = (safeFrameH / totalScale).coerceIn(1f, bmpH)
                val visLeft = (bmpW / 2f - (safeFrameW / 2f + offsetX) / totalScale)
                    .coerceIn(0f, (bmpW - visBmpW).coerceAtLeast(0f))
                val visTop = (bmpH / 2f - (safeFrameH / 2f + offsetY) / totalScale)
                    .coerceIn(0f, (bmpH - visBmpH).coerceAtLeast(0f))

                val cropLeft = visLeft.roundToInt().coerceIn(0, bitmap.width - 1)
                val cropTop = visTop.roundToInt().coerceIn(0, bitmap.height - 1)
                val cropW = visBmpW.roundToInt().coerceIn(1, bitmap.width - cropLeft)
                val cropH = visBmpH.roundToInt().coerceIn(1, bitmap.height - cropTop)

                Bitmap.createBitmap(bitmap, cropLeft, cropTop, cropW, cropH)
            }

            context.filesDir.listFiles { _, name ->
                name.startsWith("custom_wallpaper_") && (name.endsWith(".jpg") || name.endsWith(".png"))
            }?.forEach { it.delete() }

            val outFile = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (finalBitmap != bitmap) {
                finalBitmap.recycle()
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var sampleSize = 1
            while (max(rawW / sampleSize, rawH / sampleSize) > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val rotationDegrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
actual fun rememberPlatformWallpaperHelper(): PlatformWallpaperHelper {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val aspect = (config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1).toFloat())
        .coerceIn(0.4f, 1.5f)
    return remember(context, aspect) {
        AndroidPlatformWallpaperHelper(context, aspect)
    }
}
