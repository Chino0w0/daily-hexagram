package io.github.mossener.dailyhexagram.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Clock
import java.time.Duration
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val MORNING_WORK_NAME = "morning_cast_reminder"
    const val EVENING_WORK_NAME = "evening_journal_reminder"

    fun scheduleMorning(
        context: Context,
        hour: Int,
        minute: Int,
        clock: Clock = Clock.systemDefaultZone(),
        minLead: Duration = Duration.ZERO,
    ) {
        val delayMillis = ReminderTimeCalculator.computeDelay(
            hour = hour,
            minute = minute,
            clock = clock,
            minLead = minLead,
        ).toMillis()
        val request = OneTimeWorkRequestBuilder<MorningCastReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            MORNING_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelMorning(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(MORNING_WORK_NAME)
    }

    fun scheduleEvening(
        context: Context,
        hour: Int,
        minute: Int,
        clock: Clock = Clock.systemDefaultZone(),
        minLead: Duration = Duration.ZERO,
    ) {
        val delayMillis = ReminderTimeCalculator.computeDelay(
            hour = hour,
            minute = minute,
            clock = clock,
            minLead = minLead,
        ).toMillis()
        val request = OneTimeWorkRequestBuilder<EveningJournalReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            EVENING_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelEvening(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(EVENING_WORK_NAME)
    }

    fun syncWithPreferences(
        context: Context,
        preferences: ReminderPreferences,
        clock: Clock = Clock.systemDefaultZone(),
    ) {
        if (preferences.morningEnabled) {
            scheduleMorning(
                context = context,
                hour = preferences.morningHour,
                minute = preferences.morningMinute,
                clock = clock,
            )
        } else {
            cancelMorning(context)
        }

        if (preferences.eveningEnabled) {
            scheduleEvening(
                context = context,
                hour = preferences.eveningHour,
                minute = preferences.eveningMinute,
                clock = clock,
            )
        } else {
            cancelEvening(context)
        }
    }
}
