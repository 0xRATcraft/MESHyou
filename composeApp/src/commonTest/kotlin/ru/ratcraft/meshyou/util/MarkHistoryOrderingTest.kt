package ru.ratcraft.meshyou.util

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.ratcraft.meshyou.data.model.MarkItem

class MarkHistoryOrderingTest {
    @Test
    fun newestMarksAppearBeforeOlderMarksRegardlessOfMarkType() {
        val oldPoint = MarkItem(
            id = "1",
            value = 0,
            rawValue = ".",
            isPoint = true,
            date = "2026-09-12",
            createdAt = "2026-09-12T10:00:00Z"
        )
        val latestRegularMark = MarkItem(
            id = "3",
            value = 4,
            rawValue = "4",
            date = "2026-12-08",
            createdAt = "2026-12-08T10:00:00Z"
        )
        val recentPoint = MarkItem(
            id = "2",
            value = 0,
            rawValue = ".",
            isPoint = true,
            date = "2026-12-09",
            createdAt = "2026-12-09T10:00:00Z"
        )

        assertEquals(
            listOf(recentPoint, latestRegularMark, oldPoint),
            MarkHistoryOrdering.newestFirst(listOf(oldPoint, latestRegularMark, recentPoint))
        )
    }

    @Test
    fun createdAtIsPreferredAndTiesUseMarkId() {
        val oldDateWithNewCreation = MarkItem(
            id = "4",
            value = 5,
            date = "2026-09-10",
            createdAt = "2026-12-10T09:00:00Z"
        )
        val sameTimestampHigherId = MarkItem(
            id = "9",
            value = 4,
            date = "2026-12-10",
            createdAt = "2026-12-10T09:00:00Z"
        )

        assertEquals(
            listOf(sameTimestampHigherId, oldDateWithNewCreation),
            MarkHistoryOrdering.newestFirst(listOf(oldDateWithNewCreation, sameTimestampHigherId))
        )
    }

    @Test
    fun missingCreationTimeFallsBackToMarkDate() {
        val older = MarkItem(id = "1", date = "2026-10-01")
        val newer = MarkItem(id = "2", date = "2026-11-01")

        assertEquals(listOf(newer, older), MarkHistoryOrdering.newestFirst(listOf(older, newer)))
    }
}
