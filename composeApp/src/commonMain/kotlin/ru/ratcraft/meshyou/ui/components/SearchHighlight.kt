package ru.ratcraft.meshyou.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Мягко подсвечивает карточку, к которой перешли из поиска: тонированный фон и
 * светлая кромка. Радиальный «пульс» намеренно не рисуется — на больших карточках
 * он оставлял заметный круг, который не исчезал после окончания анимации.
 */
fun Modifier.searchHighlight(
    highlighted: Boolean,
    cornerRadius: Dp = 20.dp
): Modifier = composed {
    val glowAlpha = remember { Animatable(0f) }
    val highlightColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(highlighted) {
        if (highlighted) {
            glowAlpha.snapTo(1f)
            glowAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1200, easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f))
            )
        } else {
            glowAlpha.snapTo(0f)
        }
    }

    this.drawWithContent {
        drawContent()
        val alpha = glowAlpha.value
        if (alpha > 0.01f) {
            val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            drawRoundRect(
                color = highlightColor.copy(alpha = alpha * 0.14f),
                cornerRadius = cr
            )
            drawRoundRect(
                color = highlightColor.copy(alpha = alpha * 0.65f),
                cornerRadius = cr,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
