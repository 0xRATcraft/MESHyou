package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/**
 * Значения формы настроек плагина из `contributes.settings`.
 * Хранятся в `plugins/data/<id>/settings.json`, отдельно от storage плагина.
 */
object PluginSettingsStore {

    private val serializer = MapSerializer(String.serializer(), String.serializer())
    private const val MAX_BYTES = 32 * 1024

    private fun filePath(pluginId: String): String =
        joinPath(PluginLayout.dataDir(pluginId), "settings.json")

    fun load(pluginId: String): Map<String, String> {
        val raw = fsReadText(filePath(pluginId)) ?: return emptyMap()
        return runCatching {
            PluginRules.PluginJson.decodeFromString(serializer, raw)
        }.getOrDefault(emptyMap())
    }

    fun save(pluginId: String, values: Map<String, String>): Boolean {
        val filtered = values.filterKeys { PluginRules.isValidId(pluginId) && it.isNotBlank() }
        val raw = PluginRules.PluginJson.encodeToString(serializer, filtered)
        if (raw.encodeToByteArray().size > MAX_BYTES) return false
        return fsWriteText(filePath(pluginId), raw)
    }

    fun value(pluginId: String, key: String, fallback: String = ""): String =
        load(pluginId)[key] ?: fallback
}
