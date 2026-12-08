package ru.mesh.expressive

import androidx.compose.ui.window.ComposeUIViewController
import ru.mesh.expressive.data.remote.IOSOAuthPresenter
import ru.mesh.expressive.data.remote.OAuthRedirectBus
import ru.mesh.expressive.data.remote.iosOAuthPresenter

fun MainViewController() = ComposeUIViewController { App() }

fun setOAuthPresenter(presenter: IOSOAuthPresenter) {
    iosOAuthPresenter = presenter
}

fun onIncomingUrl(url: String) {
    OAuthRedirectBus.emit(url)
}
