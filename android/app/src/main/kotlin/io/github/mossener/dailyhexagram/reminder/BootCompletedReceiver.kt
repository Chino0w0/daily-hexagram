package io.github.mossener.dailyhexagram.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = ReminderPreferencesRepository(appContext).currentPreferences()
                ReminderScheduler.syncWithPreferences(appContext, preferences)
                runCatching {
                    DailyHexagramWidgetUpdater.refreshAll(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
