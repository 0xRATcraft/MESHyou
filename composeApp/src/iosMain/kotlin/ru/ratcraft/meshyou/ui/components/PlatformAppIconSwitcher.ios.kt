package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

private object NoOpPlatformAppIconSwitcher : PlatformAppIconSwitcher {
    override val isSupported: Boolean = false
    override fun getActiveIcon(): PlatformAppIconOption = PlatformAppIconOption.DEFAULT
    override fun setAppIcon(option: PlatformAppIconOption): Boolean = false

    @Composable
    override fun IconPreview(option: PlatformAppIconOption, modifier: Modifier) = Unit
}

@Composable
actual fun rememberPlatformAppIconSwitcher(): PlatformAppIconSwitcher =
    remember { NoOpPlatformAppIconSwitcher }
