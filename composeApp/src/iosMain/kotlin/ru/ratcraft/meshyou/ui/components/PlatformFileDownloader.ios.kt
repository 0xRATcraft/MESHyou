package ru.ratcraft.meshyou.ui.components

actual object PlatformFileDownloader {
    actual fun isDownloaded(fileName: String): Boolean = false
    actual fun openDownloadedOrUrl(fileName: String, url: String?) {}
}
