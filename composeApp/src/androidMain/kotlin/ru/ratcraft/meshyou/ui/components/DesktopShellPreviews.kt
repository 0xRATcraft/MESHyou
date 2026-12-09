package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Desktop Expanded Dark", widthDp = 1100, heightDp = 700)
@Composable
fun DesktopShellExpandedDarkPreview() {
    DesktopShellPreviewHost(
        darkTheme = true,
        expandedRail = true,
        canNavigateBack = true,
        isRefreshing = false
    )
}

@Preview(name = "Desktop Expanded Light", widthDp = 1100, heightDp = 700)
@Composable
fun DesktopShellExpandedLightPreview() {
    DesktopShellPreviewHost(
        darkTheme = false,
        expandedRail = true,
        canNavigateBack = true,
        isRefreshing = true
    )
}

@Preview(name = "Desktop Collapsed Dark", widthDp = 820, heightDp = 640)
@Composable
fun DesktopShellCollapsedDarkPreview() {
    DesktopShellPreviewHost(
        darkTheme = true,
        expandedRail = false,
        canNavigateBack = false,
        isRefreshing = false
    )
}

@Preview(name = "Desktop Narrow 460dp Dark", widthDp = 460, heightDp = 640)
@Composable
fun DesktopShellNarrowDarkPreview() {
    DesktopShellPreviewHost(
        darkTheme = true,
        expandedRail = false,
        canNavigateBack = true,
        isRefreshing = false
    )
}
