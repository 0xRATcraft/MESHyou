package ru.ratcraft.meshyou.plugin

/**
 * Лимиты исполнения и учёт падений плагинов (§12 ТЗ).
 *
 * Плагин, упавший [PluginRules.MAX_CONSECUTIVE_CRASHES] раз подряд, отключается
 * автоматически, чтобы не ломать интерфейс.
 */
object PluginSandbox {
    const val RENDER_TIMEOUT_MS = 50L
    const val EVENT_TIMEOUT_MS = 2_000L
    const val INIT_TIMEOUT_MS = 3_000L
    const val MEMORY_LIMIT_BYTES = 32L * 1024 * 1024

    /** Возвращает true, если плагин был отключён из-за серии падений. */
    fun recordCrash(pluginId: String): Boolean {
        val registry = PluginManager.loadRegistry()
        val plugin = registry.plugins.firstOrNull { it.id == pluginId } ?: return false
        val crashes = plugin.crashes + 1
        val shouldDisable = crashes >= PluginRules.MAX_CONSECUTIVE_CRASHES
        val updated = registry.plugins.map {
            if (it.id == pluginId) it.copy(crashes = crashes, enabled = !shouldDisable) else it
        }
        PluginManager.saveRegistry(PluginRegistry(updated))
        return shouldDisable
    }

    fun resetCrashes(pluginId: String) {
        val registry = PluginManager.loadRegistry()
        val updated = registry.plugins.map {
            if (it.id == pluginId) it.copy(crashes = 0) else it
        }
        PluginManager.saveRegistry(PluginRegistry(updated))
    }
}
