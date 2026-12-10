package ru.mesh.expressive.ui.platform

import platform.Foundation.NSDate
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieStorage
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import ru.mesh.expressive.data.local.SessionManager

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

// Was a no-op on iOS: after logout the old MESH / Gosuslugi web session stayed in the
// cookie stores and could be picked up by the next login or web view.
actual fun platformClearWebCookies() {
    val storage = NSHTTPCookieStorage.sharedHTTPCookieStorage
    storage.cookies?.forEach { item ->
        (item as? NSHTTPCookie)?.let { storage.deleteCookie(it) }
    }
    dispatch_async(dispatch_get_main_queue()) {
        WKWebsiteDataStore.defaultDataStore().removeDataOfTypes(
            WKWebsiteDataStore.allWebsiteDataTypes(),
            modifiedSince = NSDate.dateWithTimeIntervalSince1970(0.0),
            completionHandler = {}
        )
    }
}
