package ru.mesh.expressive

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import ru.mesh.expressive.data.remote.IOSOAuthPresenter
import ru.mesh.expressive.data.remote.OAuthRedirectBus
import ru.mesh.expressive.data.remote.iosOAuthPresenter
import ru.mesh.expressive.ui.components.IOSDockFactory
import ru.mesh.expressive.ui.components.IOSNativeDock
import ru.mesh.expressive.ui.components.LocalNativeDock

fun MainViewController(dockFactory: IOSDockFactory) = ComposeUIViewController {
    val dock = remember(dockFactory) { IOSNativeDock(dockFactory) }
    CompositionLocalProvider(LocalNativeDock provides dock) {
        App()
    }
}

fun setOAuthPresenter(presenter: IOSOAuthPresenter) {
    iosOAuthPresenter = presenter
}

fun onIncomingUrl(url: String) {
    OAuthRedirectBus.emit(url)
}
