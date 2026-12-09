package ru.ratcraft.meshyou.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication

actual fun platformOpenUrl(url: String): Boolean {
    val nsUrl = NSURL.URLWithString(url) ?: return false
    return UIApplication.sharedApplication.openURL(nsUrl)
}

@OptIn(ExperimentalForeignApi::class)
actual fun platformCreateBrokenCameraJpegUri(bytes: ByteArray): String? {
    return try {
        val path = "${NSTemporaryDirectory()}IMG_broken.jpg"
        val nsData = bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        if (nsData.writeToFile(path, atomically = true)) {
            NSURL.fileURLWithPath(path).absoluteString
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}
