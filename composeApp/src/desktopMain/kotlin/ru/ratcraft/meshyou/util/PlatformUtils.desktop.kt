package ru.ratcraft.meshyou.util

import java.awt.Desktop
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun platformOpenUrl(url: String): Boolean {
    return try {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
            true
        } else {
            openUrlFallback(url)
        }
    } catch (_: Exception) {
        openUrlFallback(url)
    }
}

private fun openUrlFallback(url: String): Boolean {
    return runCatching {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val cmd = when {
            os.contains("win") -> listOf("cmd", "/c", "start", "", url)
            os.contains("mac") -> listOf("open", url)
            else -> listOf("xdg-open", url)
        }
        ProcessBuilder(cmd).start()
        true
    }.getOrDefault(false)
}

actual fun platformCreateBrokenCameraJpegUri(bytes: ByteArray): String? {
    return try {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val tempDir = File(System.getProperty("java.io.tmpdir") ?: "/tmp")
        val file = File(tempDir, "IMG_${timestamp}.jpg")
        file.writeBytes(bytes)
        file.toURI().toString()
    } catch (_: Exception) {
        null
    }
}
