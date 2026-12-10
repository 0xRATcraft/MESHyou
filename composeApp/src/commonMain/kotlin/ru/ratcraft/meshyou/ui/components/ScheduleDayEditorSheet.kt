package ru.ratcraft.meshyou.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.data.model.LessonScheduleItem
import ru.ratcraft.meshyou.ui.theme.PillShape

/**
 * Шторка редактирования расписания одного дня.
 *
 * Правка применяется к выбранному дню недели на [applyWeeks] недель вперёд
 * (шаг 7 дней), остальные дни недели не затрагиваются.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDayEditorSheet(
    date: String,
    dateLabel: String,
    initialLessons: List<LessonScheduleItem>,
    onDismiss: () -> Unit,
    onSave: (lessons: List<LessonScheduleItem>, applyWeeks: Int) -> Unit,
    onClearOverride: () -> Unit = {}
) {
    val editable = remember(date) {
        mutableStateListOf<EditableLesson>().apply {
            initialLessons.forEach { add(EditableLesson.from(it)) }
        }
    }
    var applyWeeks by remember { mutableStateOf(1) }
    var weeksText by remember { mutableStateOf("1") }

    PlatformModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Расписание: $dateLabel",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Измените уроки на этот день и выберите, на сколько недель вперёд применить те же уроки.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            editable.forEachIndexed { index, lesson ->
                LessonEditRow(
                    index = index,
                    lesson = lesson,
                    onChange = { updated -> editable[index] = updated },
                    onRemove = { editable.removeAt(index) }
                )
            }

            FilledTonalButton(
                onClick = { editable.add(EditableLesson.empty()) },
                shape = PillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.width(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Добавить урок")
            }

            Text(
                text = "Применить на недель вперёд",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 4, 8, 16).forEach { weeks ->
                    val selected = applyWeeks == weeks
                    if (selected) {
                        Button(onClick = { applyWeeks = weeks; weeksText = weeks.toString() }, shape = PillShape) {
                            Text("$weeks")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { applyWeeks = weeks; weeksText = weeks.toString() },
                            shape = PillShape
                        ) { Text("$weeks") }
                    }
                }
            }
            OutlinedTextField(
                value = weeksText,
                onValueChange = { raw ->
                    weeksText = raw.filter { it.isDigit() }.take(2)
                    weeksText.toIntOrNull()?.let { applyWeeks = it.coerceIn(1, 52) }
                },
                label = { Text("Своё число недель (1–52)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val lessons = editable
                            .filter { it.subject.isNotBlank() }
                            .mapIndexed { idx, e -> e.toLesson(date, idx + 1) }
                        onSave(lessons, applyWeeks)
                    },
                    shape = PillShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Сохранить", maxLines = 1)
                }
                OutlinedButton(onClick = onDismiss, shape = PillShape, modifier = Modifier.weight(1f)) {
                    Text("Отмена", maxLines = 1)
                }
            }
            TextButton(
                onClick = {
                    onClearOverride()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить правку этого дня")
            }
        }
    }
}

@Composable
private fun LessonEditRow(
    index: Int,
    lesson: EditableLesson,
    onChange: (EditableLesson) -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Урок ${index + 1}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = "Удалить урок")
            }
        }
        OutlinedTextField(
            value = lesson.subject,
            onValueChange = { onChange(lesson.copy(subject = it)) },
            label = { Text("Предмет") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = lesson.startTime,
                onValueChange = { onChange(lesson.copy(startTime = it.take(5))) },
                label = { Text("Начало") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lesson.endTime,
                onValueChange = { onChange(lesson.copy(endTime = it.take(5))) },
                label = { Text("Конец") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = lesson.room,
                onValueChange = { onChange(lesson.copy(room = it)) },
                label = { Text("Кабинет") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lesson.teacherName,
                onValueChange = { onChange(lesson.copy(teacherName = it)) },
                label = { Text("Учитель") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

internal data class EditableLesson(
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val teacherName: String
) {
    fun toLesson(date: String, number: Int): LessonScheduleItem = LessonScheduleItem(
        id = "local_${date}_$number",
        subject = subject.trim(),
        date = date,
        lessonNumber = number,
        startTime = startTime.trim(),
        endTime = endTime.trim(),
        room = room.trim(),
        teacherName = teacherName.trim()
    )

    companion object {
        fun empty() = EditableLesson("", "", "", "", "")

        fun from(item: LessonScheduleItem) = EditableLesson(
            subject = item.subject,
            startTime = item.startTime,
            endTime = item.endTime,
            room = item.room,
            teacherName = item.teacherName
        )
    }
}
