package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

@Composable
expect fun isPlatformImeVisible(): Boolean

@Composable
expect fun rememberPlatformToast(): (String) -> Unit

@Composable
expect fun rememberPlatformImagePicker(onPicked: (String?) -> Unit): () -> Unit

@Composable
expect fun rememberPlatformCameraLauncher(onCaptured: (String?) -> Unit): () -> Unit

@Composable
expect fun rememberBrokenCameraJpegProvider(): () -> String?
