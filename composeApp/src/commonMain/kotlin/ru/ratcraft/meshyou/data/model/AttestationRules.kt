package ru.ratcraft.meshyou.data.model

import kotlinx.serialization.Serializable

/**
 * Правило «сколько оценок нужно для аттестации при N уроках в неделю».
 * Диапазон уроков задаётся включительно: [minLessonsPerWeek]..[maxLessonsPerWeek].
 */
@Serializable
data class AttestationRule(
    val minLessonsPerWeek: Int = 1,
    val maxLessonsPerWeek: Int = 1,
    val requiredMarks: Int = 3
) {
    fun matches(lessonsPerWeek: Int): Boolean =
        lessonsPerWeek in minLessonsPerWeek..maxLessonsPerWeek

    val label: String
        get() = if (minLessonsPerWeek == maxLessonsPerWeek) {
            "$minLessonsPerWeek ур./нед"
        } else {
            "$minLessonsPerWeek–$maxLessonsPerWeek ур./нед"
        }
}

object AttestationRulesDefaults {

    private const val MANY_LESSONS = 99

    val DEFAULT: List<AttestationRule> = listOf(
        AttestationRule(minLessonsPerWeek = 1, maxLessonsPerWeek = 1, requiredMarks = 3),
        AttestationRule(minLessonsPerWeek = 2, maxLessonsPerWeek = 2, requiredMarks = 4),
        AttestationRule(minLessonsPerWeek = 3, maxLessonsPerWeek = 3, requiredMarks = 5),
        AttestationRule(minLessonsPerWeek = 4, maxLessonsPerWeek = 4, requiredMarks = 6),
        AttestationRule(minLessonsPerWeek = 5, maxLessonsPerWeek = 5, requiredMarks = 7),
        AttestationRule(minLessonsPerWeek = 6, maxLessonsPerWeek = MANY_LESSONS, requiredMarks = 8)
    )

    fun normalize(rules: List<AttestationRule>): List<AttestationRule> =
        rules
            .filter { it.minLessonsPerWeek > 0 && it.requiredMarks > 0 }
            .map { rule ->
                val min = rule.minLessonsPerWeek
                val max = if (rule.maxLessonsPerWeek < min) min else rule.maxLessonsPerWeek
                rule.copy(minLessonsPerWeek = min, maxLessonsPerWeek = max)
            }
            .sortedBy { it.minLessonsPerWeek }

    fun requiredMarks(rules: List<AttestationRule>, lessonsPerWeek: Int): Int? {
        if (lessonsPerWeek <= 0) return null
        return rules.firstOrNull { it.matches(lessonsPerWeek) }?.requiredMarks
    }
}
