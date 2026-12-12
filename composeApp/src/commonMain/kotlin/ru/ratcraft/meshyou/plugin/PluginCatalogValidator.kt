package ru.ratcraft.meshyou.plugin

import ru.ratcraft.meshyou.data.remote.PluginCatalog
import ru.ratcraft.meshyou.data.remote.PluginCatalogEntry

enum class CheckLevel { OK, WARN, BLOCK, SKIP }

data class EntryCheck(
    val entry: PluginCatalogEntry,
    val level: CheckLevel,
    val reasons: List<String>
) {
    val canInstall: Boolean get() = level == CheckLevel.OK || level == CheckLevel.WARN
}

data class CatalogCheck(
    val entries: List<EntryCheck>,
    val hidden: Int
) {
    /** Записи, которые показываются в каталоге (всё, кроме SKIP). */
    val visible: List<EntryCheck> get() = entries.filter { it.level != CheckLevel.SKIP }
}

/**
 * Чекер каталога (§17.3). Каждая запись проверяется отдельно: ошибка одной
 * не должна ронять весь `plugins.json`, а невалидная запись скрывается.
 */
object PluginCatalogValidator {

    private val HTTPS = Regex("^https://.+", RegexOption.IGNORE_CASE)
    private val SHA256 = Regex("^[0-9a-fA-F]{64}$")
    private val FORBIDDEN_PERMISSIONS = setOf("network", "auth", "fs", "account")

    private fun isForbiddenPermission(permission: String): Boolean =
        permission in FORBIDDEN_PERMISSIONS ||
            permission.startsWith("auth.") ||
            permission.startsWith("fs.") ||
            permission.startsWith("account.")

    fun validate(catalog: PluginCatalog, appVersion: String): CatalogCheck {
        val seenIds = mutableSetOf<String>()
        var hidden = 0
        val checks = catalog.plugins.map { entry ->
            val check = validateEntry(entry, appVersion, seenIds)
            if (check.level == CheckLevel.SKIP) hidden++
            check
        }
        return CatalogCheck(checks, hidden)
    }

    fun validateEntry(
        entry: PluginCatalogEntry,
        appVersion: String,
        seenIds: MutableSet<String> = mutableSetOf()
    ): EntryCheck {
        val reasons = mutableListOf<String>()

        fun skip(reason: String): EntryCheck {
            reasons += reason
            return EntryCheck(entry, CheckLevel.SKIP, reasons)
        }

        if (entry.id.isBlank() || entry.name.isBlank() || entry.version.isBlank()) {
            return skip("нет id/name/version")
        }
        if (!PluginRules.isValidId(entry.id)) return skip("id не reverse-domain")
        if (!PluginRules.isSemver(entry.version)) return skip("version не semver")
        if (!seenIds.add(entry.id)) return skip("дублируется id")

        if (entry.downloadUrl.isBlank() || !HTTPS.matches(entry.downloadUrl)) {
            return skip("download_url не HTTPS")
        }
        if (entry.icon.isNullOrBlank() || !HTTPS.matches(entry.icon)) {
            return skip("icon не HTTPS")
        }
        if (!SHA256.matches(entry.sha256)) return skip("sha256 не 64 hex-символа")

        val forbiddenPermission = entry.permissions.firstOrNull { isForbiddenPermission(it) }
        if (forbiddenPermission != null) return skip("запрещённое право $forbiddenPermission")

        val unknownPermissions = entry.permissions.filterNot { it in PluginRules.ALLOWED_PERMISSIONS }
        if (unknownPermissions.isNotEmpty()) {
            return skip("неизвестные права: ${unknownPermissions.joinToString(", ")}")
        }

        val unknownLibraries = PluginLibraries.unknown(entry.libraries)
        if (unknownLibraries.isNotEmpty()) {
            return skip("неизвестные библиотеки: ${unknownLibraries.joinToString(", ")}")
        }
        val unknownConnectors = PluginConnectors.unknown(entry.connectors)
        if (unknownConnectors.isNotEmpty()) {
            return skip("неизвестные коннекторы: ${unknownConnectors.joinToString(", ")}")
        }
        val missingPermissions = PluginConnectors.missingPermissions(entry.connectors, entry.permissions)
        if (missingPermissions.isNotEmpty()) {
            return skip("коннектор без права: ${missingPermissions.joinToString(", ")}")
        }

        val memory = PluginMemoryPolicy.limits(
            recommendedMb = entry.memoryRecommendedMb,
            minMb = entry.memoryMinMb,
            libraries = entry.libraries
        )
        memory.exceptionOrNull()?.let { return skip(it.message ?: "некорректная память") }

        if (entry.apiVersion > PluginRules.API_VERSION) {
            reasons += "api_version=${entry.apiVersion} > поддерживаемого ${PluginRules.API_VERSION}"
            return EntryCheck(entry, CheckLevel.BLOCK, reasons)
        }
        val minApp = entry.minAppVersion
        if (!minApp.isNullOrBlank() && PluginRules.compareVersions(appVersion, minApp) < 0) {
            reasons += "нужна версия приложения $minApp"
            return EntryCheck(entry, CheckLevel.BLOCK, reasons)
        }

        if (entry.memoryRecommendedMb == null) reasons += "нет memory_recommended_mb, принято 32 МБ"
        if (entry.libraries.isEmpty() && entry.connectors.isEmpty()) {
            reasons += "нет libraries/connectors, принято пусто"
        }
        if (!entry.verified) reasons += "не проверен модератором"
        if (entry.screenshots.isEmpty()) reasons += "нет скриншотов"

        return EntryCheck(
            entry = entry,
            level = if (reasons.isEmpty()) CheckLevel.OK else CheckLevel.WARN,
            reasons = reasons
        )
    }

    /** Сверка манифеста с записью каталога (§5.1, шаг 7). */
    fun matchesCatalog(manifest: PluginManifest, entry: PluginCatalogEntry): Boolean {
        if (manifest.id != entry.id) return false
        if (manifest.version != entry.version) return false
        if (manifest.permissions.sorted() != entry.permissions.sorted()) return false
        if (manifest.runtime.libraries.sorted() != entry.libraries.sorted()) return false
        if (manifest.runtime.network.connectors.sorted() != entry.connectors.sorted()) return false
        val catalogMemory = entry.memoryRecommendedMb ?: PluginMemoryPolicy.DEFAULT_MB
        if (manifest.runtime.memory.recommendedMb != catalogMemory) return false
        return true
    }
}
