package ru.ratcraft.meshyou.util

import ru.ratcraft.meshyou.data.model.MarkItem

/** Keeps a subject's mark history in reverse chronological order without promoting point marks. */
object MarkHistoryOrdering {
    fun newestFirst(marks: List<MarkItem>): List<MarkItem> = marks.sortedWith(
        compareByDescending<MarkItem> { markDateTime(it) }
            .thenByDescending { it.id.toLongOrNull() ?: 0L }
            .thenByDescending { it.id }
    )

    private fun markDateTime(mark: MarkItem): String =
        mark.createdAt?.takeIf(String::isNotBlank) ?: mark.date
}
