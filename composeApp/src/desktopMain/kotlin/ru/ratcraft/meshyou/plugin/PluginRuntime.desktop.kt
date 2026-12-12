package ru.ratcraft.meshyou.plugin

/**
 * Нативная библиотека QuickJS в desktop-сборку пока не подключена.
 * Возвращаем null, чтобы UI показал понятное сообщение вместо падения.
 */
actual fun createPluginEngine(
    pluginId: String,
    entryScript: String,
    memoryLimitBytes: Long
): PluginEngine? = null

actual fun isPluginEngineAvailable(): Boolean = false
