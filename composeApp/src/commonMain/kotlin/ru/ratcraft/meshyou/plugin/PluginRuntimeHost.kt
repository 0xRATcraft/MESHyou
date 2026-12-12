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

    private data class Cached(val fingerprint: String, val loaded: Loaded)

    // Контекст живёт, пока не изменились версия, память или включённость плагина:
    // повторный рендер виджета не пересоздаёт движок. Гонка двух потоков приводит
    // лишь к лишнему созданию контекста, данные плагина при этом не теряются.
    private val cache = mutableMapOf<String, Cached>()

    fun load(pluginId: String): Loaded? {
        val registry = PluginManager.loadRegistry()
        val plugin = registry.plugins.firstOrNull { it.id == pluginId } ?: return null
        if (!plugin.enabled) return null
        val manifest = PluginManager.installedManifest(plugin) ?: return null
        val fingerprint = fingerprints(plugin)
        cache[pluginId]?.let { cached ->
            if (cached.fingerprint == fingerprint) return cached.loaded
            dispose(pluginId)
        }
        val baseDir = PluginLayout.installedVersionDir(plugin.id, plugin.version)
        val script = fsReadText(joinPath(baseDir, manifest.entry)) ?: return null
        val engine = createPluginEngine(
            pluginId = plugin.id,
            entryScript = script,
            memoryLimitBytes = PluginMemoryPolicy.toBytes(plugin.memoryLimitMb)
        )
        val loaded = Loaded(plugin, manifest, script, engine)
        cache[pluginId] = Cached(fingerprint, loaded)
        return loaded
    }

    /** Версия, память и включённость: при их смене контекст пересоздаётся. */
    private fun fingerprints(plugin: InstalledPlugin): String =
        "${plugin.id}|${plugin.version}|${plugin.memoryLimitMb}|${plugin.enabled}"

    /** Настройки из формы плагина: JS читает их через `mesh.settings`. */
    private fun settingsJson(pluginId: String): String {
        val stored = PluginSettingsStore.load(pluginId)
        // Пока пользователь не сохранил форму, действуют значения по умолчанию
        // из манифеста — иначе плагин получил бы пустой объект.
        val defaults = PluginManager.loadRegistry()
            .plugins.firstOrNull { it.id == pluginId }
            ?.let { PluginManager.installedManifest(it) }
            ?.contributes?.settings?.fields
            ?.mapNotNull { field -> field.default?.let { field.key to it } }
            ?.toMap()
            .orEmpty()
        val merged = defaults + stored
        if (merged.isEmpty()) return "{}"
        return merged.entries.joinToString(",", prefix = "{", postfix = "}") { (key, value) ->
            "\"${escape(key)}\":\"${escape(value)}\""
        }
    }

    private fun escape(text: String): String =
        text.replace("\\", "\\\\").replace("\"", "\\\"")

    fun callWidget(pluginId: String, widgetId: String): PluginCallResult =
        call(
            pluginId,
            "render",
            """{"widgetId":"$widgetId","settings":${settingsJson(pluginId)}}""",
            PluginSandbox.RENDER_TIMEOUT_MS
        )

    fun evaluateFormula(pluginId: String, formulaId: String, inputJson: String): PluginCallResult =
        call(
            pluginId,
            "evaluate",
            """{"formulaId":"$formulaId","settings":${settingsJson(pluginId)},"input":$inputJson}""",
            PluginSandbox.EVENT_TIMEOUT_MS
        )

    fun callBehavior(pluginId: String, hookId: String, inputJson: String): PluginCallResult =
        call(
            pluginId,
            "behavior",
            """{"hookId":"$hookId","settings":${settingsJson(pluginId)},"input":$inputJson}""",
            PluginSandbox.EVENT_TIMEOUT_MS
        )

    /** Команда из `contributes.commands` (§8.3 ТЗ): `onCommand(id, args)`. */
    fun callCommand(pluginId: String, commandId: String): PluginCallResult =
        call(
            pluginId,
            "onCommand",
            """{"id":"${escape(commandId)}","settings":${settingsJson(pluginId)}}""",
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
                // Счётчик считает сбои подряд: успешный вызов обнуляет серию.
                if (loaded.plugin.crashes > 0) PluginSandbox.resetCrashes(pluginId)
                result
            }
        } catch (e: Exception) {
            PluginSandbox.recordCrash(pluginId)
            PluginCallResult.Failure(e.message ?: "Ошибка плагина")
        }
    }

    fun dispose(pluginId: String) {
        val cached = cache.remove(pluginId) ?: return
        runCatching { cached.loaded.engine?.dispose() }
    }
}
