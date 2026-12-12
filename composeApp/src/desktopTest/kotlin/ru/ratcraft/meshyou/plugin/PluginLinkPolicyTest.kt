package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertFalse

class PluginLinkPolicyTest {

    @Test
    fun nonHttpsUrlIsNeverAllowed() {
        assertFalse(PluginLinkPolicy.allows("ru.unknown.plugin", "http://example.com"))
        assertFalse(PluginLinkPolicy.allows("ru.unknown.plugin", "javascript:alert(1)"))
    }

    @Test
    fun pluginWithoutManifestAllowsNothing() {
        assertFalse(PluginLinkPolicy.allows("ru.missing.plugin", "https://example.com/page"))
    }
}
