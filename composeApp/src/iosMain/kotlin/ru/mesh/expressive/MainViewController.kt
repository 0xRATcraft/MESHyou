package ru.mesh.expressive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import ru.mesh.expressive.data.remote.IOSOAuthPresenter
import ru.mesh.expressive.data.remote.OAuthRedirectBus
import ru.mesh.expressive.data.remote.iosOAuthPresenter
import ru.mesh.expressive.ui.platform.iosEdgeSwipeBack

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
