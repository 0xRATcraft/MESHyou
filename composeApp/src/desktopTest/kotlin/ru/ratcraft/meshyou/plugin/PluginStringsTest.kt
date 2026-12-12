package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

class PluginStringsTest {

    private val values = mapOf(
        "widget.title" to "Скоро экзамен",
        "widget.hint" to "Осталось дней"
    )

    @Test
    fun replacesPlaceholder() {
        assertEquals(
            "Скоро экзамен",
            PluginStrings.resolve("{{widget.title}}", values)
        )
    }

    @Test
    fun replacesWholeKey() {
        assertEquals("Осталось дней", PluginStrings.resolve("widget.hint", values))
    }

    @Test
    fun replacesInsideSentence() {
        assertEquals(
            "До экзамена: Скоро экзамен",
            PluginStrings.resolve("До экзамена: {{widget.title}}", values)
        )
    }

    @Test
    fun unknownKeyStaysAsIs() {
        assertEquals("{{widget.unknown}}", PluginStrings.resolve("{{widget.unknown}}", values))
    }

    @Test
    fun emptyValuesLeaveTextUntouched() {
        assertEquals("{{widget.title}}", PluginStrings.resolve("{{widget.title}}", emptyMap()))
    }
}
