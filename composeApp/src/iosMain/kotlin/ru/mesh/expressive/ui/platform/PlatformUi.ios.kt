package ru.mesh.expressive.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun InitPlatformUi() {
    // No-op on iOS
}

actual fun showPlatformToast(message: String) {
    PlatformMessages.emit(message)
}

actual fun openExternalUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(nsUrl)
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    IosBackHandlerEffect(enabled, onBack)
}

@Composable
actual fun rememberImagePickerLauncher(onPicked: (pathOrUri: String?) -> Unit): () -> Unit {
    return {
        showPlatformToast("Выбор изображения пока недоступен на iOS")
        onPicked(null)
    }
}

@Composable
actual fun rememberFilePickerLauncher(onPicked: (PickedFile?) -> Unit): () -> Unit {
    return {
        showPlatformToast("Выбор файла пока недоступен на iOS")
        onPicked(null)
    }
}

actual fun isAndroidPlatform(): Boolean = false

actual fun isDesktopPlatform(): Boolean = false

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? = runCatching {
    Image.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()
