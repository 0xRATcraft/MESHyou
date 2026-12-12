package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.ratcraft.meshyou.data.remote.PluginCatalog
import ru.ratcraft.meshyou.data.remote.PluginCatalogEntry

class PluginCatalogValidatorTest {

    private val validSha = "a".repeat(64)

    private fun entry(
        id: String = "ru.test.plugin",
        name: String = "Test",
        version: String = "1.0.0",
        sha256: String = validSha,
        icon: String = "https://example.com/icon.png",
        downloadUrl: String = "https://example.com/plugin.myp",
        permissions: List<String> = listOf("storage"),
        memoryRecommendedMb: Int? = 32,
        memoryMinMb: Int? = 8,
        libraries: List<String> = emptyList(),
        connectors: List<String> = emptyList(),
        apiVersion: Int = 1,
        minAppVersion: String? = null
    ) = PluginCatalogEntry(
        id = id,
        name = name,
        version = version,
        icon = icon,
        downloadUrl = downloadUrl,
        sha256 = sha256,
        permissions = permissions,
        memoryRecommendedMb = memoryRecommendedMb,
        memoryMinMb = memoryMinMb,
        libraries = libraries,
        connectors = connectors,
        apiVersion = apiVersion,
        minAppVersion = minAppVersion,
        verified = true,
        screenshots = listOf("https://example.com/shot.png")
    )

    private fun check(vararg entries: PluginCatalogEntry) =
        PluginCatalogValidator.validate(PluginCatalog(plugins = entries.toList()), "2.10.8")

    @Test
    fun validEntryPasses() {
        val result = check(entry())
        assertEquals(1, result.visible.size)
        assertEquals(0, result.hidden)
    }

    @Test
    fun memoryAboveLimitIsHiddenButOthersStay() {
        val result = check(entry(id = "ru.test.heavy", memoryRecommendedMb = 2048), entry(id = "ru.test.ok"))
        assertEquals(1, result.hidden)
        assertEquals(listOf("ru.test.ok"), result.visible.map { it.entry.id })
    }

    @Test
    fun memoryBelowLibraryMinimumIsHidden() {
        // stats требует 2 МБ, значит минимум 10 МБ, а рекомендовано 8.
        val result = check(entry(memoryRecommendedMb = 8, libraries = listOf("stats")))
        assertEquals(1, result.hidden)
    }

    @Test
    fun unknownLibraryOrConnectorHidesEntry() {
        assertEquals(1, check(entry(libraries = listOf("mathjs"))).hidden)
        assertEquals(1, check(entry(connectors = listOf("custom.fetch"))).hidden)
    }

    @Test
    fun connectorWithoutPermissionHidesEntry() {
        val result = check(entry(connectors = listOf("weather.current"), permissions = listOf("storage")))
        assertEquals(1, result.hidden)
    }

    @Test
    fun forbiddenPermissionsAreHidden() {
        assertEquals(1, check(entry(permissions = listOf("network"))).hidden)
        assertEquals(1, check(entry(permissions = listOf("auth.tokens"))).hidden)
        assertEquals(1, check(entry(permissions = listOf("fs.read"))).hidden)
    }

    @Test
    fun nonHttpsOrBadShaIsHidden() {
        assertEquals(1, check(entry(icon = "http://example.com/icon.png")).hidden)
        assertEquals(1, check(entry(downloadUrl = "http://example.com/plugin.myp")).hidden)
        assertEquals(1, check(entry(sha256 = "abc")).hidden)
    }

    @Test
    fun newerApiOrAppVersionIsBlocked() {
        val api = check(entry(apiVersion = 2)).visible.single()
        assertEquals(CheckLevel.BLOCK, api.level)

        val app = check(entry(minAppVersion = "99.0.0")).visible.single()
        assertEquals(CheckLevel.BLOCK, app.level)
    }

    @Test
    fun duplicateIdIsHiddenAfterFirst() {
        val result = check(entry(), entry())
        assertEquals(1, result.hidden)
        assertEquals(1, result.visible.size)
    }

    @Test
    fun staticScannerBlocksForbiddenApi() {
        val fetch = PluginStaticScanner.scan(mapOf("main.js" to "fetch('https://x')"), emptyList())
        assertTrue(PluginStaticScanner.blocking(fetch).isNotEmpty())

        val eval = PluginStaticScanner.scan(mapOf("main.js" to "eval('1+1')"), emptyList())
        assertTrue(PluginStaticScanner.blocking(eval).isNotEmpty())
    }

    @Test
    fun openUrlMustBeDeclaredInLinks() {
        val undeclared = PluginStaticScanner.scan(
            mapOf("main.js" to """openUrl("https://evil.example")"""),
            links = emptyList()
        )
        assertTrue(PluginStaticScanner.blocking(undeclared).isNotEmpty())

        val dynamic = PluginStaticScanner.scan(
            mapOf("main.js" to "openUrl(someUrl)"),
            links = emptyList()
        )
        assertTrue(PluginStaticScanner.blocking(dynamic).isNotEmpty())

        val declared = PluginStaticScanner.scan(
            mapOf("main.js" to """openUrl("https://ok.example")"""),
            links = listOf("https://ok.example")
        )
        assertTrue(PluginStaticScanner.blocking(declared).isEmpty())
    }
}
