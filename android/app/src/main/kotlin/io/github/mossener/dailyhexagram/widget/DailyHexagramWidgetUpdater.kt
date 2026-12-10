package io.github.mossener.dailyhexagram.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object DailyHexagramWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun refreshAll(context: Context) {
        DailyHexagramWidget().updateAll(context.applicationContext)
    }

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                refreshAll(appContext)
            }
        }
    }
}
