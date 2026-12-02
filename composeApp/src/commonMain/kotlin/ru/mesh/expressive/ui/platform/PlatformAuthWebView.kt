package ru.mesh.expressive.ui.platform

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformAuthWebView(
    url: String,
    onDeepLinkCaptured: (String) -> Unit,
    onError: (String) -> Unit,
    onOpenExternalBrowser: () -> Unit
)
