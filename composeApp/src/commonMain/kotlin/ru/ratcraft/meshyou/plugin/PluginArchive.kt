package ru.ratcraft.meshyou.plugin

/** Запись внутри `.myp`-архива. */
data class PluginArchiveEntry(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val compressedSize: Long = 0
)

private fun loadArchiveBytes(path: String): ByteArray? = fsReadBytes(path)

/**
 * Список файлов архива без распаковки. Работает одинаково на всех платформах:
 * ZIP разбирается в общем коде, поэтому iOS не требует сторонних архиваторов.
 */
fun inspectPluginArchive(path: String): List<PluginArchiveEntry> {
    val bytes = loadArchiveBytes(path) ?: return emptyList()
    return parseZipDirectory(bytes).map { header ->
        PluginArchiveEntry(
            name = header.name,
            isDirectory = header.isDirectory,
            size = header.size,
            compressedSize = header.compressedSize.toLong() and 0xFFFFFFFFL
        )
    }
}

/** Читает текстовый файл из архива (manifest.json, файлы локалей). */
fun readPluginArchiveText(path: String, entryName: String): String? {
    val bytes = loadArchiveBytes(path) ?: return null
    val entry = parseZipDirectory(bytes).firstOrNull { it.name == entryName && !it.isDirectory }
        ?: return null
    val content = readZipEntry(bytes, entry) ?: return null
    return content.decodeToString()
}

/** Распаковывает архив в [destinationDir], пропуская небезопасные записи. */
fun extractPluginArchive(path: String, destinationDir: String): Boolean {
    val bytes = loadArchiveBytes(path) ?: return false
    if (!fsEnsureDir(destinationDir)) return false
    val headers = parseZipDirectory(bytes)
    if (headers.isEmpty()) return false

    for (header in headers) {
        if (!PluginRules.isSafeRelativePath(header.name)) return false
        val target = joinPath(destinationDir, header.name)
        if (header.isDirectory) {
            fsEnsureDir(target)
            continue
        }
        if (PluginRules.isForbiddenArchiveEntry(header.name)) return false
        val content = readZipEntry(bytes, header)
            ?: return false
        if (!fsWriteBytes(target, content)) return false
    }
    return true
}

/** Проверяет содержимое архива перед установкой. Возвращает ошибку или null. */
fun validatePluginArchive(entries: List<PluginArchiveEntry>): String? {
    if (entries.isEmpty()) return "Архив пуст или повреждён"
    val badPath = entries.firstOrNull { !PluginRules.isSafeRelativePath(it.name) }
    if (badPath != null) return "Небезопасный путь в архиве: ${badPath.name}"
    val forbidden = entries.firstOrNull { !it.isDirectory && PluginRules.isForbiddenArchiveEntry(it.name) }
    if (forbidden != null) return "Запрещённый файл в архиве: ${forbidden.name}"
    val bomb = entries.firstOrNull { entry ->
        !entry.isDirectory && PluginStaticScanner.isSuspiciousCompression(entry.compressedSize, entry.size)
    }
    if (bomb != null) return "Подозрение на zip-бомбу: ${bomb.name}"
    if (entries.none { it.name == "manifest.json" && !it.isDirectory }) {
        return "В корне архива нет manifest.json"
    }
    return null
}
