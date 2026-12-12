package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Манифест плагина: `manifest.json` в корне `.myp`.
 *
 * Валидация строгая: идентификатор в reverse-domain, semver, известные разрешения,
 * точка входа — JavaScript внутри пакета.
 */
@Serializable
data class PluginManifest(
    val id: String = "",
    val name: String = "",
    val version: String = "",
    val author: String? = null,
    val description: String? = null,
    val apiVersion: Int = 0,
    val minAppVersion: String? = null,
    val entry: String = "",
    val icon: String? = null,
    val permissions: List<String> = emptyList(),
    val contributes: PluginContributes = PluginContributes()
)

@Serializable
data class PluginContributes(
    val widgets: List<PluginWidgetDecl> = emptyList(),
    val markFormulas: List<PluginFormulaDecl> = emptyList(),
    val behaviors: List<PluginBehaviorDecl> = emptyList(),
    val strings: PluginStringsDecl = PluginStringsDecl(),
    val locales: List<PluginLocaleDecl> = emptyList(),
    val notificationRules: List<String> = emptyList(),
    val commands: List<String> = emptyList(),
    val searchProviders: List<String> = emptyList(),
    val settings: PluginSettingsDecl = PluginSettingsDecl()
)

@Serializable
data class PluginSettingsDecl(
    val fields: List<PluginSettingField> = emptyList()
)

@Serializable
data class PluginSettingField(
    val key: String = "",
    val type: String = "string",
    val title: String = "",
    val description: String? = null,
    val default: String? = null,
    val options: List<String> = emptyList(),
    val min: Double? = null,
    val max: Double? = null
)

@Serializable
data class PluginWidgetDecl(
    val id: String = "",
    val title: String = "",
    val size: String = "medium",
    val refreshMs: Long = 60_000
)

@Serializable
data class PluginFormulaDecl(val id: String = "", val title: String = "")

@Serializable
data class PluginBehaviorDecl(val id: String = "", val hook: String = "")

@Serializable
data class PluginStringsDecl(val files: List<String> = emptyList())

@Serializable
data class PluginLocaleDecl(val code: String = "", val name: String = "", val file: String = "")

/** Ошибка установки с человекочитаемым текстом. */
class PluginException(message: String) : Exception(message)

object PluginRules {
    const val API_VERSION = 1
    const val MAX_ARCHIVE_BYTES = 5L * 1024 * 1024
    const val MAX_STORAGE_BYTES = 256L * 1024
    const val MAX_CONSECUTIVE_CRASHES = 5

    private val ID_REGEX = Regex("^[a-z0-9]+([.-][a-z0-9]+)+$")
    private val SEMVER_REGEX = Regex("^\\d+\\.\\d+\\.\\d+([-+][0-9A-Za-z.-]+)?$")
    private val ENTRY_REGEX = Regex("^[A-Za-z0-9_./-]+\\.js$")

    /** Разрешения, которые понимает host API v1. */
    val ALLOWED_PERMISSIONS: Set<String> = setOf(
        "storage",
        "data.profile.basic",
        "data.schedule.read",
        "data.homework.read",
        "data.marks.read",
        "data.attendance.read",
        "data.exams.read",
        "data.gamification.read",
        "data.portfolio.read",
        "data.meals.read",
        "ui.dashboard",
        "ui.strings",
        "ui.locale",
        "ui.theme",
        "behavior.schedule",
        "behavior.homework",
        "behavior.marks",
        "behavior.attendance",
        "notifications",
        "commands",
        "search"
    )

    /** Ключи строк, которые плагин не имеет права переопределять. */
    val FORBIDDEN_STRING_PREFIXES = listOf("auth.", "security.", "permission.", "legal.")
    val FORBIDDEN_STRING_KEYS = setOf("action.delete", "action.logout", "action.send", "action.pay")

    /** Расширения, которых не должно быть в архиве. */
    val FORBIDDEN_EXTENSIONS = setOf(
        "so", "dylib", "dll", "dex", "class", "jar", "exe", "msi", "dmg", "app",
        "zip", "myp", "apk", "ipa", "aab", "bin", "sh", "bat", "cmd", "ps1", "dylib"
    )

    fun isValidId(id: String): Boolean = ID_REGEX.matches(id)
    fun isSemver(version: String): Boolean = SEMVER_REGEX.matches(version)

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.startsWith("\\")) return false
        if (path.contains("..")) return false
        if (path.contains(":")) return false
        return true
    }

    fun isForbiddenArchiveEntry(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext.isNotEmpty() && ext in FORBIDDEN_EXTENSIONS
    }

    fun isForbiddenStringKey(key: String): Boolean {
        if (key in FORBIDDEN_STRING_KEYS) return true
        return FORBIDDEN_STRING_PREFIXES.any { key.startsWith(it) }
    }

    /** Сравнение версий вида 1.2.3; возвращает >0, если [a] новее [b]. */
    fun compareVersions(a: String, b: String): Int {
        val left = partsOf(a)
        val right = partsOf(b)
        val max = maxOf(left.size, right.size)
        for (i in 0 until max) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    private fun partsOf(version: String): List<Int> = version
        .trim()
        .removePrefix("v")
        .split('.', '-', '+', '_')
        .mapNotNull { it.toIntOrNull() }
        .ifEmpty { listOf(0) }

    fun parseManifest(raw: String, appVersion: String): PluginManifest {
        val manifest = try {
            PluginJson.decodeFromString(PluginManifest.serializer(), raw)
        } catch (e: Exception) {
            throw PluginException("manifest.json не разбирается: ${e.message}")
        }
        validate(manifest, appVersion)
        return manifest
    }

    fun validate(manifest: PluginManifest, appVersion: String) {
        if (!isValidId(manifest.id)) {
            throw PluginException("Некорректный id «${manifest.id}»: нужен reverse-domain, например ru.example.plugin")
        }
        if (manifest.name.isBlank()) throw PluginException("Не указано название плагина")
        if (!isSemver(manifest.version)) throw PluginException("Версия «${manifest.version}» не semver")
        if (manifest.apiVersion != API_VERSION) {
            throw PluginException("Плагин рассчитан на API ${manifest.apiVersion}, поддерживается $API_VERSION")
        }
        if (!ENTRY_REGEX.matches(manifest.entry) || !isSafeRelativePath(manifest.entry)) {
            throw PluginException("Некорректная точка входа «${manifest.entry}»")
        }
        val unknown = manifest.permissions.filterNot { it in ALLOWED_PERMISSIONS }
        if (unknown.isNotEmpty()) {
            throw PluginException("Неизвестные разрешения: ${unknown.joinToString(", ")}")
        }
        val minApp = manifest.minAppVersion
        if (!minApp.isNullOrBlank() && compareVersions(appVersion, minApp) < 0) {
            throw PluginException("Нужна версия приложения $minApp или новее")
        }
        val unsafe = manifest.contributes.strings.files.filterNot { isSafeRelativePath(it) }
        if (unsafe.isNotEmpty()) {
            throw PluginException("Некорректные пути файлов строк: ${unsafe.joinToString(", ")}")
        }
    }

    val PluginJson = Json {
        ignoreUnknownKeys = true
        isLenient = false
        encodeDefaults = true
    }
}
