package ru.ratcraft.meshyou.ui.components

import android.os.Environment
import java.io.File

actual object PlatformFileDownloader {
    private fun sanitize(name: String): String =
        name.replace(Regex("[^a-zA-Zа-яА-Я0-9._\\- ]"), "_").trim().ifBlank { "file" }

    actual fun isDownloaded(fileName: String): Boolean {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "MeshExpressive"
        )
        return File(dir, sanitize(fileName)).exists()
    }

    actual fun openDownloadedOrUrl(fileName: String, url: String?) {
        // Handled via ViewModel or LocalUriHandler
    }
}
