package ru.ratcraft.meshyou.plugin

/**
 * Файловая база плагинов. Отдельная от кэша и настроек приложения (§9 ТЗ).
 */
object PluginLayout {
    const val REGISTRY_FILE = "registry.json"
    const val INSTALLED_DIR = "installed"
    const val PACKAGES_DIR = "packages"
    const val DATA_DIR = "data"
    const val TMP_DIR = "tmp"
    const val QUARANTINE_DIR = "quarantine"

    fun root(): String = pluginRootDir()
    fun registryPath(): String = joinPath(root(), REGISTRY_FILE)
    fun installedDir(): String = joinPath(root(), INSTALLED_DIR)
    fun packagesDir(): String = joinPath(root(), PACKAGES_DIR)
    fun dataDir(id: String): String = joinPath(joinPath(root(), DATA_DIR), id)
    fun tmpDir(): String = joinPath(root(), TMP_DIR)
    fun quarantineDir(): String = joinPath(root(), QUARANTINE_DIR)
    fun installedVersionDir(id: String, version: String): String =
        joinPath(joinPath(installedDir(), id), version)
}

/** Корень `plugins/` по правилам платформы. */
expect fun pluginRootDir(): String

expect fun joinPath(base: String, name: String): String

expect fun fsEnsureDir(path: String): Boolean

expect fun fsExists(path: String): Boolean

expect fun fsIsDirectory(path: String): Boolean

expect fun fsReadText(path: String): String?

expect fun fsWriteText(path: String, text: String): Boolean

expect fun fsList(path: String): List<String>

expect fun fsDelete(path: String): Boolean

expect fun fsCopyFile(sourcePath: String, destinationPath: String): Boolean

expect fun fsFileSize(path: String): Long

expect fun fsReadBytes(path: String): ByteArray?

expect fun fsWriteBytes(path: String, bytes: ByteArray): Boolean

/**
 * Системный выбор файла `.myp`. Возвращает путь к выбранному файлу или null.
 * На платформах без файлового диалога возвращает null.
 */
expect fun pickPluginArchive(): String?
