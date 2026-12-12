package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Переопределения надписей из установленных плагинов (§8.4 ТЗ).
 *
 * Ключи с префиксами `auth.`, `security.`, `permission.`, `legal.` и подписи
 * опасных действий игнорируются — такие файлы не могут испортить интерфейс.
 */
object PluginStrings {

    data class Overrides(
        val values: Map<String, String> = emptyMap(),
        val modifiedBy: String? = null
    )

    fun load(registry: PluginRegistry = PluginManager.loadRegistry()): Overrides {
        val collected = linkedMapOf<String, String>()
        var modifiedBy: String? = null

        registry.plugins.filter { it.enabled }.forEach { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@forEach
            val baseDir = PluginLayout.installedVersionDir(plugin.id, plugin.version)
            manifest.contributes.strings.files.forEach { relative ->
                if (!PluginRules.isSafeRelativePath(relative)) return@forEach
                val raw = fsReadText(joinPath(baseDir, relative)) ?: return@forEach
                val parsed = runCatching {
                    PluginRules.PluginJson.parseToJsonElement(raw).jsonObject
                }.getOrNull() ?: return@forEach
                parsed.forEach { (key, value) ->
                    if (PluginRules.isForbiddenStringKey(key)) return@forEach
                    val text = (value as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@forEach
                    if (text.isBlank()) return@forEach
                    collected[key] = text
                    if (modifiedBy == null) modifiedBy = plugin.name
                }
            }
        }
        return Overrides(collected, modifiedBy)
    }
}
