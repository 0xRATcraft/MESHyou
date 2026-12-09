package ru.ratcraft.meshyou.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Точный порт физики Material 3 Predictive Back из exteraGram / exteraless (PredictiveBackAnimationHelper).
 */
object PredictiveBackPhysics {

    private val gestureEasing: Easing = CubicBezierEasing(0.1f, 0.1f, 0.0f, 1.0f)

    // M3 Emphasized curve:
    // Segment 1: (0,0) -> (0.05, 0), (0.133333, 0.06), (0.166666, 0.4)
    // Segment 2: (0.166666, 0.4) -> (0.208333, 0.82), (0.25, 1.0), (1.0, 1.0)
    val postCommitEasing: Easing = Easing { fraction ->
        val x = fraction.coerceIn(0f, 1f)
        when {
            x <= 0f -> 0f
            x >= 1f -> 1f
            x < 0.166666f -> solveCubicBezierY(
                xTarget = x,
                x0 = 0f, y0 = 0f,
                x1 = 0.05f, y1 = 0f,
                x2 = 0.133333f, y2 = 0.06f,
                x3 = 0.166666f, y3 = 0.4f
            )
            else -> solveCubicBezierY(
                xTarget = x,
                x0 = 0.166666f, y0 = 0.4f,
                x1 = 0.208333f, y1 = 0.82f,
                x2 = 0.25f, y2 = 1.0f,
                x3 = 1.0f, y3 = 1.0f
            )
        }
    }

    // EASE_OUT_QUINT для отмены свайпа
    val cancelEasing: Easing = CubicBezierEasing(0.23f, 1.0f, 0.32f, 1.0f)

    const val POST_COMMIT_DURATION_MS = 375
    const val SPRING_STIFFNESS = 900f
    const val SPRING_DAMPING = 1.0f // Spring.DampingRatioNoBouncy
    const val BACK_PARALLAX_FACTOR = 0.35f

    fun cancelDurationMs(startProgress: Float): Int =
        max(120, (startProgress.coerceIn(0f, 1f) * 220f).toInt())

    fun interpolateGesture(rawProgress: Float): Float =
        gestureEasing.transform(rawProgress.coerceIn(0f, 1f))

    fun computeYOffsetPx(
        containerHeightPx: Float,
        currentRectHeightPx: Float,
        dyPx: Float,
        dp8Px: Float
    ): Float {
        val half = containerHeightPx / 2f
        if (half <= 0f) return 0f
        val sign = if (dyPx < 0f) -1f else 1f
        val raw = (min(half, abs(dyPx)) / half).coerceIn(0f, 1f)
        // DecelerateInterpolator(1.0f): 1 - (1 - x)^2
        val t = 1f - (1f - raw) * (1f - raw)
        val maxOffset = max(0f, (containerHeightPx - currentRectHeightPx) / 2f - dp8Px)
        return sign * t * maxOffset
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun solveCubicBezierY(
        xTarget: Float,
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float
    ): Float {
        var lo = 0f
        var hi = 1f
        for (i in 0 until 20) {
            val mid = (lo + hi) * 0.5f
            val x = cubicBezier(mid, x0, x1, x2, x3)
            if (x < xTarget) lo = mid else hi = mid
        }
        val t = (lo + hi) * 0.5f
        return cubicBezier(t, y0, y1, y2, y3)
    }

    private fun cubicBezier(t: Float, p0: Float, p1: Float, p2: Float, p3: Float): Float {
        val u = 1f - t
        return u * u * u * p0 +
            3f * u * u * t * p1 +
            3f * u * t * t * p2 +
            t * t * t * p3
    }
}
