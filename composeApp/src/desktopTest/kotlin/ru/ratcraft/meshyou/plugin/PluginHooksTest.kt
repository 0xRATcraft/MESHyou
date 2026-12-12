package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals

class PluginHooksTest {

    private val items = listOf(
        HomeworkHookItem("a", "Алгебра", "2026-01-10", false),
        HomeworkHookItem("b", "Биология", "2026-01-11", false),
        HomeworkHookItem("c", "Химия", "2026-01-12", true)
    )

    @Test
    fun applyOrderSortsByIds() {
        val ordered = PluginHooks.applyOrder(items, listOf("c", "a", "b")) { it.id }
        assertEquals(listOf("c", "a", "b"), ordered.map { it.id })
    }

    @Test
    fun applyOrderKeepsUnknownAtEnd() {
        val ordered = PluginHooks.applyOrder(items, listOf("b")) { it.id }
        assertEquals("b", ordered.first().id)
        assertEquals(listOf("a", "c"), ordered.drop(1).map { it.id })
    }

    @Test
    fun emptyOrderLeavesItemsUntouched() {
        val ordered = PluginHooks.applyOrder(items, emptyList()) { it.id }
        assertEquals(items.map { it.id }, ordered.map { it.id })
    }

    @Test
    fun noPluginsMeansNoOrder() {
        assertEquals(
            emptyList(),
            PluginHooks.homeworkOrder(items, PluginRegistry())
        )
    }
}
