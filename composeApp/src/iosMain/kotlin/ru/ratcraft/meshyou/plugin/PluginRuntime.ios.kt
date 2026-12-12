package ru.ratcraft.meshyou.plugin

/**
 * Статическая библиотека QuickJS для iOS пока не подключена (нужен cinterop
 * и сборка на macOS). Возвращаем null, чтобы UI показал понятное сообщение.
 */
actual fun createPluginEngine(
    pluginId: String,
    entryScript: String,
    memoryLimitBytes: Long
): PluginEngine? = null

actual fun isPluginEngineAvailable(): Boolean = false
