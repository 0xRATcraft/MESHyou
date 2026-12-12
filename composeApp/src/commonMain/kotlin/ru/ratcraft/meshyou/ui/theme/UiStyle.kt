package ru.ratcraft.meshyou.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Визуальный стиль интерфейса.
 *
 * [MATERIAL3] — обычное оформление Material 3.
 * [LIQUID_GLASS] — «жидкое стекло» в духе iOS: полупрозрачные поверхности,
 * блик сверху и тонкая светлая кромка.
 */
enum class UiStyle {
    MATERIAL3,
    LIQUID_GLASS;

    companion object {
        fun fromId(id: String?): UiStyle =
            if (id == GLASS_ID) LIQUID_GLASS else MATERIAL3

        const val GLASS_ID = "GLASS"
        const val MATERIAL_ID = "M3"
    }

    val id: String
        get() = if (this == LIQUID_GLASS) GLASS_ID else MATERIAL_ID
}

val LocalUiStyle = compositionLocalOf { UiStyle.MATERIAL3 }

fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    tintStrength: Float = 1f,
    borderStrength: Float = 1f
): Modifier = composed {
    if (LocalUiStyle.current != UiStyle.LIQUID_GLASS) return@composed this
    val dark = LocalIsDarkTheme.current
    val topTint = if (dark) 0.14f else 0.42f
    val bottomTint = if (dark) 0.04f else 0.16f
    val highlight = if (dark) 0.16f else 0.26f
    val border = if (dark) 0.18f else 0.55f
    val tint = tintStrength.coerceIn(0f, 1f)
    val borderAlpha = (border * borderStrength).coerceIn(0f, 1f)

    this
        .clip(shape)
        .drawWithContent {
            drawContent()

            // Основной «стеклянный» тон.
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topTint * tint),
                        Color.White.copy(alpha = bottomTint * tint)
                    )
                )
            )

            // Верхний блик, как отражение на стекле.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = highlight * tint),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
            )

            // Тонкая светлая кромка.
            if (borderAlpha > 0.01f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = borderAlpha),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = size.minDimension * 0.12f,
                        y = size.minDimension * 0.12f
                    ),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
}
