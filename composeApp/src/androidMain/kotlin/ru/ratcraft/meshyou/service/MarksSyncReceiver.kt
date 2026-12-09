package ru.ratcraft.meshyou.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.ratcraft.meshyou.data.local.SessionManager
import ru.ratcraft.meshyou.util.MarksNotificationManager

class MarksSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val sessionManager = SessionManager()
        if (!sessionManager.marksNotifyEnabled) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MarksNotificationManager.pollNotificationsSearch(context.applicationContext, sessionManager)
                MarksNotificationManager.schedulePeriodicSync(context.applicationContext, sessionManager)
            } catch (_: Throwable) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
