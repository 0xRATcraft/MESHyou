package ru.ratcraft.meshyou.ui.components

import java.awt.Desktop
import java.io.File
import java.net.URI

actual object PlatformFileDownloader {
    private fun sanitize(name: String): String =
        name.replace(Regex("[^a-zA-Zа-яА-Я0-9._\\- ]"), "_").trim().ifBlank { "file" }

    private fun targetDir(): File =
        File(System.getProperty("user.home"), "Downloads/MeshExpressive")

    actual fun isDownloaded(fileName: String): Boolean {
        return File(targetDir(), sanitize(fileName)).exists()
    }

    actual fun openDownloadedOrUrl(fileName: String, url: String?) {
        val localFile = File(targetDir(), sanitize(fileName))
        runCatching {
            if (Desktop.isDesktopSupported()) {
                val desktop = Desktop.getDesktop()
                if (localFile.exists()) {
                    desktop.open(localFile)
                } else if (!url.isNullOrBlank()) {
                    desktop.browse(URI(url))
                }
            }
        }
    }
}
