package ru.ratcraft.meshyou.ui.platform

import ru.ratcraft.meshyou.data.local.SessionManager

sealed interface PlatformDownloadResult {
    data class Success(val fileName: String, val localPath: String) : PlatformDownloadResult
    data class Error(val message: String) : PlatformDownloadResult
}

expect suspend fun platformDownloadFile(
    url: String,
    suggestedFileName: String,
    sessionManager: SessionManager?,
    openAfterDownload: Boolean
): PlatformDownloadResult

expect fun platformOpenAttachment(url: String, fileName: String)

expect fun platformGetDownloadedFileNames(): Set<String>

expect suspend fun platformReadBytesFromUriOrPath(uriOrPath: String): Pair<String, Pair<String, ByteArray>>?

expect fun platformClearWebCookies()
