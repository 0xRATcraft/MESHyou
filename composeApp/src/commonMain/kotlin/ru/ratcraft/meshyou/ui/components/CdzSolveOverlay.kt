package ru.ratcraft.meshyou.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.ratcraft.meshyou.feature.cdz.CdzNativeScreen
import ru.ratcraft.meshyou.feature.cdz.CdzSolveViewModel
import ru.ratcraft.meshyou.ui.platform.openExternalUrl
import ru.ratcraft.meshyou.ui.theme.LocalIsDarkTheme
import ru.ratcraft.meshyou.ui.viewmodel.MeshMainViewModel

/**
 * Полноэкранный нативный решатель ЦДЗ в отдельном окне [Dialog].
 */
@Composable
fun CdzSolveOverlay(viewModel: MeshMainViewModel) {
    val launch by viewModel.activeCdzSolve.collectAsState()
    val current = launch ?: return

    val wallpaperPath by viewModel.wallpaperPath.collectAsState()
    val wallpaperDim by viewModel.wallpaperDim.collectAsState()
    val wallpaperBlur by viewModel.wallpaperBlur.collectAsState()
    val isDarkTheme = LocalIsDarkTheme.current
    val hasWallpaper = !wallpaperPath.isNullOrBlank()

    val solveViewModel = remember(current.nonce) {
        CdzSolveViewModel(
            sessionManager = viewModel.sessionManager,
            startUrl = current.url,
        )
    }
    DisposableEffect(solveViewModel) {
        onDispose { solveViewModel.cancelAutoFinish() }
    }

    Dialog(
        onDismissRequest = { viewModel.closeCdzSolve() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (hasWallpaper) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.background.copy(alpha = 1f)
                    }
                ),
        ) {
            if (hasWallpaper) {
                WallpaperBackground(
                    wallpaperPath = wallpaperPath,
                    dimAlpha = wallpaperDim,
                    blurRadius = wallpaperBlur,
                    isDarkTheme = isDarkTheme,
                )
            }
            CdzNativeScreen(
                viewModel = solveViewModel,
                title = current.title,
                pageUrl = current.url,
                hasWallpaper = hasWallpaper,
                onClose = { viewModel.closeCdzSolve() },
                onOpenResult = { url -> viewModel.openCdzResult(url) },
                onOpenInBrowser = {
                    viewModel.closeCdzSolve()
                    viewModel.openTestInAppBrowser(current.url, current.title)
                },
                onOpenExternalBrowser = {
                    runCatching { openExternalUrl(current.url) }
                },
            )
        }
    }
}
