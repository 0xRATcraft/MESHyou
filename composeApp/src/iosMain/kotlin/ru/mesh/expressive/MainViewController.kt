package ru.mesh.expressive

import androidx.compose.ui.window.ComposeUIViewController
import ru.mesh.expressive.data.remote.OAuthRedirectBus

fun MainViewController() = ComposeUIViewController { App() }

fun onIncomingUrl(url: String) {
    OAuthRedirectBus.emit(url)
}
