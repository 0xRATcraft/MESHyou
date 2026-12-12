package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PluginMarkFormulasTest {

    @Test
    fun inputCarriesValuesAndWeights() {
        val json = PluginMarkFormulas.inputJson(
            listOf(
                PluginMarkFormulas.Mark(5, 2.0),
                PluginMarkFormulas.Mark(3, 1.0)
            )
        )
        assertEquals("""{"marks":[{"value":5,"weight":2.0},{"value":3,"weight":1.0}]}""", json)
    }

    @Test
    fun emptyListIsValidInput() {
        assertEquals("""{"marks":[]}""", PluginMarkFormulas.inputJson(emptyList()))
    }

    @Test
    fun averageComesFromWrappedEngineReply() {
        assertEquals(
            4.5,
            PluginMarkFormulas.parseAverage("""{"ok":true,"value":{"average":4.5}}""")
        )
    }

    @Test
    fun averageComesFromPlainReply() {
        assertEquals(3.75, PluginMarkFormulas.parseAverage("""{"average":3.75}"""))
    }

    @Test
    fun nullAverageMeansNoData() {
        assertNull(PluginMarkFormulas.parseAverage("""{"ok":true,"value":{"average":null}}"""))
    }

    @Test
    fun errorReplyHasNoAverage() {
        assertNull(PluginMarkFormulas.parseAverage("""{"ok":false,"error":"boom"}"""))
        assertNull(PluginMarkFormulas.parseAverage("не json"))
    }
}
