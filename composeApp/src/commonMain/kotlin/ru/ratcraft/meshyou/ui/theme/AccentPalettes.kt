package ru.ratcraft.meshyou.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class AccentPreset(
    val id: String,
    val name: String,
    val seedColor: Color
)

const val ACCENT_MONET_ID = "MONET"
const val ACCENT_WALLPAPER_ID = "WALLPAPER"
const val ACCENT_CUSTOM_ID = "CUSTOM"

val PRESET_ACCENTS: List<AccentPreset> = listOf(
    AccentPreset("INDIGO", "Индиго", Color(0xFF4F5BD5)),
    AccentPreset("COBALT", "Кобальт", Color(0xFF2B6CB0)),
    AccentPreset("CYAN", "Небо", Color(0xFF00838F)),
    AccentPreset("TEAL", "Бирюза", Color(0xFF00796B)),
    AccentPreset("EMERALD", "Изумруд", Color(0xFF1B8A5A)),
    AccentPreset("MINT", "Шалфей", Color(0xFF4F7942)),
    AccentPreset("LIME", "Лайм", Color(0xFF7A8F28)),
    AccentPreset("AMBER", "Янтарь", Color(0xFFC27803)),
    AccentPreset("CORAL", "Коралл", Color(0xFFD95B43)),
    AccentPreset("RUBY", "Рубин", Color(0xFFC62828)),
    AccentPreset("ROSE", "Малина", Color(0xFFC2185B)),
    AccentPreset("SAKURA", "Сакура", Color(0xFFD84B8C)),
    AccentPreset("PLUM", "Слива", Color(0xFF8E24AA)),
    AccentPreset("VIOLET", "Фиалка", Color(0xFF6750A4)),
    AccentPreset("GRAPHITE", "Графит", Color(0xFF546E7A)),
    AccentPreset("MONOCHROME", "Монохром", Color(0xFF757575))
)

private val schemeCache = mutableMapOf<Long, ColorScheme>()

fun generateM3ColorScheme(seedColor: Color, darkTheme: Boolean): ColorScheme {
    val argb = seedColor.toArgb()
    val key = (argb.toLong() shl 1) or (if (darkTheme) 1L else 0L)
    return schemeCache.getOrPut(key) {
        HctColorEngine.generateScheme(seedColor, darkTheme)
    }
}

fun prewarmPresetSchemes() {
    for (preset in PRESET_ACCENTS) {
        generateM3ColorScheme(preset.seedColor, darkTheme = true)
        generateM3ColorScheme(preset.seedColor, darkTheme = false)
    }
}
