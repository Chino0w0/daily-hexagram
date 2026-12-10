package io.github.mossener.dailyhexagram.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.mossener.dailyhexagram.MainActivity
import io.github.mossener.dailyhexagram.R
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidget

object NotificationHelper {
    const val CHANNEL_ID = "daily_hexagram_reminders"
    const val CHANNEL_NAME = "每日起卦与手记提醒"
    const val CHANNEL_DESCRIPTION = "低打扰的本地晨起起卦与晚间手记提醒"

    const val MORNING_NOTIFICATION_ID = 1001
    const val EVENING_NOTIFICATION_ID = 1002

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildMorningNotification(context: Context): Notification {
        ensureChannel(context)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_seal)
            .setContentTitle("今日一卦")
            .setContentText("晨光正好，点击起今日一卦")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(
                createDestinationPendingIntent(
                    context = context,
                    destination = DailyHexagramWidget.DESTINATION_TODAY,
                    requestCode = MORNING_NOTIFICATION_ID,
                ),
            )
            .build()
    }

    fun buildEveningNotification(context: Context): Notification {
        ensureChannel(context)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_seal)
            .setContentTitle("今日手记")
            .setContentText("夜色渐深，记下今日的所思与印证吧")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(
                createDestinationPendingIntent(
                    context = context,
                    destination = DailyHexagramWidget.DESTINATION_CALENDAR,
                    requestCode = EVENING_NOTIFICATION_ID,
                ),
            )
            .build()
    }

    fun showMorningNotification(context: Context): Boolean =
        notifyIfPermitted(context, MORNING_NOTIFICATION_ID, buildMorningNotification(context))

    fun showEveningNotification(context: Context): Boolean =
        notifyIfPermitted(context, EVENING_NOTIFICATION_ID, buildEveningNotification(context))

    private fun notifyIfPermitted(
        context: Context,
        notificationId: Int,
        notification: Notification,
    ): Boolean {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!granted) return false
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        return try {
            manager.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun createDestinationPendingIntent(
        context: Context,
        destination: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "io.github.mossener.dailyhexagram.action.REMINDER_${destination.uppercase()}"
            putExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
