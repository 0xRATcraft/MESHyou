package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/** Узел декларативного UI плагина (§8.1). */
sealed interface PluginUiNode {
    data class Card(val title: String?, val children: List<PluginUiNode>) : PluginUiNode
    data class Row(val children: List<PluginUiNode>) : PluginUiNode
    data class Column(val children: List<PluginUiNode>) : PluginUiNode
    data class TextNode(val value: String, val style: String) : PluginUiNode
    data class IconNode(val name: String) : PluginUiNode
    data class Progress(val value: Float) : PluginUiNode
    data class ListItem(val children: List<PluginUiNode>) : PluginUiNode
    data class Button(val label: String, val action: PluginAction?) : PluginUiNode
    data class Spacer(val heightDp: Int) : PluginUiNode
    data class Chart(val values: List<Float>) : PluginUiNode
    data class Unknown(val type: String) : PluginUiNode
}

/** Действие кнопки виджета. */
sealed interface PluginAction {
    data class Navigate(val tab: String) : PluginAction
    data class OpenUrl(val url: String) : PluginAction
    data object Refresh : PluginAction
    data class Command(val id: String) : PluginAction
}

/**
 * Разбор и валидация JSON-дерева виджета.
 *
 * Лимиты: глубина ≤ 8, узлов ≤ 200, текст ≤ 500 символов, chart/list ≤ 50 элементов.
 * Цвета и размеры задаёт хост — плагин их не передаёт.
 */
object PluginUiParser {

    const val MAX_DEPTH = 8
    const val MAX_NODES = 200
    private const val MAX_TEXT = 500
    private const val MAX_LIST = 50

    private val ALLOWED_STYLES = setOf("title", "body", "caption", "label")

    fun parse(tree: JsonElement?): PluginUiNode {
        var budget = MAX_NODES
        return parseNode(tree, depth = 0, budget = { budget }) { budget-- }
    }

    private fun parseNode(
        element: JsonElement?,
        depth: Int,
        budget: () -> Int,
        consume: () -> Unit
    ): PluginUiNode {
        if (depth > MAX_DEPTH || budget() <= 0) return PluginUiNode.Unknown("limit")
        val obj = element as? JsonObject ?: return PluginUiNode.Unknown("invalid")
        consume()

        val type = obj.string("type")?.lowercase() ?: return PluginUiNode.Unknown("no-type")
        return when (type) {
            "card" -> PluginUiNode.Card(
                title = obj.string("title")?.take(MAX_TEXT),
                children = children(obj, depth, budget, consume)
            )
            "row" -> PluginUiNode.Row(children(obj, depth, budget, consume))
            "column" -> PluginUiNode.Column(children(obj, depth, budget, consume))
            "text" -> PluginUiNode.TextNode(
                value = (obj.string("value") ?: "").take(MAX_TEXT),
                style = obj.string("style")?.takeIf { it in ALLOWED_STYLES } ?: "body"
            )
            "icon" -> PluginUiNode.IconNode(obj.string("name")?.take(64) ?: "info")
            "progress" -> PluginUiNode.Progress(
                (obj.double("value") ?: 0.0).toFloat().coerceIn(0f, 1f)
            )
            "list" -> PluginUiNode.Column(children(obj, depth, budget, consume).take(MAX_LIST))
            "button" -> PluginUiNode.Button(
                label = (obj.string("label") ?: "").take(80),
                action = parseAction(obj["action"])
            )
            "space" -> PluginUiNode.Spacer((obj.double("height") ?: 8.0).toInt().coerceIn(0, 48))
            "sparkline", "barChart" -> PluginUiNode.Chart(
                values = (obj["values"] as? JsonArray).orEmpty()
                    .mapNotNull { (it as? JsonPrimitive)?.content?.toFloatOrNull() }
                    .take(MAX_LIST)
            )
            else -> PluginUiNode.Unknown(type)
        }
    }

    private fun children(
        obj: JsonObject,
        depth: Int,
        budget: () -> Int,
        consume: () -> Unit
    ): List<PluginUiNode> =
        (obj["children"] as? JsonArray).orEmpty()
            .map { parseNode(it, depth + 1, budget, consume) }

    private fun parseAction(element: JsonElement?): PluginAction? {
        val obj = element as? JsonObject ?: return null
        return when (obj.string("type")?.lowercase()) {
            "navigate" -> obj.string("tab")?.let { PluginAction.Navigate(it.take(32)) }
            "openurl", "open_url" -> obj.string("url")?.takeIf { it.startsWith("https://") }
                ?.let { PluginAction.OpenUrl(it) }
            "refresh" -> PluginAction.Refresh
            "command" -> obj.string("id")?.let { PluginAction.Command(it.take(64)) }
            else -> null
        }
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.content?.toDoubleOrNull()
}
