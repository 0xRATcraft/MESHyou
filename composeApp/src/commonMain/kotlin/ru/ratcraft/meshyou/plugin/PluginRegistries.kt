package ru.ratcraft.meshyou.plugin

/** Виджет, объявленный установленным плагином. */
data class PluginWidgetEntry(
    val pluginId: String,
    val pluginName: String,
    val widgetId: String,
    val title: String,
    val size: String,
    val refreshMs: Long
)

/**
 * Сводный реестр точек расширения установленных и включённых плагинов.
 * Используется редактором дашборда и страницей «Плагины».
 */
object PluginRegistries {

    fun widgets(registry: PluginRegistry = PluginManager.loadRegistry()): List<PluginWidgetEntry> =
        registry.plugins.filter { it.enabled }.flatMap { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@flatMap emptyList()
            manifest.contributes.widgets.map { widget ->
                PluginWidgetEntry(
                    pluginId = plugin.id,
                    pluginName = plugin.name,
                    widgetId = widget.id,
                    title = widget.title.ifBlank { plugin.name },
                    size = widget.size,
                    refreshMs = widget.refreshMs
                )
            }
        }

    fun hooks(registry: PluginRegistry = PluginManager.loadRegistry()): List<Triple<String, String, String>> =
        registry.plugins.filter { it.enabled }.flatMap { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@flatMap emptyList()
            manifest.contributes.behaviors.map { behavior ->
                Triple(plugin.id, behavior.id, behavior.hook)
            }
        }

    /** Плагины, которые переопределяют надписи. */
    fun stringOverrides(registry: PluginRegistry = PluginManager.loadRegistry()): List<String> =
        registry.plugins.filter { it.enabled }.mapNotNull { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@mapNotNull null
            if (manifest.contributes.strings.files.isEmpty()) null else plugin.name
        }
}
