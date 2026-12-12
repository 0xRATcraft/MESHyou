package ru.ratcraft.meshyou.plugin

/** Виджет, объявленный установленным плагином. */
data class PluginWidgetEntry(
    val pluginId: String,
    val pluginName: String,
    val widgetId: String,
    val title: String,
    val size: String,
    val refreshMs: Long,
    /** Право `ui.dashboard`: без него виджет нельзя ставить на дашборд. */
    val dashboardAllowed: Boolean = true
)

/**
 * Сводный реестр точек расширения установленных и включённых плагинов.
 * Используется редактором дашборда и страницей «Плагины».
 */
object PluginRegistries {

    /** Формула оценки, объявленная плагином (§10 ТЗ). */
    data class PluginFormulaEntry(
        val pluginId: String,
        val pluginName: String,
        val formulaId: String,
        val title: String
    )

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
                    refreshMs = widget.refreshMs,
                    dashboardAllowed = "ui.dashboard" in manifest.permissions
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

    /** Команды из `contributes.commands`: (плагин, название, id команды). */
    fun commands(
        registry: PluginRegistry = PluginManager.loadRegistry()
    ): List<Triple<String, String, String>> =
        registry.plugins.filter { it.enabled }.flatMap { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@flatMap emptyList()
            manifest.contributes.commands.map { command ->
                Triple(plugin.id, plugin.name, command)
            }
        }

    /** Формулы расчёта оценок, которые может применить калькулятор. */
    fun formulas(
        registry: PluginRegistry = PluginManager.loadRegistry()
    ): List<PluginFormulaEntry> =
        registry.plugins.filter { it.enabled }.flatMap { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@flatMap emptyList()
            manifest.contributes.markFormulas.map { formula ->
                PluginFormulaEntry(
                    pluginId = plugin.id,
                    pluginName = plugin.name,
                    formulaId = formula.id,
                    title = formula.title.ifBlank { formula.id }
                )
            }
        }

    /** Плагины, которые переопределяют надписи. */
    fun stringOverrides(registry: PluginRegistry = PluginManager.loadRegistry()): List<String> =
        registry.plugins.filter { it.enabled }.mapNotNull { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@mapNotNull null
            if (manifest.contributes.strings.files.isEmpty()) null else plugin.name
        }
}
