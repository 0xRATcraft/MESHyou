@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package ru.ratcraft.meshyou.ui.platform

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGPointMake
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.memcpy

/** Plain path or file:// URL -> filesystem path. */
internal fun iosPathFromUriOrPath(uriOrPath: String): String =
    if (uriOrPath.startsWith("file://")) {
        NSURL.URLWithString(uriOrPath)?.path ?: uriOrPath.removePrefix("file://")
    } else {
        uriOrPath
    }

internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val out = ByteArray(size)
    if (size > 0) {
        out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    }
    return out
}

internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) {
        NSData()
    } else {
        usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
    }

internal fun readIosFileBytes(uriOrPath: String): ByteArray? =
    NSData.dataWithContentsOfFile(iosPathFromUriOrPath(uriOrPath))?.toByteArray()

internal fun writeIosFileBytes(path: String, bytes: ByteArray): Boolean =
    bytes.toNSData().writeToFile(path, atomically = true)

internal fun iosDocumentsDir(): String? =
    NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String

/**
 * Photos from the camera carry an EXIF orientation that Skia ignores. Redraw such an image
 * upright (1:1 scale) so crops and previews are not rotated.
 */
internal fun normalizeImageOrientation(bytes: ByteArray): ByteArray {
    val image = UIImage.imageWithData(bytes.toNSData()) ?: return bytes
    if (image.imageOrientation == UIImageOrientation.UIImageOrientationUp) return bytes
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { scale = 1.0 }
    val renderer = UIGraphicsImageRenderer(size = image.size, format = format)
    val upright = renderer.imageWithActions { _ -> image.drawAtPoint(CGPointMake(0.0, 0.0)) }
    return UIImagePNGRepresentation(upright)?.toByteArray() ?: bytes
}
