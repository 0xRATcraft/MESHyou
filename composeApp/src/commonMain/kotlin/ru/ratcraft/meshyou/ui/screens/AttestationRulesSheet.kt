package ru.ratcraft.meshyou.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.data.model.AttestationRule
import ru.ratcraft.meshyou.data.model.AttestationRulesDefaults
import ru.ratcraft.meshyou.ui.components.PlatformModalBottomSheet
import ru.ratcraft.meshyou.ui.theme.PillShape

/**
 * Шторка настройки «сколько оценок нужно для аттестации» по числу уроков в неделю.
 * Пользователь правит диапазоны уроков и требуемое число оценок.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttestationRulesSheet(
    initialRules: List<AttestationRule>,
    onDismiss: () -> Unit,
    onSave: (List<AttestationRule>) -> Unit,
    onReset: () -> Unit
) {
    val rows = remember(initialRules) {
        mutableStateListOf<RuleRow>().apply {
            initialRules.forEach { add(RuleRow.from(it)) }
        }
    }

    PlatformModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Оценок для аттестации",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Укажите, сколько оценок нужно иметь за модуль при определённом числе уроков в неделю. " +
                    "Например: 1 урок — 3 оценки, 3 урока — 5 оценок.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rows.forEachIndexed { index, row ->
                RuleRowEditor(
                    row = row,
                    onChange = { updated -> rows[index] = updated },
                    onRemove = { rows.removeAt(index) }
                )
            }

            FilledTonalButton(
                onClick = { rows.add(RuleRow.empty()) },
                shape = PillShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.width(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Добавить диапазон")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSave(rows.mapNotNull { it.toRule() }) },
                    shape = PillShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Сохранить", maxLines = 1) }
                OutlinedButton(onClick = onDismiss, shape = PillShape, modifier = Modifier.weight(1f)) {
                    Text("Отмена", maxLines = 1)
                }
            }
            TextButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                Text("Сбросить к значениям по умолчанию")
            }
        }
    }
}

@Composable
private fun RuleRowEditor(
    row: RuleRow,
    onChange: (RuleRow) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = row.minLessons,
            onValueChange = { onChange(row.copy(minLessons = it.filter { c -> c.isDigit() }.take(2))) },
            label = { Text("От", maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = row.maxLessons,
            onValueChange = { onChange(row.copy(maxLessons = it.filter { c -> c.isDigit() }.take(2))) },
            label = { Text("До", maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = row.requiredMarks,
            onValueChange = { onChange(row.copy(requiredMarks = it.filter { c -> c.isDigit() }.take(2))) },
            label = { Text("Оценок", maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Delete, contentDescription = "Удалить диапазон")
        }
    }
}

internal data class RuleRow(
    val minLessons: String,
    val maxLessons: String,
    val requiredMarks: String
) {
    fun toRule(): AttestationRule? {
        val min = minLessons.toIntOrNull() ?: return null
        val marks = requiredMarks.toIntOrNull() ?: return null
        if (min <= 0 || marks <= 0) return null
        val max = maxLessons.toIntOrNull()?.takeIf { it >= min } ?: min
        return AttestationRule(
            minLessonsPerWeek = min,
            maxLessonsPerWeek = max,
            requiredMarks = marks
        )
    }

    companion object {
        fun empty() = RuleRow("", "", "")

        fun from(rule: AttestationRule) = RuleRow(
            minLessons = rule.minLessonsPerWeek.toString(),
            maxLessons = if (rule.maxLessonsPerWeek > 30) "" else rule.maxLessonsPerWeek.toString(),
            requiredMarks = rule.requiredMarks.toString()
        )

        fun default() = AttestationRulesDefaults.DEFAULT.map { from(it) }
    }
}
