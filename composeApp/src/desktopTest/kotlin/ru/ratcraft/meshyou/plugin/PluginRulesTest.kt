package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PluginRulesTest {

    @Test
    fun idsAreReverseDomain() {
        assertTrue(PluginRules.isValidId("ru.ratcraft.exam-countdown"))
        assertFalse(PluginRules.isValidId("Bad Id"))
        assertFalse(PluginRules.isValidId("nodot"))
    }

    @Test
    fun versionsAreSemver() {
        assertTrue(PluginRules.isSemver("1.0.0"))
        assertTrue(PluginRules.isSemver("2.1.3-beta.1"))
        assertFalse(PluginRules.isSemver("1.0"))
        assertFalse(PluginRules.isSemver("v1.0.0"))
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(PluginRules.compareVersions("2.0.0", "1.9.9") > 0)
        assertTrue(PluginRules.compareVersions("1.0.10", "1.0.9") > 0)
        assertEquals(0, PluginRules.compareVersions("1.2.3", "1.2.3"))
    }

    @Test
    fun forbiddenStringKeysAreBlocked() {
        assertTrue(PluginRules.isForbiddenStringKey("auth.login"))
        assertTrue(PluginRules.isForbiddenStringKey("action.delete"))
        assertFalse(PluginRules.isForbiddenStringKey("widget.title"))
    }

    @Test
    fun memoryDefaultsToThirtyTwo() {
        val limits = PluginMemoryPolicy.limits(recommendedMb = null, minMb = null, libraries = emptyList())
            .getOrThrow()
        assertEquals(PluginMemoryPolicy.DEFAULT_MB, limits.recommendedMb)
        assertEquals(PluginMemoryPolicy.BASE_MB, limits.effectiveMinMb)
    }

    @Test
    fun librariesRaiseTheMinimum() {
        val limits = PluginMemoryPolicy.limits(
            recommendedMb = 64,
            minMb = null,
            libraries = listOf("decimal", "stats")
        ).getOrThrow()
        assertEquals(PluginMemoryPolicy.BASE_MB + 3 + 2, limits.effectiveMinMb)
        assertFalse(limits.isBelowRecommendation(64))
    }

    @Test
    fun recommendedBelowLibraryMinimumIsRejected() {
        val result = PluginMemoryPolicy.limits(
            recommendedMb = 8,
            minMb = null,
            libraries = listOf("decimal")
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun minimumAboveRecommendedIsRejected() {
        val result = PluginMemoryPolicy.limits(recommendedMb = 16, minMb = 32, libraries = emptyList())
        assertTrue(result.isFailure)
    }

    @Test
    fun unknownMemoryValuesAreClampedToTheRange() {
        val limits = PluginMemoryPolicy.limits(recommendedMb = 64, minMb = 16, libraries = emptyList())
            .getOrThrow()
        assertEquals(16, limits.sanitize(2))
        assertEquals(PluginMemoryPolicy.MAX_MB, limits.sanitize(4096))
        assertEquals(0L + PluginMemoryPolicy.MAX_MB * 1024L * 1024L, PluginMemoryPolicy.toBytes(2048))
    }

    @Test
    fun unknownLibrariesAndConnectorsAreReported() {
        assertEquals(listOf("nope"), PluginLibraries.unknown(listOf("math", "nope")))
        assertEquals(listOf("nope"), PluginConnectors.unknown(listOf("weather.current", "nope")))
    }

    @Test
    fun connectorsRequireTheirPermission() {
        val missing = PluginConnectors.missingPermissions(
            connectors = listOf("weather.current", "quote.daily"),
            permissions = listOf("net.weather")
        )
        assertEquals(listOf("quote.daily"), missing)

        val satisfied = PluginConnectors.missingPermissions(
            connectors = listOf("weather.current"),
            permissions = listOf("net.weather")
        )
        assertTrue(satisfied.isEmpty())
    }
}
