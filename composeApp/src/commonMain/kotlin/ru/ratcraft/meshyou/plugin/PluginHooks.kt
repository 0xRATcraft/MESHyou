package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Элемент снимка ДЗ, который видит хук `homework.priority`. */
data class HomeworkHookItem(
    val id: String,
    val subject: String,
    val dueDate: String,
    val isDone: Boolean,
    val weight: Double = 1.0
)

/**
 * Исполнение поведенческих хуков (§8.3).
 *
 * Хук получает только снимок и может вернуть новый порядок; сервер не
 * затрагивается. Если движок недоступен или плагин упал, порядок остаётся
 * исходным — ошибка не ломает список.
 */
object PluginHooks {

    const val HOMEWORK_PRIORITY = "homework.priority"

    /** Порядок id, предложенный включёнными плагинами (пусто — без изменений). */
    fun homeworkOrder(
        items: List<HomeworkHookItem>,
        registry: PluginRegistry = PluginManager.loadRegistry()
    ): List<String> {
        if (items.isEmpty()) return emptyList()
        val hooked = registry.plugins.filter { it.enabled }.filter { plugin ->
            val manifest = PluginManager.installedManifest(plugin) ?: return@filter false
            manifest.contributes.behaviors.any { it.hook == HOMEWORK_PRIORITY }
        }
        if (hooked.isEmpty()) return emptyList()

        var current = items.map { it.id }
        for (plugin in hooked) {
            val input = buildInput(items, current)
            val result = PluginRuntimeHost.callBehavior(plugin.id, HOMEWORK_PRIORITY, input)
            if (result is PluginCallResult.Success) {
                val proposed = runCatching { parseOrder(result.json) }.getOrDefault(emptyList())
                if (proposed.isNotEmpty()) {
                    current = reorder(current, proposed)
                }
            }
        }
        return current
    }

    /** Применяет порядок к элементам; неизвестные id остаются в конце. */
    fun <T> applyOrder(items: List<T>, order: List<String>, idOf: (T) -> String): List<T> {
        if (order.isEmpty()) return items
        val rank = order.withIndex().associate { it.value to it.index }
        return items.sortedBy { rank[idOf(it)] ?: Int.MAX_VALUE }
    }

    private fun reorder(current: List<String>, proposed: List<String>): List<String> {
        val known = proposed.filter { it in current }.distinct()
        val rest = current.filterNot { it in known }
        return known + rest
    }

    private fun buildInput(items: List<HomeworkHookItem>, order: List<String>): String =
        buildString {
            append("""{"items":[""")
            items.forEachIndexed { index, item ->
                if (index > 0) append(',')
                append('{')
                append("\"id\":\"").append(escape(item.id)).append("\",")
                append("\"subject\":\"").append(escape(item.subject)).append("\",")
                append("\"dueDate\":\"").append(escape(item.dueDate)).append("\",")
                append("\"isDone\":").append(item.isDone).append(',')
                append("\"weight\":").append(item.weight)
                append('}')
            }
            append("]}")
        }

    private fun parseOrder(json: String): List<String> {
        val root = Json.parseToJsonElement(json)
        val array = when {
            root is kotlinx.serialization.json.JsonArray -> root
            else -> root.jsonObject["order"]?.jsonArray ?: return emptyList()
        }
        return array.mapNotNull { element ->
            runCatching { element.jsonPrimitive.content }.getOrNull()
        }
    }

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}
