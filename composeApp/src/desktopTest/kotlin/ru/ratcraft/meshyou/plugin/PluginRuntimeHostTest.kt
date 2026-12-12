package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PluginRuntimeHostTest {

    @Test
    fun engineIsNotLinkedYetInThisBuild() {
        // Пока нативная библиотека не подключена, движок должен отсутствовать,
        // а не бросать исключение.
        assertNull(createPluginEngine("ru.test.plugin", "exports.render = () => null;", 32L * 1024 * 1024))
        assertTrue(!isPluginEngineAvailable())
    }

    @Test
    fun missingPluginReturnsFailureInsteadOfCrash() {
        val result = PluginRuntimeHost.call(
            pluginId = "ru.test.missing",
            function = "render",
            argsJson = "{}",
            timeoutMs = PluginSandbox.RENDER_TIMEOUT_MS
        )
        assertTrue(result is PluginCallResult.Failure, "отсутствующий плагин не должен ронять приложение")
    }

    @Test
    fun widgetCallIsAlsoGraceful() {
        val result = PluginRuntimeHost.callWidget("ru.test.missing", "widget")
        assertEquals(PluginCallResult.Failure::class, result::class)
    }
}
