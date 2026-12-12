package ru.ratcraft.meshyou.plugin

/** Результат вызова функции плагина. */
sealed interface PluginCallResult {
    /** JSON-строка, которую вернул плагин. */
    data class Success(val json: String) : PluginCallResult

    data class Failure(val message: String) : PluginCallResult

    /** Нативная библиотека QuickJS не подключена к этой сборке. */
    data object EngineUnavailable : PluginCallResult
}

/**
 * Изолированный движок плагина. Никаких ссылок на Kotlin/JVM-объекты:
 * на вход и выход идут только строки JSON.
 */
interface PluginEngine {
    fun eval(script: String, timeoutMs: Long): PluginCallResult

    fun call(functionName: String, argsJson: String, timeoutMs: Long): PluginCallResult

    fun dispose()
}

/**
 * Создаёт движок для плагина.
 *
 * Возвращает null, пока нативная библиотека QuickJS не подключена к сборке:
 * приложение в этом случае показывает понятное сообщение вместо падения, а
 * установка пакетов и каталог продолжают работать.
 */
expect fun createPluginEngine(
    pluginId: String,
    entryScript: String,
    memoryLimitBytes: Long
): PluginEngine?

/** Есть ли в сборке рабочий JS-движок. */
expect fun isPluginEngineAvailable(): Boolean
