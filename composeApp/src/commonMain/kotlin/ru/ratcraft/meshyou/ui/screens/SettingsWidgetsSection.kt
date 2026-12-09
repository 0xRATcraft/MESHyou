package ru.ratcraft.meshyou.ui.screens

import androidx.compose.foundation.lazy.LazyListScope
import ru.ratcraft.meshyou.data.local.SessionManager

/**
 * Секция «Виджеты рабочего стола» в настройках.
 *
 * Виджеты рабочего стола — Android-only (Glance / AppWidgetProvider),
 * поэтому реальный список элементов добавляется только в androidMain,
 * а на desktop/iOS секция показывает пояснение.
 */
expect fun LazyListScope.widgetsSettingsSection(sessionManager: SessionManager)
