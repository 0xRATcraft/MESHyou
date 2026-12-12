package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Мост между экраном оценок и формулой плагина (§8.2 ТЗ).
 *
 * Вход — снимок оценок (`value` + `weight`), выход — `{ "average": number|null }`.
 * Здесь только чистые функции: сам вызов делает [PluginRuntimeHost].
 */
object PluginMarkFormulas {

    data class Mark(val value: Int, val weight: Double)

    /** Снимок оценок в том виде, который ждёт `exports.evaluate`. */
    fun inputJson(marks: List<Mark>): String =
        buildString {
            append("""{"marks":[""")
            marks.forEachIndexed { index, mark ->
                if (index > 0) append(',')
                append('{')
                append("\"value\":").append(mark.value).append(',')
                append("\"weight\":").append(mark.weight)
                append('}')
            }
            append("]}")
        }

    /**
     * Среднее из ответа плагина. Движок оборачивает результат в
     * `{"ok":true,"value":{…}}`, но плагин может вернуть и сразу `{ "average": … }`.
     */
    fun parseAverage(json: String): Double? {
        val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
        if (root["ok"]?.jsonPrimitive?.booleanOrNull == false) return null
        val payload = (root["value"] as? JsonObject) ?: root
        return payload["average"]?.jsonPrimitive?.doubleOrNull
    }
}
