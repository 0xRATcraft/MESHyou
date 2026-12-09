package ru.ratcraft.meshyou.feature.cdz

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIPasteboard

@OptIn(ExperimentalForeignApi::class)
internal actual suspend fun platformSaveCdzImagesToGallery(
    images: List<PreparedCdzImage>,
): Int = withContext(Dispatchers.IO) {
    val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
    val docsDir = paths.firstOrNull() as? String ?: return@withContext 0
    val targetDir = "$docsDir/MeshExpressive"
    NSFileManager.defaultManager.createDirectoryAtPath(targetDir, true, null, null)
    var saved = 0
    images.forEachIndexed { idx, img ->
        runCatching {
            val data = img.bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = img.bytes.size.toULong())
            }
            val path = "$targetDir/cdz_${idx + 1}_${img.fileName}"
            if (data.writeToFile(path, true)) {
                saved++
            }
        }
    }
    saved
}

internal actual suspend fun platformCopyCdzImagesAndTextToClipboard(
    formattedText: String,
    images: List<PreparedCdzImage>,
) {
    platformCopyCdzPlainText(formattedText)
}

internal actual fun platformCopyCdzPlainText(text: String) {
    UIPasteboard.generalPasteboard.string = text
}
