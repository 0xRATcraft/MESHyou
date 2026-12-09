package ru.ratcraft.meshyou.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSpecified
import ru.ratcraft.meshyou.generated.resources.Res
import ru.ratcraft.meshyou.generated.resources.caveat
import ru.ratcraft.meshyou.generated.resources.comfortaa
import ru.ratcraft.meshyou.generated.resources.fira_sans
import ru.ratcraft.meshyou.generated.resources.google_sans_flex
import ru.ratcraft.meshyou.generated.resources.inter
import ru.ratcraft.meshyou.generated.resources.jetbrains_mono
import ru.ratcraft.meshyou.generated.resources.jost
import ru.ratcraft.meshyou.generated.resources.manrope
import ru.ratcraft.meshyou.generated.resources.montserrat
import ru.ratcraft.meshyou.generated.resources.nothing_ndot
import ru.ratcraft.meshyou.generated.resources.nunito
import ru.ratcraft.meshyou.generated.resources.oswald
import ru.ratcraft.meshyou.generated.resources.playfair_display
import ru.ratcraft.meshyou.generated.resources.rubik
import ru.ratcraft.meshyou.generated.resources.tektur
import ru.ratcraft.meshyou.generated.resources.unbounded
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

const val APP_FONT_SYSTEM = "SYSTEM"

data class AppFontOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val fontRes: FontResource?
)

val APP_FONT_OPTIONS: List<AppFontOption> = listOf(
    AppFontOption(APP_FONT_SYSTEM, "Системный", "Стандартный шрифт устройства", null),
    AppFontOption("GOOGLE_SANS_FLEX", "Google Sans Flex", "Фирменный выразительный гротеск", Res.font.google_sans_flex),
    AppFontOption("NUNITO", "Nunito", "Мягкий округлый гротеск", Res.font.nunito),
    AppFontOption("NOTHING_NDOT", "Nothing Ndot", "Точечный матричный с кириллицей", Res.font.nothing_ndot),
    AppFontOption("JETBRAINS_MONO", "JetBrains Mono", "Моноширинный терминальный", Res.font.jetbrains_mono),
    AppFontOption("INTER", "Inter", "Чистый экранный гротеск", Res.font.inter),
    AppFontOption("MANROPE", "Manrope", "Современный геометрический", Res.font.manrope),
    AppFontOption("MONTSERRAT", "Montserrat", "Выразительный геометрический", Res.font.montserrat),
    AppFontOption("RUBIK", "Rubik", "Дружелюбный полуокруглый", Res.font.rubik),
    AppFontOption("COMFORTAA", "Comfortaa", "Плавный округлый", Res.font.comfortaa),
    AppFontOption("OSWALD", "Oswald", "Узкий акцентный", Res.font.oswald),
    AppFontOption("PLAYFAIR_DISPLAY", "Playfair Display", "Классическая антиква с засечками", Res.font.playfair_display),
    AppFontOption("CAVEAT", "Caveat", "Рукописный стиль", Res.font.caveat),
    AppFontOption("UNBOUNDED", "Unbounded", "Широкий современный гротеск", Res.font.unbounded),
    AppFontOption("JOST", "Jost", "Геометрический в духе Futura", Res.font.jost),
    AppFontOption("TEKTUR", "Tektur", "Технологичный рубленный", Res.font.tektur),
    AppFontOption("FIRA_SANS", "Fira Sans", "Гуманистический без засечек", Res.font.fira_sans)
)

private val FONT_WEIGHT_SLOTS = listOf(
    FontWeight.Light,
    FontWeight.Normal,
    FontWeight.Medium,
    FontWeight.SemiBold,
    FontWeight.Bold,
    FontWeight.ExtraBold,
    FontWeight.Black
)

fun findFontOption(fontId: String): AppFontOption =
    APP_FONT_OPTIONS.firstOrNull { it.id == fontId } ?: APP_FONT_OPTIONS.first()

@Composable
fun appFontFamily(fontId: String, @Suppress("UNUSED_PARAMETER") fontWeightDelta: Int = 0): FontFamily? {
    val option = findFontOption(fontId)
    val fontRes = option.fontRes ?: return null
    return FontFamily(
        FONT_WEIGHT_SLOTS.map { slotWeight ->
            Font(resource = fontRes, weight = slotWeight)
        }
    )
}

fun buildAppTypography(
    fontFamily: FontFamily?,
    fontScale: Float = 1.0f,
    fontWeightDelta: Int = 0
): Typography {
    val base = Typography()
    val safeScale = fontScale.coerceIn(0.8f, 1.3f)
    if (fontFamily == null && safeScale == 1.0f && fontWeightDelta == 0) return base

    fun adjust(style: TextStyle): TextStyle {
        val baseWeight = style.fontWeight?.weight ?: 400
        val newWeight = if (fontWeightDelta != 0) {
            FontWeight((baseWeight + fontWeightDelta).coerceIn(100, 900))
        } else {
            style.fontWeight
        }
        return style.copy(
            fontFamily = fontFamily ?: style.fontFamily,
            fontSize = if (safeScale != 1.0f && style.fontSize.isSpecified) style.fontSize * safeScale else style.fontSize,
            lineHeight = if (safeScale != 1.0f && style.lineHeight.isSpecified) style.lineHeight * safeScale else style.lineHeight,
            fontWeight = newWeight
        )
    }

    return base.copy(
        displayLarge = adjust(base.displayLarge),
        displayMedium = adjust(base.displayMedium),
        displaySmall = adjust(base.displaySmall),
        headlineLarge = adjust(base.headlineLarge),
        headlineMedium = adjust(base.headlineMedium),
        headlineSmall = adjust(base.headlineSmall),
        titleLarge = adjust(base.titleLarge),
        titleMedium = adjust(base.titleMedium),
        titleSmall = adjust(base.titleSmall),
        bodyLarge = adjust(base.bodyLarge),
        bodyMedium = adjust(base.bodyMedium),
        bodySmall = adjust(base.bodySmall),
        labelLarge = adjust(base.labelLarge),
        labelMedium = adjust(base.labelMedium),
        labelSmall = adjust(base.labelSmall)
    )
}
