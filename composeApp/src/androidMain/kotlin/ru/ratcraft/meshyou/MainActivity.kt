package ru.ratcraft.meshyou

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.ratcraft.meshyou.data.local.SessionManager
import ru.ratcraft.meshyou.ui.widgets.WidgetExtras
import ru.ratcraft.meshyou.ui.widgets.WidgetUpdateManager
import ru.ratcraft.meshyou.util.MarksNotificationManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIntentExtras(intent)
        runCatching { ru.ratcraft.meshyou.ui.screens.initAndroidWidgetsSection(applicationContext) }
        setContent {
            App()
        }
        runCatching { MarksNotificationManager.ensureChannels(applicationContext) }
        runCatching {
            MarksNotificationManager.schedulePeriodicSync(applicationContext, SessionManager())
        }
        runCatching { WidgetUpdateManager.triggerAsyncUpdate(applicationContext) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentExtras(intent)
    }

    /**
     * Открытие нужной вкладки по клику на виджет или из уведомления.
     * Виджеты передают [WidgetExtras.EXTRA_TARGET_TAB], уведомления — "open_tab".
     */
    private fun handleIntentExtras(intent: Intent?) {
        if (intent == null) return
        val targetTab = intent.getStringExtra(WidgetExtras.EXTRA_TARGET_TAB)
            ?: intent.getStringExtra("open_tab")
            ?: return
        if (targetTab.isBlank()) return
        runCatching { SessionManager().startTab = targetTab }
        intent.removeExtra(WidgetExtras.EXTRA_TARGET_TAB)
        intent.removeExtra("open_tab")
    }
}
