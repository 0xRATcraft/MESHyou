package ru.ratcraft.meshyou.data.model

import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlin.random.Random

private fun generateRandomUuid(): String {
    val bytes = Random.nextBytes(16)
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x40).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    val hexChars = "0123456789abcdef"
    return buildString(36) {
        for (i in bytes.indices) {
            if (i == 4 || i == 6 || i == 8 || i == 10) append('-')
            val v = bytes[i].toInt() and 0xFF
            append(hexChars[v ushr 4])
            append(hexChars[v and 0x0F])
        }
    }
}

@Serializable
enum class LessonNoteType {
    REMINDER,   // Заметка с напоминанием на конкретную дату
    PERMANENT,  // Перманентная заметка, привязанная к предмету
    COMBINED    // Перманентная + напоминание
}

@Serializable
enum class ReminderUnit(val shortLabel: String) {
    MINUTES("мин"),
    HOURS("ч"),
    DAYS("дн")
}

@Serializable
data class LessonNoteItem(
    val id: String = generateRandomUuid(),
    val subject: String = "",
    val subjectKey: String = normalizeSubjectKey(subject),
    val targetDate: String? = null,
    val lessonStartTime: String? = null,
    val text: String = "",
    val type: LessonNoteType = LessonNoteType.REMINDER,
    val reminderOffsetAmount: Int = 1,
    val reminderOffsetUnit: ReminderUnit = ReminderUnit.HOURS,
    val remindEveryOccurrence: Boolean = true,
    val customTriggerAtMillis: Long? = null,
    val createdAt: Long = Clock.System.now().toEpochMilliseconds()
) {
    companion object {
        fun normalizeSubjectKey(subject: String): String {
            return subject.trim().lowercase()
        }
    }
}

@Serializable
data class CustomClubItem(
    val id: String = generateRandomUuid(),
    val title: String = "",
    val daysOfWeek: Set<Int> = emptySet(), // ISO 1 = ПН .. 7 = ВС
    val startTime: String = "16:50",
    val endTime: String = "18:20",
    val room: String = "",
    val teacher: String = "",
    val isEnabled: Boolean = true
)
