package ru.ratcraft.meshyou.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * iOS has no system back button, so every PlatformBackHandler registers here and the
 * edge swipe (left edge -> right, like UINavigationController) calls the top enabled one.
 * Before this, PlatformBackHandler was a no-op on iOS and overlays that closed only via
 * back (edit mode, onboarding, CDZ screens, test dialog) had no way out on iPhone.
 */
internal object IosBackStack {
    class Entry(val isEnabled: () -> Boolean, val onBack: () -> Unit)

    private val entries = mutableListOf<Entry>()

    fun push(entry: Entry) {
        entries.add(entry)
    }

    fun remove(entry: Entry) {
        entries.remove(entry)
    }

    /** Calls the most recently registered enabled handler; false when nobody wants back. */
    fun dispatch(): Boolean {
        val target = entries.lastOrNull { it.isEnabled() } ?: return false
        target.onBack()
        return true
    }
}

@Composable
internal fun IosBackHandlerEffect(enabled: Boolean, onBack: () -> Unit) {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(Unit) {
        val entry = IosBackStack.Entry(
            isEnabled = { currentEnabled },
            onBack = { currentOnBack() }
        )
        IosBackStack.push(entry)
        onDispose { IosBackStack.remove(entry) }
    }
}

/** Left-edge swipe to the right triggers back. Never consumes events, so scrolling is unaffected. */
internal fun Modifier.iosEdgeSwipeBack(): Modifier = pointerInput(Unit) {
    val edgePx = 28.dp.toPx()
    val thresholdPx = 72.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (down.position.x > edgePx) return@awaitEachGesture
        var dx = 0f
        var dy = 0f
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val delta = change.positionChange()
            dx += delta.x
            dy += delta.y
            if (dx > thresholdPx && dx > abs(dy) * 2f) {
                IosBackStack.dispatch()
                break
            }
        }
    }
}
