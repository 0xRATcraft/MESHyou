package ru.ratcraft.meshyou.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ru.ratcraft.meshyou.data.model.LessonScheduleItem
import ru.ratcraft.meshyou.data.model.SchoolVisitRecord
import ru.ratcraft.meshyou.data.remote.AttendanceLessonItemDTO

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

    private fun lesson(
        id: String,
        subject: String,
        startTime: String,
        subjectId: Long = 10L
    ) = LessonScheduleItem(
        id = id,
        subject = subject,
        subjectId = subjectId,
        startTime = startTime,
        endTime = "09:15"
    )

    @Test
    fun absenceOnLastOfTwoIdenticalSubjectsDoesNotDuplicateToFirstLesson() {
        val first = lesson(id = "1001", subject = "Математика", startTime = "08:30")
        val second = lesson(id = "1002", subject = "Математика", startTime = "13:00")
        val dayLessons = listOf(first, second)
        val missed = listOf(
            AttendanceLessonItemDTO(
                scheduleItemId = 1002L,
                subjectName = "Математика",
                beginTime = "13:00"
            )
        )

        assertNull(matchMissedLessonForScheduleItem(first, missed, dayLessons))
        assertEquals(missed.first(), matchMissedLessonForScheduleItem(second, missed, dayLessons))
    }

    @Test
    fun matchesByBeginTimeWithSecondsWhenScheduleItemIdIsAbsent() {
        val first = lesson(id = "ev_1", subject = "Русский язык", startTime = "08:30")
        val second = lesson(id = "ev_2", subject = "Русский язык", startTime = "12:15")
        val dayLessons = listOf(first, second)
        val missed = listOf(
            AttendanceLessonItemDTO(
                scheduleItemId = null,
                subjectName = "Русский язык",
                beginTime = "12:15:00"
            )
        )

        assertNull(matchMissedLessonForScheduleItem(first, missed, dayLessons))
        assertEquals(missed.first(), matchMissedLessonForScheduleItem(second, missed, dayLessons))
    }

    @Test
    fun subjectOnlyFallbackDoesNotMatchWhenSubjectAppearsTwiceOnSameDay() {
        val first = lesson(id = "1001", subject = "Физика", startTime = "09:25")
        val second = lesson(id = "1002", subject = "Физика", startTime = "10:25")
        val dayLessons = listOf(first, second)
        val missed = listOf(
            AttendanceLessonItemDTO(
                scheduleItemId = null,
                subjectName = "Физика",
                beginTime = null
            )
        )

        assertNull(matchMissedLessonForScheduleItem(first, missed, dayLessons))
        assertNull(matchMissedLessonForScheduleItem(second, missed, dayLessons))
    }

    @Test
    fun subjectOnlyFallbackMatchesWhenSubjectAppearsOnceOnSameDay() {
        val onlyLesson = lesson(id = "1001", subject = "История", startTime = "11:20")
        val dayLessons = listOf(onlyLesson)
        val missed = listOf(
            AttendanceLessonItemDTO(
                scheduleItemId = null,
                subjectName = "История",
                beginTime = null
            )
        )

        assertEquals(missed.first(), matchMissedLessonForScheduleItem(onlyLesson, missed, dayLessons))
    }
}
