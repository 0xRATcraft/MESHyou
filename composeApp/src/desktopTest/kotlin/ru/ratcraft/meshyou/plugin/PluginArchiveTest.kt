package ru.ratcraft.meshyou.plugin

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PluginArchiveTest {

    private fun createArchive(dir: File): File {
        val archive = File(dir, "test.myp")
        ZipOutputStream(archive.outputStream()).use { zip ->
            val manifest = """{"id":"ru.test.plugin","name":"Test","version":"1.0.0","apiVersion":1,"entry":"main.js","permissions":["storage"]}"""
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("main.js"))
            zip.write("exports.render = () => ({ type: 'text', value: 'ok' });".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("locales/ru.json"))
            zip.write("""{"tab.dashboard":"Главная"}""".toByteArray())
            zip.closeEntry()
        }
        return archive
    }

    @Test
    fun readsAndExtractsPackage() {
        val dir = File(System.getProperty("java.io.tmpdir"), "meshyou-plugin-test-${System.nanoTime()}")
        dir.mkdirs()
        try {
            val archive = createArchive(dir)
            val entries = inspectPluginArchive(archive.path)
            assertEquals(3, entries.size, "должны прочитаться все записи")
            assertNull(validatePluginArchive(entries), "архив должен быть валидным")

            val text = readPluginArchiveText(archive.path, "manifest.json")
            assertNotNull(text)
            assertTrue(text.contains("ru.test.plugin"))

            val dest = File(dir, "installed")
            assertTrue(extractPluginArchive(archive.path, dest.path), "распаковка должна удаться")
            val manifestFile = File(dest, "manifest.json")
            assertTrue(manifestFile.isFile, "manifest.json должен появиться на диске")
            assertTrue(File(dest, "locales/ru.json").isFile, "вложенные каталоги должны создаваться")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsTraversalAndBinaries() {
        val traversal = listOf(
            PluginArchiveEntry("manifest.json", false, 10),
            PluginArchiveEntry("../evil.js", false, 10)
        )
        assertNotNull(validatePluginArchive(traversal), "path traversal должен отклоняться")

        val binary = listOf(
            PluginArchiveEntry("manifest.json", false, 10),
            PluginArchiveEntry("lib/native.so", false, 10)
        )
        assertNotNull(validatePluginArchive(binary), "нативные библиотеки должны отклоняться")

        val noManifest = listOf(PluginArchiveEntry("main.js", false, 10))
        assertNotNull(validatePluginArchive(noManifest), "архив без манифеста должен отклоняться")
    }
}
