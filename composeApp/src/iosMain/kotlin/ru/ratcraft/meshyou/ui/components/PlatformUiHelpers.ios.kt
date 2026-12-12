package ru.ratcraft.meshyou.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import ru.ratcraft.meshyou.ui.platform.IosBackHandlerEffect
import ru.ratcraft.meshyou.ui.platform.PlatformMessages

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    IosBackHandlerEffect(enabled, onBack)
}

// Was always false on iOS, so UI that hides itself under the keyboard never reacted.
@Composable
actual fun isPlatformImeVisible(): Boolean =
    WindowInsets.ime.getBottom(LocalDensity.current) > 0

// Was a no-op on iOS: "Задание скопировано" and similar messages were silently dropped.
// Route them to the same in-app message flow that showPlatformToast uses.
@Composable
actual fun rememberPlatformToast(): (String) -> Unit {
    return remember { { message: String -> PlatformMessages.emit(message) } }
}

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String?) -> Unit): () -> Unit {
    return remember(onPicked) { { ru.ratcraft.meshyou.ui.platform.launchIosPhotoPicker(onPicked) } }
}

@Composable
actual fun rememberPlatformCameraLauncher(onCaptured: (String?) -> Unit): () -> Unit {
    return remember(onCaptured) { { ru.ratcraft.meshyou.ui.platform.launchIosCamera(onCaptured) } }
}

@Composable
actual fun rememberBrokenCameraJpegProvider(): () -> String? {
    return remember { { ru.ratcraft.meshyou.ui.platform.createIosBrokenCameraJpegPath() } }
}
