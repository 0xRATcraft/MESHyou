package ru.ratcraft.meshyou.plugin

/**
 * Распаковка ZIP на iOS пока не реализована: платформа не даёт встроенного
 * архиватора, нужен сторонний модуль. Установка из каталога на iOS вернёт
 * понятную ошибку вместо падения.
 */
actual fun inspectPluginArchive(path: String): List<PluginArchiveEntry> = emptyList()

actual fun readPluginArchiveText(path: String, entryName: String): String? = null

actual fun extractPluginArchive(path: String, destinationDir: String): Boolean = false
