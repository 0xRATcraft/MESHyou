package ru.ratcraft.meshyou.plugin

/**
 * Desktop-движок плагинов на QuickJS.
 *
 * Работает, если рядом с приложением или в `java.library.path` лежит
 * `libquickjs_jni` для текущей ОС; в противном случае создание движка
 * возвращает null, а UI честно показывает, что движок не подключён.
 */
actual fun createPluginEngine(
    pluginId: String,
    entryScript: String,
    memoryLimitBytes: Long
): PluginEngine? {
    if (!QuickJsDesktopBridge.isLoaded) return null
    val handle = runCatching { QuickJsDesktopBridge.nativeCreate(entryScript, memoryLimitBytes) }
        .getOrDefault(0L)
    if (handle == 0L) return null

    return object : PluginEngine {
        private var disposed = false

        override fun eval(script: String, timeoutMs: Long): PluginCallResult {
            if (disposed) return PluginCallResult.Failure("Движок уже освобождён")
            val raw = runCatching { QuickJsDesktopBridge.nativeEval(handle, script, timeoutMs) }
                .getOrElse { return PluginCallResult.Failure(it.message ?: "Ошибка движка") }
            return decodeDesktop(raw)
        }

        override fun call(functionName: String, argsJson: String, timeoutMs: Long): PluginCallResult {
            if (disposed) return PluginCallResult.Failure("Движок уже освобождён")
            val raw = runCatching {
                QuickJsDesktopBridge.nativeCall(handle, functionName, argsJson, timeoutMs)
            }.getOrElse { return PluginCallResult.Failure(it.message ?: "Ошибка движка") }
            return decodeDesktop(raw)
        }

        override fun dispose() {
            if (disposed) return
            disposed = true
            runCatching { QuickJsDesktopBridge.nativeFree(handle) }
        }
    }
}

actual fun isPluginEngineAvailable(): Boolean = QuickJsDesktopBridge.isLoaded

private fun decodeDesktop(raw: String): PluginCallResult {
    if (raw.startsWith("E:")) return PluginCallResult.Failure(raw.removePrefix("E:"))
    return PluginCallResult.Success(raw)
}
