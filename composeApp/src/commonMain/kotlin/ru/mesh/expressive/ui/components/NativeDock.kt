package ru.mesh.expressive.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import ru.mesh.expressive.ui.viewmodel.MainTab

internal val LocalNativeDock = staticCompositionLocalOf<NativeDock?> { null }

internal interface NativeDock {
    val supportsLiquidGlass: Boolean

    @Composable
    fun Content(
        tabs: List<MainTab>,
        currentTab: MainTab,
        liquidGlass: Boolean,
        opacity: Float,
        onTabSelected: (MainTab) -> Unit,
        onSearchClick: (() -> Unit)?,
        modifier: Modifier
    )
}
