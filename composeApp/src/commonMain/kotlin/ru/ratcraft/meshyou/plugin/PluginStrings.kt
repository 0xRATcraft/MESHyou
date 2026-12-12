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

    fun load(
        registry: PluginRegistry = PluginManager.loadRegistry(),
        locale: String? = null
    ): Overrides {
        // Дашборд перерисовывает виджеты по refreshMs, поэтому файлы надписей
        // читаются только при смене состава плагинов, версии или языка.
        val key = buildString {
            append(locale.orEmpty())
            registry.plugins.filter { it.enabled }.forEach { plugin ->
                append('|').append(plugin.id).append(':').append(plugin.version)
            }
        }
        if (cacheKey == key) cacheValue?.let { return it }

        val collected = linkedMapOf<String, String>()
        var modifiedBy: String? = null

        registry.plugins.filter { it.enabled }.forEach { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@forEach
            val baseDir = PluginLayout.installedVersionDir(plugin.id, plugin.version)
            localeFiles(manifest, locale).forEach { relative ->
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
        val result = Overrides(collected, modifiedBy)
        cacheKey = key
        cacheValue = result
        return result
    }

    private var cacheKey: String? = null
    private var cacheValue: Overrides? = null

    /** Языки, объявленные установленными плагинами: код → название. */
    fun availableLocales(
        registry: PluginRegistry = PluginManager.loadRegistry()
    ): List<Pair<String, String>> {
        val result = linkedMapOf<String, String>()
        registry.plugins.filter { it.enabled }.forEach { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@forEach
            manifest.contributes.locales.forEach { locale ->
                if (locale.code.isNotBlank() && locale.file.isNotBlank() && !result.containsKey(locale.code)) {
                    result[locale.code] = locale.name.ifBlank { locale.code }
                }
            }
        }
        return result.map { it.key to it.value }
    }

    /**
     * Файлы надписей с учётом языка: сначала локализованный файл, затем общие,
     * чтобы общие могли переопределить локальные. Неизвестный язык — только общие.
     */
    fun localeFiles(manifest: PluginManifest, locale: String?): List<String> {
        val localized = manifest.contributes.locales
            .filter { locale != null && matchesLocale(it.code, locale) && it.file.isNotBlank() }
            .map { it.file }
        return (localized + manifest.contributes.strings.files).distinct()
    }

    private fun matchesLocale(code: String, wanted: String): Boolean {
        val left = code.trim().lowercase().replace('_', '-')
        val right = wanted.trim().lowercase().replace('_', '-')
        if (left.isEmpty() || right.isEmpty()) return false
        return left == right || left.startsWith("$right-") || right.startsWith("$left-")
    }

    /**
     * Подставляет надписи плагина в текст виджета: `{{key}}` заменяется на
     * значение, а строка, целиком совпадающая с ключом, — на его значение.
     * Неизвестные ключи остаются как есть, чтобы виджет не терял текст.
     */
    fun resolve(text: String, values: Map<String, String>): String {
        if (values.isEmpty() || text.isEmpty()) return text
        values[text]?.let { return it }
        if (!text.contains("{{")) return text
        var result = text
        values.forEach { (key, value) ->
            result = result.replace("{{$key}}", value)
        }
        return result
    }
}
