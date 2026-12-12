package ru.ratcraft.meshyou.plugin

/**
 * Android-движок плагинов на встроенном QuickJS.
 *
 * Лимит памяти и таймаут вызова задаются на стороне нативного контекста:
 * `JS_SetMemoryLimit` и interrupt-handler с дедлайном.
 */
actual fun createPluginEngine(
    pluginId: String,
    entryScript: String,
    memoryLimitBytes: Long
): PluginEngine? {
    if (!QuickJsBridge.isLoaded) return null
    val handle = runCatching { QuickJsBridge.nativeCreate(entryScript, memoryLimitBytes) }
        .getOrDefault(0L)
    if (handle == 0L) return null

    return object : PluginEngine {
        private var disposed = false

        override fun eval(script: String, timeoutMs: Long): PluginCallResult {
            if (disposed) return PluginCallResult.Failure("Движок уже освобождён")
            val raw = runCatching { QuickJsBridge.nativeEval(handle, script, timeoutMs) }
                .getOrElse { return PluginCallResult.Failure(it.message ?: "Ошибка движка") }
            return decode(raw)
        }

        override fun call(functionName: String, argsJson: String, timeoutMs: Long): PluginCallResult {
            if (disposed) return PluginCallResult.Failure("Движок уже освобождён")
            val raw = runCatching { QuickJsBridge.nativeCall(handle, functionName, argsJson, timeoutMs) }
                .getOrElse { return PluginCallResult.Failure(it.message ?: "Ошибка движка") }
            return decode(raw)
        }

        override fun dispose() {
            if (disposed) return
            disposed = true
            runCatching { QuickJsBridge.nativeFree(handle) }
        }
    }
}

actual fun isPluginEngineAvailable(): Boolean = QuickJsBridge.isLoaded

private fun decode(raw: String): PluginCallResult {
    if (raw.startsWith("E:")) return PluginCallResult.Failure(raw.removePrefix("E:"))
    return PluginCallResult.Success(raw)
}
