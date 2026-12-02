package ru.mesh.expressive.ui.components

expect object PlatformFileDownloader {
    fun isDownloaded(fileName: String): Boolean
    fun openDownloadedOrUrl(fileName: String, url: String?)
}
