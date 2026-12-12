package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.Serializable
import ru.ratcraft.meshyou.data.remote.sha256

@Serializable
data class InstalledPlugin(
    val id: String = "",
    val name: String = "",
    val version: String = "",
    val enabled: Boolean = true,
    val permissions: List<String> = emptyList(),
    val installedAt: String = "",
    val crashes: Int = 0
)

@Serializable
data class PluginRegistry(val plugins: List<InstalledPlugin> = emptyList())

/**
 * Установка/удаление плагинов и состояние реестра.
 *
 * Установка атомарна на уровне версии: новая версия распаковывается в свой
 * каталог `installed/<id>/<version>/`, и только после успеха запись в реестре
 * переключается на неё. Старый каталог остаётся для отката.
 */
object PluginManager {

    fun loadRegistry(): PluginRegistry {
        val raw = fsReadText(PluginLayout.registryPath()) ?: return PluginRegistry()
        return runCatching {
            PluginRules.PluginJson.decodeFromString(PluginRegistry.serializer(), raw)
        }.getOrDefault(PluginRegistry())
    }

    fun saveRegistry(registry: PluginRegistry): Boolean {
        fsEnsureDir(PluginLayout.root())
        return fsWriteText(
            PluginLayout.registryPath(),
            PluginRules.PluginJson.encodeToString(PluginRegistry.serializer(), registry)
        )
    }

    fun installedManifest(plugin: InstalledPlugin): PluginManifest? {
        val path = joinPath(PluginLayout.installedVersionDir(plugin.id, plugin.version), "manifest.json")
        val raw = fsReadText(path) ?: return null
        return runCatching {
            PluginRules.PluginJson.decodeFromString(PluginManifest.serializer(), raw)
        }.getOrNull()
    }

    /**
     * Проверяет архив и возвращает манифест, ничего не устанавливая —
     * экран прав показывает его до подтверждения.
     */
    fun inspect(archivePath: String): PluginManifest {
        val size = fsFileSize(archivePath)
        if (size <= 0L) throw PluginException("Файл пустой или не найден")
        if (size > PluginRules.MAX_ARCHIVE_BYTES) {
            throw PluginException("Архив больше ${PluginRules.MAX_ARCHIVE_BYTES / 1024 / 1024} МиБ")
        }
        val entries = inspectPluginArchive(archivePath)
        validatePluginArchive(entries)?.let { throw PluginException(it) }
        val manifestRaw = readPluginArchiveText(archivePath, "manifest.json")
            ?: throw PluginException("Не удалось прочитать manifest.json")
        return PluginRules.parseManifest(manifestRaw, appVersionName())
    }

    fun install(
        archivePath: String,
        expectedSha256: String? = null
    ): InstalledPlugin {
        val manifest = inspect(archivePath)

        if (!expectedSha256.isNullOrBlank()) {
            val actual = hashOf(archivePath)
            if (!actual.equals(expectedSha256, ignoreCase = true)) {
                throw PluginException("sha256 не совпадает: файл повреждён или подменён")
            }
        }

        val entries = inspectPluginArchive(archivePath)
        if (entries.none { it.name == manifest.entry && !it.isDirectory }) {
            throw PluginException("В архиве нет точки входа ${manifest.entry}")
        }

        val targetDir = PluginLayout.installedVersionDir(manifest.id, manifest.version)
        fsDelete(targetDir)
        fsEnsureDir(targetDir)
        if (!extractPluginArchive(archivePath, targetDir)) {
            fsDelete(targetDir)
            throw PluginException("Не удалось распаковать архив")
        }

        // Аудит и откат: храним оригинальный пакет.
        val packagePath = joinPath(
            joinPath(PluginLayout.packagesDir(), manifest.id),
            "${manifest.version}.myp"
        )
        fsCopyFile(archivePath, packagePath)

        val registry = loadRegistry()
        val entry = InstalledPlugin(
            id = manifest.id,
            name = manifest.name,
            version = manifest.version,
            enabled = true,
            permissions = manifest.permissions,
            installedAt = "",
            crashes = 0
        )
        val updated = registry.plugins
            .filterNot { it.id == manifest.id }
            .plus(entry)
        if (!saveRegistry(PluginRegistry(updated))) {
            fsDelete(targetDir)
            throw PluginException("Не удалось сохранить реестр плагинов")
        }
        return entry
    }

    fun setEnabled(id: String, enabled: Boolean): Boolean {
        val registry = loadRegistry()
        val updated = registry.plugins.map { if (it.id == id) it.copy(enabled = enabled) else it }
        return saveRegistry(PluginRegistry(updated))
    }

    fun uninstall(id: String): Boolean {
        val registry = loadRegistry()
        val plugin = registry.plugins.firstOrNull { it.id == id } ?: return false
        fsDelete(joinPath(PluginLayout.installedDir(), id))
        fsDelete(joinPath(PluginLayout.packagesDir(), id))
        fsDelete(PluginLayout.dataDir(id))
        return saveRegistry(PluginRegistry(registry.plugins.filterNot { it.id == id }))
    }

    fun isUpdateAvailable(installed: InstalledPlugin, catalogVersion: String): Boolean =
        PluginRules.compareVersions(catalogVersion, installed.version) > 0

    private fun appVersionName(): String = ru.ratcraft.meshyou.generated.APP_VERSION_NAME

    private fun hashOf(path: String): String {
        val bytes = fsReadBytes(path) ?: throw PluginException("Не удалось прочитать файл")
        return sha256(bytes).joinToString("") { byte ->
            val value = byte.toInt() and 0xFF
            value.toString(16).padStart(2, '0')
        }
    }
}
