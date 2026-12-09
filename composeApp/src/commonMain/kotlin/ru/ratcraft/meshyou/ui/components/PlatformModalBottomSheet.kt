package ru.ratcraft.meshyou.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.ui.platform.RegisterDesktopBackHandler
import ru.ratcraft.meshyou.ui.platform.isDesktopPlatform

class DesktopSheetEntry(
    onDismissRequest: () -> Unit,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    scrimColor: Color,
    dragHandle: @Composable (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    var onDismissRequest by mutableStateOf(onDismissRequest)
    var shape by mutableStateOf(shape)
    var containerColor by mutableStateOf(containerColor)
    var contentColor by mutableStateOf(contentColor)
    var scrimColor by mutableStateOf(scrimColor)
    var dragHandle by mutableStateOf(dragHandle)
    var content by mutableStateOf(content)
}

class DesktopSheetOverlayState {
    val entries = mutableStateListOf<DesktopSheetEntry>()

    fun add(entry: DesktopSheetEntry) {
        if (entry !in entries) {
            entries.add(entry)
        }
    }

    fun remove(entry: DesktopSheetEntry) {
        entries.remove(entry)
    }
}

val LocalDesktopSheetOverlay = staticCompositionLocalOf<DesktopSheetOverlayState?> { null }

/**
 * Внутриоконный хост для BottomSheet на Desktop: рендерится в том же Skia-окне без
 * создания нативных X11 JDialog/Popup окон, которые вызывают лаги на xwayland-satellite/WM.
 */
@Composable
fun DesktopSheetOverlayHost(
    state: DesktopSheetOverlayState,
    modifier: Modifier = Modifier
) {
    val activeEntry = state.entries.lastOrNull()
    var retainedEntry by remember { mutableStateOf<DesktopSheetEntry?>(null) }
    val visibleState = remember { MutableTransitionState(false) }

    if (activeEntry != null) {
        retainedEntry = activeEntry
    }

    LaunchedEffect(activeEntry) {
        visibleState.targetState = activeEntry != null
        if (activeEntry == null && visibleState.isIdle && !visibleState.currentState) {
            retainedEntry = null
        }
    }

    LaunchedEffect(visibleState.isIdle, visibleState.currentState, activeEntry) {
        if (activeEntry == null && visibleState.isIdle && !visibleState.currentState) {
            retainedEntry = null
        }
    }

    val entryToRender = activeEntry ?: retainedEntry ?: return

    RegisterDesktopBackHandler(enabled = activeEntry != null) {
        activeEntry?.onDismissRequest?.invoke()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxSheetHeight = (maxHeight * 0.88f).coerceAtLeast(240.dp)
        val horizontalPadding = if (maxWidth > 720.dp) 24.dp else 0.dp

        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f)),
            exit = fadeOut(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(entryToRender.scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { activeEntry?.onDismissRequest?.invoke() }
                    )
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f)),
                exit = slideOutVertically(
                    animationSpec = spring(dampingRatio = 0.95f, stiffness = 900f),
                    targetOffsetY = { it / 2 }
                ) + fadeOut(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f))
            ) {
                Surface(
                    shape = entryToRender.shape,
                    color = entryToRender.containerColor,
                    contentColor = entryToRender.contentColor,
                    tonalElevation = 2.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(horizontal = horizontalPadding)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        entryToRender.dragHandle?.invoke()
                        entryToRender.content(this)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    content: @Composable ColumnScope.() -> Unit
) {
    val desktopOverlay = if (isDesktopPlatform()) LocalDesktopSheetOverlay.current else null
    if (desktopOverlay != null) {
        val resolvedScrim = if (scrimColor == Color.Unspecified) {
            Color.Black.copy(alpha = 0.42f)
        } else {
            scrimColor
        }
        val entry = remember {
            DesktopSheetEntry(
                onDismissRequest = onDismissRequest,
                shape = shape,
                containerColor = containerColor,
                contentColor = contentColor,
                scrimColor = resolvedScrim,
                dragHandle = dragHandle,
                content = content
            )
        }
        SideEffect {
            entry.onDismissRequest = onDismissRequest
            entry.shape = shape
            entry.containerColor = containerColor
            entry.contentColor = contentColor
            entry.scrimColor = resolvedScrim
            entry.dragHandle = dragHandle
            entry.content = content
        }
        DisposableEffect(desktopOverlay, entry) {
            desktopOverlay.add(entry)
            onDispose { desktopOverlay.remove(entry) }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            scrimColor = scrimColor,
            dragHandle = dragHandle,
            contentWindowInsets = contentWindowInsets,
            content = content
        )
    }
}
