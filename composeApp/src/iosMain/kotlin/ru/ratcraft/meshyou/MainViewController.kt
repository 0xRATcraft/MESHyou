package ru.ratcraft.meshyou

import androidx.compose.ui.window.ComposeUIViewController
import ru.ratcraft.meshyou.data.remote.IOSOAuthPresenter
import ru.ratcraft.meshyou.data.remote.OAuthRedirectBus
import ru.ratcraft.meshyou.data.remote.iosOAuthPresenter

fun MainViewController() = ComposeUIViewController { App() }

fun setOAuthPresenter(presenter: IOSOAuthPresenter) {
    iosOAuthPresenter = presenter
}

fun onIncomingUrl(url: String) {
    OAuthRedirectBus.emit(url)
}
