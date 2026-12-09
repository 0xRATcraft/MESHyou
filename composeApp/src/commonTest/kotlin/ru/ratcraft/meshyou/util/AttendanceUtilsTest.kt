package ru.ratcraft.meshyou.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.ratcraft.meshyou.data.model.SchoolVisitRecord

class AttendanceUtilsTest {

    private fun visit(date: String, timeIn: String, timeOut: String) = SchoolVisitRecord(
        rawDate = date,
        timeIn = timeIn,
        timeOut = timeOut
    )

    @Test
    fun keepsEveryVisitOfTheSameDayInApiOrder() {
        val date = "2026-12-01"
        val morning = visit(date, "08:10", "12:30")
        val evening = visit(date, "13:05", "17:40")

        val grouped = groupVisitsByDate(listOf(morning, evening))

        assertEquals(listOf(morning, evening), grouped[date])
    }

    @Test
    fun groupsVisitsFromDifferentDaysSeparately() {
        val first = visit("2026-12-01", "08:00", "12:00")
        val second = visit("2026-11-30", "09:00", "15:00")
        val third = visit("2026-12-01", "13:00", "18:00")

        val grouped = groupVisitsByDate(listOf(first, second, third))

        assertEquals(listOf(first, third), grouped["2026-12-01"])
        assertEquals(listOf(second), grouped["2026-11-30"])
    }

    @Test
    fun ignoresVisitsWithoutARawDate() {
        val grouped = groupVisitsByDate(
            listOf(
                visit("", "08:00", "12:00"),
                visit("2026-12-01", "13:00", "18:00")
            )
        )

        assertEquals(setOf("2026-12-01"), grouped.keys)
    }

    @Test
    fun emptyInputProducesEmptyMap() {
        assertTrue(groupVisitsByDate(emptyList()).isEmpty())
    }
}
