package ru.mesh.expressive.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSpecified
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import meshexpressivekmp.composeapp.generated.resources.Res
import meshexpressivekmp.composeapp.generated.resources.caveat
import meshexpressivekmp.composeapp.generated.resources.comfortaa
import meshexpressivekmp.composeapp.generated.resources.fira_sans
import meshexpressivekmp.composeapp.generated.resources.google_sans_flex
import meshexpressivekmp.composeapp.generated.resources.impact
import meshexpressivekmp.composeapp.generated.resources.inter
import meshexpressivekmp.composeapp.generated.resources.jetbrains_mono
import meshexpressivekmp.composeapp.generated.resources.jost
import meshexpressivekmp.composeapp.generated.resources.manrope
import meshexpressivekmp.composeapp.generated.resources.montserrat
import meshexpressivekmp.composeapp.generated.resources.nothing_ndot
import meshexpressivekmp.composeapp.generated.resources.nunito
import meshexpressivekmp.composeapp.generated.resources.oswald
import meshexpressivekmp.composeapp.generated.resources.playfair_display
import meshexpressivekmp.composeapp.generated.resources.rubik
import meshexpressivekmp.composeapp.generated.resources.sf_pro
import meshexpressivekmp.composeapp.generated.resources.tektur
import meshexpressivekmp.composeapp.generated.resources.unbounded
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

const val APP_FONT_SYSTEM = "SYSTEM"
const val APP_FONT_SF_PRO = "SF_PRO"
const val APP_FONT_IMPACT = "IMPACT"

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
    AppFontOption(APP_FONT_SF_PRO, "SF Pro", "Системный гротеск Apple", Res.font.sf_pro),
    AppFontOption(APP_FONT_IMPACT, "Impact", "Плотный акцентный", Res.font.impact),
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

object AppFontPreferences {
    private const val KEY_SF_PRO_HEADINGS = "sf_pro_headings_enabled"
    private val settings: Settings by lazy { Settings() }

    private val _sfProHeadings = MutableStateFlow(settings.getBoolean(KEY_SF_PRO_HEADINGS, false))
    val sfProHeadings: StateFlow<Boolean> = _sfProHeadings.asStateFlow()

    fun setSfProHeadings(enabled: Boolean) {
        _sfProHeadings.value = enabled
        settings.putBoolean(KEY_SF_PRO_HEADINGS, enabled)
    }
}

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
    fontWeightDelta: Int = 0,
    headingFontFamily: FontFamily? = null
): Typography {
    val base = Typography()
    val safeScale = fontScale.coerceIn(0.8f, 1.3f)
    if (fontFamily == null && headingFontFamily == null && safeScale == 1.0f && fontWeightDelta == 0) return base

    fun adjust(style: TextStyle, overrideFamily: FontFamily? = fontFamily): TextStyle {
        val baseWeight = style.fontWeight?.weight ?: 400
        val newWeight = if (fontWeightDelta != 0) {
            FontWeight((baseWeight + fontWeightDelta).coerceIn(100, 900))
        } else {
            style.fontWeight
        }
        return style.copy(
            fontFamily = overrideFamily ?: style.fontFamily,
            fontSize = if (safeScale != 1.0f && style.fontSize.isSpecified) style.fontSize * safeScale else style.fontSize,
            lineHeight = if (safeScale != 1.0f && style.lineHeight.isSpecified) style.lineHeight * safeScale else style.lineHeight,
            fontWeight = newWeight
        )
    }

    val resolvedHeadingFamily = headingFontFamily ?: fontFamily

    return base.copy(
        displayLarge = adjust(base.displayLarge, resolvedHeadingFamily),
        displayMedium = adjust(base.displayMedium, resolvedHeadingFamily),
        displaySmall = adjust(base.displaySmall, resolvedHeadingFamily),
        headlineLarge = adjust(base.headlineLarge, resolvedHeadingFamily),
        headlineMedium = adjust(base.headlineMedium, resolvedHeadingFamily),
        headlineSmall = adjust(base.headlineSmall, resolvedHeadingFamily),
        titleLarge = adjust(base.titleLarge, resolvedHeadingFamily),
        titleMedium = adjust(base.titleMedium, resolvedHeadingFamily),
        titleSmall = adjust(base.titleSmall, resolvedHeadingFamily),
        bodyLarge = adjust(base.bodyLarge),
        bodyMedium = adjust(base.bodyMedium),
        bodySmall = adjust(base.bodySmall),
        labelLarge = adjust(base.labelLarge),
        labelMedium = adjust(base.labelMedium),
        labelSmall = adjust(base.labelSmall)
    )
}
