package ru.ratcraft.meshyou.plugin

import java.io.File
import java.util.zip.ZipFile

actual fun inspectPluginArchive(path: String): List<PluginArchiveEntry> = runCatching {
    ZipFile(File(path)).use { zip ->
        zip.entries().asSequence()
            .map { PluginArchiveEntry(it.name, it.isDirectory, it.size) }
            .toList()
    }
}.getOrDefault(emptyList())

actual fun readPluginArchiveText(path: String, entryName: String): String? = runCatching {
    ZipFile(File(path)).use { zip ->
        val entry = zip.getEntry(entryName)
        if (entry == null || entry.isDirectory) {
            null
        } else {
            zip.getInputStream(entry).bufferedReader().use { reader -> reader.readText() }
        }
    }
}.getOrNull()

actual fun extractPluginArchive(path: String, destinationDir: String): Boolean = runCatching {
    val dest = File(destinationDir)
    dest.mkdirs()
    ZipFile(File(path)).use { zip ->
        for (entry in zip.entries()) {
            if (!PluginRules.isSafeRelativePath(entry.name)) continue
            if (!entry.isDirectory && PluginRules.isForbiddenArchiveEntry(entry.name)) continue
            val outFile = File(dest, entry.name)
            if (entry.isDirectory) {
                outFile.mkdirs()
                continue
            }
            outFile.parentFile?.mkdirs()
            zip.getInputStream(entry).use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
    true
}.getOrDefault(false)
