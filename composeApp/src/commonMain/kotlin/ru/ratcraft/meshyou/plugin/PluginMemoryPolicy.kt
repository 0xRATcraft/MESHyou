package ru.ratcraft.meshyou.plugin

/**
 * Бюджет памяти плагина (§7.7, §17.5).
 *
 * `effectiveMin = max(8, minMb, 8 + сумма памяти библиотек)`,
 * ползунок от `effectiveMin` до 1024 с шагом 8, по умолчанию рекомендация.
 */
object PluginMemoryPolicy {

    const val BASE_MB = 8
    const val MAX_MB = 1024
    const val STEP_MB = 8
    const val DEFAULT_MB = 32

    data class Limits(
        val effectiveMinMb: Int,
        val recommendedMb: Int,
        val maxMb: Int = MAX_MB
    ) {
        val values: List<Int>
            get() = generateSequence(effectiveMinMb) { it + STEP_MB }
                .takeWhile { it <= maxMb }
                .toList()

        fun sanitize(value: Int): Int = value.coerceIn(effectiveMinMb, maxMb)

        fun isBelowRecommendation(value: Int): Boolean = value < recommendedMb
    }

    /**
     * Проверяет память из манифеста/каталога. Возвращает ошибку с причиной,
     * если запись должна быть скрыта (`SKIP` по ТЗ).
     */
    fun limits(
        recommendedMb: Int?,
        minMb: Int?,
        libraries: List<String>
    ): Result<Limits> = runCatching {
        val unknownLibraries = PluginLibraries.unknown(libraries)
        if (unknownLibraries.isNotEmpty()) {
            error("Неизвестные библиотеки: ${unknownLibraries.joinToString(", ")}")
        }
        val recommended = recommendedMb ?: DEFAULT_MB
        if (recommended < BASE_MB) error("Рекомендуемая память $recommended МБ меньше $BASE_MB МБ")
        if (recommended > MAX_MB) error("Рекомендуемая память $recommended МБ больше $MAX_MB МБ")

        val libraryMin = PluginLibraries.totalMinMemoryMb(libraries) ?: 0
        val requestedMin = minMb ?: BASE_MB
        if (requestedMin < BASE_MB) error("Минимальная память $requestedMin МБ меньше $BASE_MB МБ")
        if (requestedMin > recommended) {
            error("Минимальная память $requestedMin МБ больше рекомендуемой $recommended МБ")
        }

        val effectiveMin = maxOf(BASE_MB, requestedMin, BASE_MB + libraryMin)
        if (recommended < effectiveMin) {
            error("Рекомендуемая память $recommended МБ меньше минимума $effectiveMin МБ для выбранных библиотек")
        }
        Limits(effectiveMinMb = effectiveMin, recommendedMb = recommended)
    }

    /** Лимит в байтах для `JS_SetMemoryLimit`. */
    fun toBytes(megabytes: Int): Long = megabytes.coerceIn(BASE_MB, MAX_MB).toLong() * 1024L * 1024L
}
