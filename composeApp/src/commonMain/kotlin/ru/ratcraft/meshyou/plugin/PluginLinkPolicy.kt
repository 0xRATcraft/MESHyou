package ru.ratcraft.meshyou.plugin

/**
 * Разрешённые действия виджета (§8.1 ТЗ).
 *
 * Открывать ссылку из виджета можно только если плагин объявил её в
 * `runtime.links` и это HTTPS — тот же контракт, что проверяет статический
 * сканер при установке.
 */
object PluginLinkPolicy {

    fun allows(pluginId: String, url: String): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        val links = PluginManager.loadRegistry()
            .plugins
            .firstOrNull { it.id == pluginId }
            ?.let { PluginManager.installedManifest(it) }
            ?.runtime?.links
            .orEmpty()
        return links.any { declared -> declared.isNotBlank() && url.startsWith(declared, ignoreCase = true) }
    }
}
