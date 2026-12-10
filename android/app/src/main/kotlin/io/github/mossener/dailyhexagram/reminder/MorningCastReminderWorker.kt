package io.github.mossener.dailyhexagram.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryDao
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

class MorningCastReminderWorker internal constructor(
    appContext: Context,
    params: WorkerParameters,
    private val dao: DayEntryDao,
    private val preferencesRepository: ReminderPreferencesRepository,
    private val clock: Clock,
    private val sendNotification: (Context) -> Boolean,
    private val scheduleNext: (Context, Int, Int, Clock) -> Unit,
) : CoroutineWorker(appContext, params) {

    constructor(
        appContext: Context,
        params: WorkerParameters,
    ) : this(
        appContext = appContext,
        params = params,
        dao = DailyHexagramDatabase.getInstance(appContext).dayEntryDao(),
        preferencesRepository = ReminderPreferencesRepository(appContext),
        clock = Clock.systemDefaultZone(),
        sendNotification = NotificationHelper::showMorningNotification,
        scheduleNext = { context, hour, minute, clk ->
            ReminderScheduler.scheduleMorning(
                context = context,
                hour = hour,
                minute = minute,
                clock = clk,
                minLead = NEXT_DAY_MIN_LEAD,
            )
        },
    )

    override suspend fun doWork(): Result {
        val todayKey = LocalDate.now(clock).toString()
        val entry = dao.getByDate(todayKey)
        if (entry?.originalHexId == null) {
            sendNotification(applicationContext)
        }

        val prefs = preferencesRepository.currentPreferences()
        if (prefs.morningEnabled) {
            scheduleNext(applicationContext, prefs.morningHour, prefs.morningMinute, clock)
        }
        return Result.success()
    }

    companion object {
        private val NEXT_DAY_MIN_LEAD: Duration = Duration.ofMinutes(5)
    }
}
