package ru.ratcraft.meshyou.plugin

/** Встроенная библиотека из вайтлиста: доступна плагину как `mesh.lib.<id>`. */
data class BuiltinLibrary(val id: String, val minMemoryMb: Int)

/**
 * Вайтлист встроенных библиотек (§7.5). Библиотеки не скачиваются вместе с
 * плагином: плагин объявляет только ID, хост подставляет реализацию.
 */
object PluginLibraries {

    val ALL: List<BuiltinLibrary> = listOf(
        BuiltinLibrary("math", 1),
        BuiltinLibrary("stats", 2),
        BuiltinLibrary("datetime", 1),
        BuiltinLibrary("collections", 1),
        BuiltinLibrary("text", 1),
        BuiltinLibrary("csv", 2),
        BuiltinLibrary("decimal", 3),
        BuiltinLibrary("units", 1),
        BuiltinLibrary("color", 1),
        BuiltinLibrary("uuid", 1),
        BuiltinLibrary("hash", 1),
        BuiltinLibrary("template", 1),
        BuiltinLibrary("encoding", 1)
    )

    private val byId = ALL.associateBy { it.id }

    fun get(id: String): BuiltinLibrary? = byId[id]

    fun exists(id: String): Boolean = byId.containsKey(id)

    /** Сумма минимальной памяти для списка библиотек; null — если есть неизвестная. */
    fun totalMinMemoryMb(ids: List<String>): Int? {
        var total = 0
        for (id in ids) {
            val library = byId[id] ?: return null
            total += library.minMemoryMb
        }
        return total
    }

    fun unknown(ids: List<String>): List<String> = ids.filterNot { byId.containsKey(it) }
}
