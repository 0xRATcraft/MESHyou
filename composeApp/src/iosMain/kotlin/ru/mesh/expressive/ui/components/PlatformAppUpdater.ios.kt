package ru.mesh.expressive.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private class IosPlatformAppUpdater : PlatformAppUpdater {
    override val supportsInAppInstall: Boolean = false
    override fun hasDownloadedUpdate(): Boolean = false
    override fun canRequestInstall(): Boolean = true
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
