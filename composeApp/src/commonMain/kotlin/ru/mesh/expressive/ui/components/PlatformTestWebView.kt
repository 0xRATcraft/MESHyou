package ru.mesh.expressive.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier

@Stable
class PlatformTestWebViewController(
    val supportsAiExtraction: Boolean = false
) {
    internal var onReload: (() -> Unit)? = null
    internal var onExtractAiTasks: (() -> Unit)? = null

    fun reload() {
        onReload?.invoke()
    }

    fun extractAiTasks() {
        onExtractAiTasks?.invoke()
    }
}

@Composable
expect fun rememberPlatformTestWebViewController(): PlatformTestWebViewController

@Composable
expect fun PlatformTestWebView(
    url: String,
    title: String,
    authToken: String,
    contingentGuid: String,
    isCollege: Boolean,
    apiSchoolUrl: String,
    apiBaseUrl: String,
    controller: PlatformTestWebViewController,
    onProgressChanged: (Int) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onErrorChanged: (String?) -> Unit,
    modifier: Modifier = Modifier
)
