package ru.ratcraft.meshyou.plugin

/**
 * Загрузка плагина и вызовы его функций с учётом лимитов песочницы.
 *
 * Пока нативная библиотека QuickJS не подключена, [createPluginEngine] вернёт
 * null, и все вызовы аккуратно завершатся [PluginCallResult.EngineUnavailable] —
 * приложение продолжает работать, а не падает.
 */
object PluginRuntimeHost {

    data class Loaded(
        val plugin: InstalledPlugin,
        val manifest: PluginManifest,
        val entryScript: String,
        val engine: PluginEngine?
    )

    fun load(pluginId: String): Loaded? {
        val registry = PluginManager.loadRegistry()
        val plugin = registry.plugins.firstOrNull { it.id == pluginId } ?: return null
        if (!plugin.enabled) return null
        val manifest = PluginManager.installedManifest(plugin) ?: return null
        val baseDir = PluginLayout.installedVersionDir(plugin.id, plugin.version)
        val script = fsReadText(joinPath(baseDir, manifest.entry)) ?: return null
        val engine = createPluginEngine(
            pluginId = plugin.id,
            entryScript = script,
            memoryLimitBytes = PluginMemoryPolicy.toBytes(plugin.memoryLimitMb)
        )
        return Loaded(plugin, manifest, script, engine)
    }

    fun callWidget(pluginId: String, widgetId: String): PluginCallResult =
        call(pluginId, "render", """{"widgetId":"$widgetId"}""", PluginSandbox.RENDER_TIMEOUT_MS)

    fun evaluateFormula(pluginId: String, formulaId: String, inputJson: String): PluginCallResult =
        call(
            pluginId,
            "evaluate",
            """{"formulaId":"$formulaId","input":$inputJson}""",
            PluginSandbox.EVENT_TIMEOUT_MS
        )

    fun callBehavior(pluginId: String, hookId: String, inputJson: String): PluginCallResult =
        call(
            pluginId,
            "behavior",
            """{"hookId":"$hookId","input":$inputJson}""",
            PluginSandbox.EVENT_TIMEOUT_MS
        )

    fun call(pluginId: String, function: String, argsJson: String, timeoutMs: Long): PluginCallResult {
        val loaded = load(pluginId) ?: return PluginCallResult.Failure("Плагин не найден или отключён")
        val engine = loaded.engine ?: return PluginCallResult.EngineUnavailable
        return try {
            val result = engine.call(function, argsJson, timeoutMs)
            if (result is PluginCallResult.Failure) {
                val disabled = PluginSandbox.recordCrash(pluginId)
                if (disabled) {
                    PluginCallResult.Failure(
                        "Плагин отключён после ${PluginRules.MAX_CONSECUTIVE_CRASHES} ошибок: ${result.message}"
                    )
                } else {
                    result
                }
            } else {
                result
            }
        } catch (e: Exception) {
            PluginSandbox.recordCrash(pluginId)
            PluginCallResult.Failure(e.message ?: "Ошибка плагина")
        }
    }

    fun dispose(pluginId: String) {
        // Движок создаётся на каждый вызов; явное освобождение — следующий шаг после
        // подключения нативного QuickJS (кэш контекстов на плагин).
    }
}
