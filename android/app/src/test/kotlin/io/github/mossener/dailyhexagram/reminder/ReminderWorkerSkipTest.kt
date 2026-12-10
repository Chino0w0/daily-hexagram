package io.github.mossener.dailyhexagram.reminder

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryDao
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class ReminderWorkerSkipTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var database: DailyHexagramDatabase
    private lateinit var dao: DayEntryDao
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var preferencesRepository: ReminderPreferencesRepository

    private val fixedZone = ZoneId.of("Asia/Shanghai")
    private val fixedNow = ZonedDateTime.of(2026, 12, 10, 8, 0, 0, 0, fixedZone)
    private val fixedClock: Clock = Clock.fixed(fixedNow.toInstant(), fixedZone)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dayEntryDao()
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { File(tempFolder.root, "reminder_prefs.preferences_pb") },
        )
        preferencesRepository = ReminderPreferencesRepository(dataStore)
    }

    @After
    fun tearDown() {
        database.close()
        dataStoreScope.cancel()
    }

    @Test
    fun morningWorkerFiresWhenTodayUncastAndSkipsWhenAlreadyCast() = runTest {
        preferencesRepository.setMorningEnabled(true)
        preferencesRepository.setMorningTime(8, 30)

        var notificationCount = 0
        var scheduledCalls = 0
        var lastScheduledHour = -1
        var lastScheduledMinute = -1

        val workerFactory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker = MorningCastReminderWorker(
                appContext = appContext,
                params = workerParameters,
                dao = dao,
                preferencesRepository = preferencesRepository,
                clock = fixedClock,
                sendNotification = {
                    notificationCount += 1
                    true
                },
                scheduleNext = { _, hour, minute, _ ->
                    scheduledCalls += 1
                    lastScheduledHour = hour
                    lastScheduledMinute = minute
                },
            )
        }

        // Case 1: no entry for today -> fires notification & reschedules next day
        val firstRun = TestListenableWorkerBuilder<MorningCastReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), firstRun.doWork())
        assertEquals(1, notificationCount)
        assertEquals(1, scheduledCalls)
        assertEquals(8, lastScheduledHour)
        assertEquals(30, lastScheduledMinute)

        // Case 2: journal-only row with originalHexId == null -> still fires notification
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = null,
                feeling = "先写了一句记录",
            ),
        )
        val secondRun = TestListenableWorkerBuilder<MorningCastReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), secondRun.doWork())
        assertEquals(2, notificationCount)
        assertEquals(2, scheduledCalls)

        // Case 3: cast already completed -> silently skips notification, still reschedules next day
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 13,
                gradeAtCast = "吉",
            ),
        )
        val thirdRun = TestListenableWorkerBuilder<MorningCastReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), thirdRun.doWork())
        assertEquals(2, notificationCount)
        assertEquals(3, scheduledCalls)

        // Case 4: morning disabled -> does not reschedule
        preferencesRepository.setMorningEnabled(false)
        val fourthRun = TestListenableWorkerBuilder<MorningCastReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), fourthRun.doWork())
        assertEquals(2, notificationCount)
        assertEquals(3, scheduledCalls)
    }

    @Test
    fun eveningWorkerFiresWhenBlankAndSkipsWhenFeelingOrRatingPresent() = runTest {
        preferencesRepository.setEveningEnabled(true)
        preferencesRepository.setEveningTime(21, 15)

        var notificationCount = 0
        var scheduledCalls = 0
        var lastScheduledHour = -1
        var lastScheduledMinute = -1

        val workerFactory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker = EveningJournalReminderWorker(
                appContext = appContext,
                params = workerParameters,
                dao = dao,
                preferencesRepository = preferencesRepository,
                clock = fixedClock,
                sendNotification = {
                    notificationCount += 1
                    true
                },
                scheduleNext = { _, hour, minute, _ ->
                    scheduledCalls += 1
                    lastScheduledHour = hour
                    lastScheduledMinute = minute
                },
            )
        }

        // Case 1: cast today with blank feeling and null selfRating -> fires notification
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 1,
                gradeAtCast = "吉",
                feeling = "   ",
                selfRating = null,
            ),
        )
        val blankRun = TestListenableWorkerBuilder<EveningJournalReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), blankRun.doWork())
        assertEquals(1, notificationCount)
        assertEquals(1, scheduledCalls)
        assertEquals(21, lastScheduledHour)
        assertEquals(15, lastScheduledMinute)

        // Case 2: selfRating present (even with blank feeling) -> silently skips
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 1,
                gradeAtCast = "吉",
                feeling = "",
                selfRating = "小吉",
            ),
        )
        val ratedOnlyRun = TestListenableWorkerBuilder<EveningJournalReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), ratedOnlyRun.doWork())
        assertEquals(1, notificationCount)
        assertEquals(2, scheduledCalls)

        // Case 3: feeling present (even with null selfRating) -> silently skips
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 1,
                gradeAtCast = "吉",
                feeling = "今日行事顺遂",
                selfRating = null,
            ),
        )
        val feelingOnlyRun = TestListenableWorkerBuilder<EveningJournalReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), feelingOnlyRun.doWork())
        assertEquals(1, notificationCount)
        assertEquals(3, scheduledCalls)

        // Case 4: evening disabled -> does not reschedule
        preferencesRepository.setEveningEnabled(false)
        val disabledRun = TestListenableWorkerBuilder<EveningJournalReminderWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()
        assertEquals(ListenableWorker.Result.success(), disabledRun.doWork())
        assertEquals(1, notificationCount)
        assertEquals(3, scheduledCalls)
    }
}
