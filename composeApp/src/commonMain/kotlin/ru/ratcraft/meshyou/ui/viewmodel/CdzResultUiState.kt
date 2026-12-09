package ru.ratcraft.meshyou.ui.viewmodel

import ru.ratcraft.meshyou.data.repository.CdzAttemptInfoView
import ru.ratcraft.meshyou.data.repository.CdzResultTaskView

data class CdzResultUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val title: String = "Результат ЦДЗ",
    val url: String? = null,
    val info: CdzAttemptInfoView? = null,
    val tasks: List<CdzResultTaskView> = emptyList(),
    val error: String? = null
)
