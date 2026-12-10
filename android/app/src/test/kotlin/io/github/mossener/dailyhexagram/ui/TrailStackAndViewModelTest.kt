package io.github.mossener.dailyhexagram.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.RelationKind
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.navigation.InMemoryDailyRecordPort
import io.github.mossener.dailyhexagram.ui.navigation.ReadingMethod
import io.github.mossener.dailyhexagram.ui.navigation.TrailNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TrailStackAndViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var readingRepository: ReadingRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        readingRepository = ReadingRepository(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun tongrenSampleFlow_drawFlipRelationsAndCatalogIsolation() = runTest {
        val fixedDate = LocalDate.of(2026, 12, 10)
        // Draw #13 (天火同人) when drawToday is invoked, or #24 (复) to prove daily record is separate from sample
        var nextDrawId = 24
        val dailyPort = InMemoryDailyRecordPort(
            readingRepository = readingRepository,
            randomHexId = { nextDrawId },
        )
        val vm = DailyHexagramViewModel(
            readingRepository = readingRepository,
            dailyRecordPort = dailyPort,
            dateProvider = { fixedDate },
        )

        // 1. Initial state: Tongren (#13) Sample
        val initial = vm.uiState.value
        assertEquals(AppDestination.TODAY, initial.currentTab)
        assertEquals(AppDestination.TODAY, initial.highlightedNavTab)
        assertEquals(13, initial.detail.hexagram.id)
        assertTrue(initial.detail.activeNode is TrailNode.Sample)
        assertNull(initial.detail.shownDayGrade)

        // 2. Flip lines on Tongren sample: 初九 (index 0) -> 33 遁; popBack; 九五 (index 4) -> 30 离
        vm.flipLine(0)
        assertEquals(33, vm.uiState.value.detail.hexagram.id)
        assertEquals("天山遁", vm.uiState.value.detail.hexagram.title)
        assertTrue(vm.uiState.value.detail.activeNode is TrailNode.Flip)

        assertTrue(vm.popBack())
        assertEquals(13, vm.uiState.value.detail.hexagram.id)

        vm.flipLine(4)
        assertEquals(30, vm.uiState.value.detail.hexagram.id)
        assertEquals("离为火", vm.uiState.value.detail.hexagram.title)
        assertTrue(vm.popBack())
        assertEquals(13, vm.uiState.value.detail.hexagram.id)

        // 3. Related hexagrams from Tongren (#13): 互 44 姤 / 综 14 大有 / 错 7 师
        vm.openRelation(RelationKind.HU)
        assertEquals(44, vm.uiState.value.detail.hexagram.id)
        assertEquals("天风姤", vm.uiState.value.detail.hexagram.title)
        assertTrue(vm.popBack())

        vm.openRelation(RelationKind.ZONG)
        assertEquals(14, vm.uiState.value.detail.hexagram.id)
        assertEquals("火天大有", vm.uiState.value.detail.hexagram.title)
        assertTrue(vm.popBack())

        vm.openRelation(RelationKind.CUO)
        assertEquals(7, vm.uiState.value.detail.hexagram.id)
        assertEquals("地水师", vm.uiState.value.detail.hexagram.title)
        assertTrue(vm.popBack())
        assertEquals(13, vm.uiState.value.detail.hexagram.id)

        // Cannot pop past root sample
        assertFalse(vm.popBack())

        // 4. Draw today -> writes #24 复 as Daily record
        vm.drawToday()
        val drawn = vm.uiState.value
        assertTrue(drawn.detail.activeNode is TrailNode.Daily)
        assertEquals(24, drawn.detail.hexagram.id)
        assertEquals(24, drawn.todayRecord?.originalHexId)
        assertEquals("小吉", drawn.detail.shownDayGrade)

        // 5. Expand yaoci & switch reading method
        vm.expandYaociAndScroll()
        assertTrue(vm.uiState.value.detail.yaociExpanded)
        vm.selectReadingMethod(ReadingMethod.HELOU)
        assertEquals(ReadingMethod.HELOU, vm.uiState.value.detail.selectedMethod)

        // 6. Browse Catalog (#13 Tongren) & flip 初九 -> #33 遁:
        //    highlightedNavTab stays LIBRARY and daily record (#24) is NOT overwritten!
        vm.selectTab(AppDestination.LIBRARY)
        vm.updateLibraryQuery("13")
        assertEquals(listOf(13), vm.uiState.value.libraryResults.map { it.id })

        vm.openFromCatalog(13)
        val catalogState = vm.uiState.value
        assertEquals(AppDestination.TODAY, catalogState.currentTab)
        assertEquals(AppDestination.LIBRARY, catalogState.highlightedNavTab)
        assertEquals(13, catalogState.detail.hexagram.id)
        assertNull(catalogState.detail.shownDayGrade)

        vm.flipLine(0)
        assertEquals(33, vm.uiState.value.detail.hexagram.id)
        assertEquals(AppDestination.LIBRARY, vm.uiState.value.highlightedNavTab)
        assertEquals(24, vm.uiState.value.todayRecord?.originalHexId)

        // Pop back from flip -> Catalog #13 -> LIBRARY (preserving query "13")
        assertTrue(vm.popBack())
        assertEquals(13, vm.uiState.value.detail.hexagram.id)
        assertTrue(vm.popBack())
        assertEquals(AppDestination.LIBRARY, vm.uiState.value.currentTab)
        assertEquals("13", vm.uiState.value.libraryQuery)

        // Return to TODAY -> shows intact Daily record #24
        vm.returnToToday()
        assertEquals(AppDestination.TODAY, vm.uiState.value.currentTab)
        assertEquals(24, vm.uiState.value.detail.hexagram.id)
        assertTrue(vm.uiState.value.detail.activeNode is TrailNode.Daily)
    }
}
