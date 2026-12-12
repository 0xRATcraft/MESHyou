package ru.ratcraft.meshyou.plugin

/** Запись внутри `.myp`-архива. */
data class PluginArchiveEntry(
    val name: String,
    val isDirectory: Boolean,
    val size: Long
)

/**
 * Читает список файлов архива без распаковки.
 * Небезопасные имена (path-traversal, абсолютные пути) отбрасываются вызывающей стороной.
 */
expect fun inspectPluginArchive(path: String): List<PluginArchiveEntry>

/** Читает текстовый файл из архива (manifest.json, файлы локалей). */
expect fun readPluginArchiveText(path: String, entryName: String): String?

/** Распаковывает архив в [destinationDir], пропуская небезопасные записи. */
expect fun extractPluginArchive(path: String, destinationDir: String): Boolean

/** Проверяет содержимое архива перед установкой. Возвращает ошибку или null. */
fun validatePluginArchive(entries: List<PluginArchiveEntry>): String? {
    if (entries.isEmpty()) return "Архив пуст"
    val badPath = entries.firstOrNull { !PluginRules.isSafeRelativePath(it.name) }
    if (badPath != null) return "Небезопасный путь в архиве: ${badPath.name}"
    val forbidden = entries.firstOrNull { !it.isDirectory && PluginRules.isForbiddenArchiveEntry(it.name) }
    if (forbidden != null) return "Запрещённый файл в архиве: ${forbidden.name}"
    if (entries.none { it.name == "manifest.json" && !it.isDirectory }) {
        return "В корне архива нет manifest.json"
    }
    return null
}
