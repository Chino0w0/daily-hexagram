package io.github.mossener.dailyhexagram

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode
import io.github.mossener.dailyhexagram.data.preferences.ThemePreferencesRepository
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidget
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class DailyHexagramE2ETest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        DailyHexagramDatabase.getInstance(context).clearAllTables()
        runBlocking {
            ThemePreferencesRepository(context).setThemeMode(ThemeMode.SYSTEM)
        }
    }

    @After
    fun tearDown() {
        scenario?.close()
        scenario = null
        DailyHexagramDatabase.getInstance(context).clearAllTables()
        runBlocking {
            ThemePreferencesRepository(context).setThemeMode(ThemeMode.SYSTEM)
        }
    }

    @Test
    fun fullBrowserSmokeParityFlow_withActivityRecreationPersistence() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()

        // 1. Initial Tongren (#13) sample & 4 reading tabs
        composeRule.onNodeWithText("同人示例").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("起今日卦").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("同人于野，亨。利涉大川，利君子贞。").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("reading_tab_TUAN").performScrollTo().performClick()
        composeRule.onNodeWithText("柔得位得中，而应乎乾", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reading_tab_XIANG").performScrollTo().performClick()
        composeRule.onNodeWithText("天与火，同人；君子以类族辨物", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reading_tab_HELOU").performScrollTo().performClick()
        composeRule.onNodeWithText("同人示例 · 河洛理数").performScrollTo().assertIsDisplayed()

        // 2. Expand yaoci & check Tongren 初九..上九 (no 用九/用六)
        composeRule.onNodeWithText("读六爻爻辞").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("同人于门，无咎。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("同人于郊，无悔。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("用九").assertDoesNotExist()
        composeRule.onNodeWithText("用六").assertDoesNotExist()

        // 3. Flip 初九 -> #33 天山遁 & 九五 -> #30 离为火 (verify banner back & system back)
        composeRule.onNodeWithContentDescription("翻转初爻，初九，阳爻").performScrollTo().performClick()
        composeRule.onNodeWithText("天山遁").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("hexagram_line_4").performScrollTo().performClick()
        composeRule.onNodeWithText("离为火").performScrollTo().assertIsDisplayed()
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()

        // 4. Related hexagrams: 互姤 / 综大有 / 错师
        composeRule.onNodeWithTag("related_HU").performScrollTo().performClick()
        composeRule.onNodeWithText("天风姤").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()

        composeRule.onNodeWithTag("related_ZONG").performScrollTo().performClick()
        composeRule.onNodeWithText("火天大有").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()

        composeRule.onNodeWithTag("related_CUO").performScrollTo().performClick()
        composeRule.onNodeWithText("地水师").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()

        // 5. Search in Library: "13" / "第十三卦" / "䷘" / empty query + #1 乾 用九
        composeRule.onNodeWithTag("nav_tab_${AppDestination.LIBRARY.name}").performClick()
        composeRule.onNodeWithText("64 / 64 卦").assertIsDisplayed()

        composeRule.onNodeWithTag("library_search_input").performTextInput("13")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").assertIsDisplayed()

        composeRule.onNodeWithTag("library_search_input").performTextReplacement("第十三卦")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").assertIsDisplayed()

        composeRule.onNodeWithTag("library_search_input").performTextReplacement("䷘")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天雷无妄").assertIsDisplayed()

        composeRule.onNodeWithTag("library_search_clear").performClick()
        composeRule.onNodeWithText("64 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithTag("library_grid").performScrollToNode(hasTestTag("library_item_1"))
        composeRule.onNodeWithTag("library_item_1").performClick()
        composeRule.onNodeWithText("乾为天").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("读六爻爻辞").performScrollTo().performClick()
        composeRule.onNodeWithText("见群龙无首，吉。").performScrollTo().assertIsDisplayed()

        // 6. Draw today on TODAY tab
        composeRule.onNodeWithTag("nav_tab_${AppDestination.TODAY.name}").performClick()
        composeRule.onNodeWithText("起今日卦").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("写今日手记").fetchSemanticsNodes().isNotEmpty()
        }

        val today = LocalDate.now()
        val drawnRow = runBlocking {
            DailyHexagramDatabase.getInstance(context).dayEntryDao().getByDate(today.toString())
        }
        assertNotNull(drawnRow)
        val drawnHexId = drawnRow!!.originalHexId!!
        assertTrue(drawnHexId in 1..64)
        assertTrue(drawnRow.gradeAtCast in setOf("吉", "小吉", "凶"))

        // 7. Write journal & selfRating in Calendar
        composeRule.onNodeWithText("写今日手记").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("保存手记").fetchSemanticsNodes().isNotEmpty()
        }

        val note = "真实模拟器手记：山川风物，静观自得。"
        composeRule.onNodeWithContentDescription("自评：小吉").performScrollTo().performClick()
        composeRule.onNodeWithText("今天发生了什么？哪一句卦辞与你的经历相应？")
            .performScrollTo()
            .performTextInput(note)
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("保存手记").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("手记已保存").fetchSemanticsNodes().isNotEmpty()
        }

        // 8. Activity recreation persistence (SavedStateHandle + Room)
        scenario!!.recreate()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("手记已保存").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(note).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_${AppDestination.TODAY.name}").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("写今日手记").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("起今日卦").assertDoesNotExist()
        val afterRecreateRow = runBlocking {
            DailyHexagramDatabase.getInstance(context).dayEntryDao().getByDate(today.toString())
        }
        assertEquals(drawnHexId, afterRecreateRow?.originalHexId)
        assertEquals(note, afterRecreateRow?.feeling)
        assertEquals("小吉", afterRecreateRow?.selfRating)
    }

    @Test
    fun calendarDisplaysAllThreeGradeTiersInSameMonth() {
        val prevMonth = YearMonth.now().minusMonths(1)
        val dayGood = prevMonth.atDay(1)
        val daySmallGood = prevMonth.atDay(2)
        val dayBad = prevMonth.atDay(3)

        val dao = DailyHexagramDatabase.getInstance(context).dayEntryDao()
        runBlocking {
            dao.upsert(
                DayEntryEntity(
                    localDate = dayGood.toString(),
                    originalHexId = 13,
                    gradeAtCast = "吉",
                    castAt = "${dayGood}T08:00:00Z",
                    contentVersion = "v1-2026-12-10",
                    updatedAt = "${dayGood}T08:00:00Z",
                ),
            )
            dao.upsert(
                DayEntryEntity(
                    localDate = daySmallGood.toString(),
                    originalHexId = 24,
                    gradeAtCast = "小吉",
                    castAt = "${daySmallGood}T08:00:00Z",
                    contentVersion = "v1-2026-12-10",
                    updatedAt = "${daySmallGood}T08:00:00Z",
                ),
            )
            dao.upsert(
                DayEntryEntity(
                    localDate = dayBad.toString(),
                    originalHexId = 29,
                    gradeAtCast = "凶",
                    castAt = "${dayBad}T08:00:00Z",
                    contentVersion = "v1-2026-12-10",
                    updatedAt = "${dayBad}T08:00:00Z",
                ),
            )
        }

        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_${AppDestination.CALENDAR.name}").performClick()
        composeRule.onNodeWithContentDescription("上个月").performScrollTo().performClick()

        val monthTitle = "${prevMonth.year}年${prevMonth.monthValue}月"
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText(monthTitle).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("$dayGood，天火同人，日签吉")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("$daySmallGood，地雷复，日签小吉")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("$dayBad，坎为水，日签凶")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun settingsSheetSwitchesNightInkThemeAndPersistsAcrossRecreation() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("外观主题").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_json").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_markdown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_import_json").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("reminder_morning_switch").performScrollTo().assertIsOff()
        composeRule.onNodeWithTag("reminder_evening_switch").performScrollTo().assertIsOff()

        composeRule.onNodeWithTag("settings_theme_DARK").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_theme_DARK").assertIsSelected()

        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("settings_sheet").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("settings_sheet").assertDoesNotExist()

        scenario!!.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("top_bar_settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("外观主题").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_theme_DARK").performScrollTo().assertIsSelected()
    }

    @Test
    fun widgetDeepLinkOpensCalendarDestinationDirectly() {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION, DailyHexagramWidget.DESTINATION_CALENDAR)
        }
        scenario = ActivityScenario.launch(intent)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("保存手记").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("今日手记").performScrollTo().assertIsDisplayed()
    }
}
