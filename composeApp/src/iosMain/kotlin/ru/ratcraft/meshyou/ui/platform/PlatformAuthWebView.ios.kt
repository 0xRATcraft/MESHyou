package ru.ratcraft.meshyou.ui.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.ratcraft.meshyou.data.remote.openOAuthSession

@Composable
actual fun PlatformAuthWebView(
    url: String,
    onDeepLinkCaptured: (String) -> Unit,
    onError: (String) -> Unit,
    onOpenExternalBrowser: () -> Unit
) {
    val captureRedirect = rememberUpdatedState(onDeepLinkCaptured)
    val reportError = rememberUpdatedState(onError)
    LaunchedEffect(url) {
        openOAuthSession(url)
            .onSuccess { captureRedirect.value(it) }
            .onFailure { reportError.value(it.message ?: "Не удалось открыть окно входа") }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
