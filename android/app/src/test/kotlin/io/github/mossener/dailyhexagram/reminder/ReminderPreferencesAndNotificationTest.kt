package io.github.mossener.dailyhexagram.reminder

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ReminderPreferencesAndNotificationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var scope: CoroutineScope
    private lateinit var repository: ReminderPreferencesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, "reminder_test.preferences_pb") },
        )
        repository = ReminderPreferencesRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun defaultsAreOptInOffWithMorning8AndEvening21() = runTest {
        val defaults = repository.currentPreferences()
        assertFalse(defaults.morningEnabled)
        assertEquals(8, defaults.morningHour)
        assertEquals(0, defaults.morningMinute)
        assertFalse(defaults.eveningEnabled)
        assertEquals(21, defaults.eveningHour)
        assertEquals(0, defaults.eveningMinute)

        repository.setMorningEnabled(true)
        repository.setMorningTime(7, 30)
        repository.setEveningEnabled(true)
        repository.setEveningTime(21, 30)

        val updated = repository.currentPreferences()
        assertTrue(updated.morningEnabled)
        assertEquals(7, updated.morningHour)
        assertEquals(30, updated.morningMinute)
        assertTrue(updated.eveningEnabled)
        assertEquals(21, updated.eveningHour)
        assertEquals(30, updated.eveningMinute)
    }

    @Test
    fun notificationHelperCreatesLowIntrusionChannelAndDeepLinkPendingIntents() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val morning = NotificationHelper.buildMorningNotification(context)
        val evening = NotificationHelper.buildEveningNotification(context)

        val channel = manager.getNotificationChannel(NotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)

        val morningIntent = Shadows.shadowOf(morning.contentIntent).savedIntent
        assertEquals(
            DailyHexagramWidget.DESTINATION_TODAY,
            morningIntent.getStringExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION),
        )

        val eveningIntent = Shadows.shadowOf(evening.contentIntent).savedIntent
        assertEquals(
            DailyHexagramWidget.DESTINATION_CALENDAR,
            eveningIntent.getStringExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION),
        )

        // Ensure Robolectric application context doesn't fail channel lookup
        assertTrue(context.applicationContext is Application)
    }
}
