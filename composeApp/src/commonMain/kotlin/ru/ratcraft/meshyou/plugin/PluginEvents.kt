package ru.ratcraft.meshyou.plugin

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Сигнал «реестр плагинов изменился».
 *
 * Дашборд и вкладка «Плагины» держат закэшированные списки виджетов и формул;
 * после установки, удаления или переключения плагина они должны пересобрать
 * данные, не требуя перезапуска приложения.
 */
object PluginEvents {

    private val _revision = MutableStateFlow(0L)

    /** Растёт при каждом изменении реестра; годится как ключ для `remember`. */
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun bump() {
        _revision.value += 1
    }
}
