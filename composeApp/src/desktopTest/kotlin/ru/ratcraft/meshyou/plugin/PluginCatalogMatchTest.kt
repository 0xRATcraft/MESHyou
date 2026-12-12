package ru.ratcraft.meshyou.plugin

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.ratcraft.meshyou.data.remote.PluginCatalogEntry

class PluginCatalogMatchTest {

    private fun manifest(
        id: String = "ru.test.plugin",
        version: String = "1.0.0",
        permissions: List<String> = listOf("storage"),
        libraries: List<String> = emptyList(),
        connectors: List<String> = emptyList(),
        memoryMb: Int = 32
    ) = PluginManifest(
        id = id,
        name = "Test",
        version = version,
        permissions = permissions,
        runtime = PluginRuntimeDecl(
            memory = PluginMemoryDecl(recommendedMb = memoryMb, minMb = 8),
            libraries = libraries,
            network = PluginNetworkDecl(connectors = connectors)
        )
    )

    private fun entry(
        id: String = "ru.test.plugin",
        version: String = "1.0.0",
        permissions: List<String> = listOf("storage"),
        libraries: List<String> = emptyList(),
        connectors: List<String> = emptyList(),
        memoryRecommendedMb: Int? = 32
    ) = PluginCatalogEntry(
        id = id,
        name = "Test",
        version = version,
        downloadUrl = "https://example.com/plugin.myp",
        icon = "https://example.com/icon.png",
        sha256 = "a".repeat(64),
        permissions = permissions,
        libraries = libraries,
        connectors = connectors,
        memoryRecommendedMb = memoryRecommendedMb
    )

    @Test
    fun identicalManifestAndEntryMatch() {
        assertTrue(PluginCatalogValidator.matchesCatalog(manifest(), entry()))
    }

    @Test
    fun permissionOrderDoesNotMatter() {
        assertTrue(
            PluginCatalogValidator.matchesCatalog(
                manifest(permissions = listOf("storage", "ui.dashboard")),
                entry(permissions = listOf("ui.dashboard", "storage"))
            )
        )
    }

    @Test
    fun idOrVersionMismatchBlocks() {
        assertFalse(PluginCatalogValidator.matchesCatalog(manifest(id = "ru.other"), entry()))
        assertFalse(PluginCatalogValidator.matchesCatalog(manifest(version = "1.0.1"), entry()))
    }

    @Test
    fun extraPermissionInManifestBlocks() {
        assertFalse(
            PluginCatalogValidator.matchesCatalog(
                manifest(permissions = listOf("storage", "data.marks.read")),
                entry(permissions = listOf("storage"))
            )
        )
    }

    @Test
    fun libraryOrConnectorMismatchBlocks() {
        assertFalse(
            PluginCatalogValidator.matchesCatalog(
                manifest(libraries = listOf("math")),
                entry(libraries = emptyList())
            )
        )
        assertFalse(
            PluginCatalogValidator.matchesCatalog(
                manifest(connectors = listOf("weather.current"), permissions = listOf("net.weather")),
                entry(connectors = listOf("quote.daily"), permissions = listOf("net.weather"))
            )
        )
    }

    @Test
    fun memoryMismatchBlocksAndMissingValueMeansDefault() {
        assertFalse(
            PluginCatalogValidator.matchesCatalog(
                manifest(memoryMb = 64),
                entry(memoryRecommendedMb = 32)
            )
        )
        assertTrue(
            PluginCatalogValidator.matchesCatalog(
                manifest(memoryMb = PluginMemoryPolicy.DEFAULT_MB),
                entry(memoryRecommendedMb = null)
            )
        )
    }
}
