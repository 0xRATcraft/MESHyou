package ru.ratcraft.meshyou

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import ru.ratcraft.meshyou.data.remote.IOSOAuthPresenter
import ru.ratcraft.meshyou.data.remote.OAuthRedirectBus
import ru.ratcraft.meshyou.data.remote.iosOAuthPresenter
import ru.ratcraft.meshyou.ui.platform.iosEdgeSwipeBack

fun MainViewController() = ComposeUIViewController {
    Box(Modifier.fillMaxSize().iosEdgeSwipeBack()) {
        App()
    }
}

fun setOAuthPresenter(presenter: IOSOAuthPresenter) {
    iosOAuthPresenter = presenter
}

fun onIncomingUrl(url: String) {
    OAuthRedirectBus.emit(url)
}
