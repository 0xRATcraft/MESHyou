package ru.ratcraft.meshyou.ui.platform

import ru.ratcraft.meshyou.data.local.SessionManager

actual suspend fun platformDownloadFile(
    url: String,
    suggestedFileName: String,
    sessionManager: SessionManager?,
    openAfterDownload: Boolean
): PlatformDownloadResult {
    if (openAfterDownload && url.isNotBlank()) {
        openExternalUrl(url)
    }
    return PlatformDownloadResult.Error("Загрузка файлов на iOS пока не поддерживается")
}

actual fun platformOpenAttachment(url: String, fileName: String) {
    if (url.isNotBlank()) {
        openExternalUrl(url)
    }
}

actual fun platformGetDownloadedFileNames(): Set<String> = emptySet()

actual suspend fun platformReadBytesFromUriOrPath(uriOrPath: String): Pair<String, Pair<String, ByteArray>>? = null

actual fun platformClearWebCookies() {
    // No-op on iOS
}
