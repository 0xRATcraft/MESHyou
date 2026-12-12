package ru.ratcraft.meshyou.plugin

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PluginUiParserTest {

    private fun parse(raw: String) = PluginUiParser.parse(Json.parseToJsonElement(raw))

    @Test
    fun parsesCardWithTextAndButton() {
        val node = parse(
            """
            {"type":"card","title":"До экзамена","children":[
              {"type":"text","value":"5 дней","style":"title"},
              {"type":"button","label":"Открыть","action":{"type":"navigate","tab":"EXAMS"}}
            ]}
            """.trimIndent()
        )
        val card = node as PluginUiNode.Card
        assertEquals("До экзамена", card.title)
        assertEquals(2, card.children.size)
        assertEquals("5 дней", (card.children[0] as PluginUiNode.TextNode).value)
        assertEquals(
            PluginAction.Navigate("EXAMS"),
            (card.children[1] as PluginUiNode.Button).action
        )
    }

    @Test
    fun unknownTypeIsReportedNotThrown() {
        val node = parse("""{"type":"hologram","value":"x"}""")
        assertTrue(node is PluginUiNode.Unknown)
    }

    @Test
    fun invalidJsonStructureDoesNotCrash() {
        assertTrue(PluginUiParser.parse(null) is PluginUiNode.Unknown)
    }

    @Test
    fun deepNestingIsCapped() {
        val deep = buildString {
            append("""{"type":"column","children":[""")
            repeat(20) { append("""{"type":"column","children":[""") }
            append("""{"type":"text","value":"deep"}""")
            repeat(20) { append("]}") }
            append("]}")
        }
        val node = parse(deep)
        assertTrue(node is PluginUiNode.Column, "верхний узел должен разобраться")
        // Глубина ограничена, поэтому где-то внутри появится Unknown вместо текста.
        assertTrue(containsUnknown(node))
    }

    @Test
    fun openUrlActionRequiresHttps() {
        val ok = parse("""{"type":"button","label":"x","action":{"type":"openUrl","url":"https://ok.example"}}""")
        assertEquals(
            PluginAction.OpenUrl("https://ok.example"),
            (ok as PluginUiNode.Button).action
        )
        val bad = parse("""{"type":"button","label":"x","action":{"type":"openUrl","url":"http://evil"}}""")
        assertEquals(null, (bad as PluginUiNode.Button).action)
    }

    @Test
    fun progressIsClamped() {
        val node = parse("""{"type":"progress","value":5}""")
        assertEquals(1f, (node as PluginUiNode.Progress).value)
    }

    private fun containsUnknown(node: PluginUiNode): Boolean = when (node) {
        is PluginUiNode.Unknown -> true
        is PluginUiNode.Card -> node.children.any(::containsUnknown)
        is PluginUiNode.Row -> node.children.any(::containsUnknown)
        is PluginUiNode.Column -> node.children.any(::containsUnknown)
        is PluginUiNode.ListItem -> node.children.any(::containsUnknown)
        else -> false
    }
}
