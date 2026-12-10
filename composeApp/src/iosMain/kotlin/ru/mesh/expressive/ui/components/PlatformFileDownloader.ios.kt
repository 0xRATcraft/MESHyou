package ru.mesh.expressive.ui.components

import ru.mesh.expressive.ui.platform.openExternalUrl

actual object PlatformFileDownloader {
    actual fun isDownloaded(fileName: String): Boolean = false

    // Was an empty body on iOS, so tapping an attachment did nothing at all.
    // Files are not stored locally on iOS yet, so open the link (Safari / Quick Look).
    actual fun openDownloadedOrUrl(fileName: String, url: String?) {
        if (!url.isNullOrBlank()) {
            openExternalUrl(url)
        }
    }
}
