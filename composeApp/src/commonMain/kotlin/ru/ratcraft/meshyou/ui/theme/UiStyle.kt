package ru.ratcraft.meshyou.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Визуальный стиль интерфейса.
 *
 * [MATERIAL3] — обычное оформление Material 3.
 * [LIQUID_GLASS] — «жидкое стекло» в духе iOS: полупрозрачная тёмная капсула,
 * тонкий светлый контур и мягкий блик сверху.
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

/**
 * Стеклянная поверхность в стиле iOS: полупрозрачная подложка, верхний блик и
 * волосяная светлая кромка. При выключенном [UiStyle.LIQUID_GLASS] модификатор
 * ничего не меняет.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    tintStrength: Float = 1f,
    borderStrength: Float = 1f
): Modifier = composed {
    if (LocalUiStyle.current != UiStyle.LIQUID_GLASS) return@composed this
    val dark = LocalIsDarkTheme.current
    val tint = tintStrength.coerceIn(0f, 1f)
    val borderAlpha = (if (dark) 0.30f else 0.75f) * borderStrength.coerceIn(0f, 1f)

    // В тёмной теме стекло подсвечивает фон, в светлой — мягко затемняет.
    val fillTop = if (dark) Color.White.copy(alpha = 0.11f * tint) else Color.White.copy(alpha = 0.62f * tint)
    val fillBottom = if (dark) Color.White.copy(alpha = 0.05f * tint) else Color.White.copy(alpha = 0.34f * tint)
    val sheen = if (dark) Color.White.copy(alpha = 0.16f * tint) else Color.White.copy(alpha = 0.42f * tint)
    val edge = Color.White.copy(alpha = borderAlpha)
    val innerShade = if (dark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.06f)

    this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
        .background(Brush.verticalGradient(0f to sheen, 0.55f to Color.Transparent))
        .background(Brush.verticalGradient(0.72f to Color.Transparent, 1f to innerShade))
        .border(BorderStroke(1.dp, edge), shape)
}
