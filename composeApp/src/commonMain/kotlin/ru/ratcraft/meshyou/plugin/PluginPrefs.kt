package ru.ratcraft.meshyou.plugin

/**
 * Небольшие настройки системы плагинов, не привязанные к конкретному плагину.
 * Хранятся рядом с реестром (`plugins/prefs/…`), а не в настройках сессии,
 * чтобы пережить выход из аккаунта вместе с установленными пакетами.
 */
object PluginPrefs {

    private const val PREFS_DIR = "prefs"
    private const val LOCALE_FILE = "strings_locale.txt"

    private fun localePath(): String =
        joinPath(joinPath(PluginLayout.root(), PREFS_DIR), LOCALE_FILE)

    /** Выбранный язык надписей плагинов; null — общие файлы (`strings`). */
    fun stringsLocale(): String? = fsReadText(localePath())?.trim()?.takeIf { it.isNotBlank() }

    fun setStringsLocale(locale: String?): Boolean {
        val path = localePath()
        if (locale.isNullOrBlank()) {
            val removed = fsDelete(path)
            PluginEvents.bump()
            return removed || true
        }
        fsEnsureDir(joinPath(PluginLayout.root(), PREFS_DIR))
        val saved = fsWriteText(path, locale.trim())
        if (saved) PluginEvents.bump()
        return saved
    }
}
