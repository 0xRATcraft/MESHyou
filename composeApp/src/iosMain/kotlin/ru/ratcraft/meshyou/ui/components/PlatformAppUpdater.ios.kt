package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * На iOS автообновление не поддерживается: приложение обновляется только
 * через App Store / переустановку IPA. Поэтому апдейтер здесь — заглушка,
 * а проверка обновлений в MeshMainViewModel на iOS не запускается.
 */
private class IosPlatformAppUpdater : PlatformAppUpdater {
    override val supportsInAppInstall: Boolean = false
    override fun hasDownloadedUpdate(): Boolean = false
    override fun canRequestInstall(): Boolean = false
    override fun requestInstallPermission() {}

    override suspend fun downloadAndInstall(
        downloadUrl: String?,
        tagName: String,
        onProgress: (Float) -> Unit
    ): UpdateActionResult = UpdateActionResult.FallbackBrowser
}

@Composable
actual fun rememberPlatformAppUpdater(onPermissionResult: (Boolean) -> Unit): PlatformAppUpdater {
    return remember { IosPlatformAppUpdater() }
}
