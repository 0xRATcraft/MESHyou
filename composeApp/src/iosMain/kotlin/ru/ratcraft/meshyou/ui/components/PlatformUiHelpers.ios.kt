package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Handled by iOS navigation
}

@Composable
actual fun isPlatformImeVisible(): Boolean = false

@Composable
actual fun rememberPlatformToast(): (String) -> Unit {
    return remember { { _: String -> } }
}

@Composable
actual fun rememberPlatformImagePicker(onPicked: (String?) -> Unit): () -> Unit {
    return remember(onPicked) { { onPicked(null) } }
}

@Composable
actual fun rememberPlatformCameraLauncher(onCaptured: (String?) -> Unit): () -> Unit {
    return remember(onCaptured) { { onCaptured(null) } }
}

@Composable
actual fun rememberBrokenCameraJpegProvider(): () -> String? {
    return remember { { null } }
}
