package io.github.mossener.dailyhexagram.data.content

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.HeluoGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReadingRepositoryTest {
    @Test
    fun loadsAndCachesHexagramsBundleFromAndroidAssets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ReadingRepository(context)

        val firstBundle = repo.bundle
        val secondBundle = repo.bundle
        assertSame(firstBundle, secondBundle)
        assertEquals(64, firstBundle.hexagrams.size)
        assertEquals(64, firstBundle.readings.size)

        assertEquals(CalendarGrade.GOOD, repo.calendarGradeOf(13))
        assertEquals(HeluoGrade.GOOD, repo.heluoGradeOf(13))
        assertEquals("天火同人", repo.hexagramOf(13)?.title)

        assertNotNull(repo.readingOf(1)?.yong)
        assertNotNull(repo.readingOf(2)?.yong)
        for (id in 3..64) {
            assertNull("Hexagram #$id should not have yong", repo.readingOf(id)?.yong)
        }
    }
}
