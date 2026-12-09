package ru.ratcraft.meshyou.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.data.local.SessionManager

actual fun LazyListScope.widgetsSettingsSection(sessionManager: SessionManager) {
    item {
        Text(
            text = "Виджеты рабочего стола доступны только на Android",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
        )
    }
}
