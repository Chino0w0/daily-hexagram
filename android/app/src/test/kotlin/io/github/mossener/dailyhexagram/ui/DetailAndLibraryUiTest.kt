package io.github.mossener.dailyhexagram.ui

import android.content.Context
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramApp
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.navigation.InMemoryDailyRecordPort
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DetailAndLibraryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var readingRepository: ReadingRepository
    private lateinit var viewModel: DailyHexagramViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        readingRepository = ReadingRepository(context)
        val port = InMemoryDailyRecordPort(
            readingRepository = readingRepository,
            randomHexId = { 13 },
        )
        viewModel = DailyHexagramViewModel(
            readingRepository = readingRepository,
            dailyRecordPort = port,
            dateProvider = { LocalDate.of(2026, 12, 10) },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun diagramIsTopToBottom_andYaociIsBottomToTop_withFourReadingTabs() {
        composeRule.setContent {
            XuanPaperTheme {
                DailyHexagramApp(viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()

        // 1. HexagramDiagram renders top-to-bottom: index 5 (上九) above index 0 (初九)
        val topLineNode = composeRule.onNodeWithTag("hexagram_line_5").performScrollTo().assertIsDisplayed().fetchSemanticsNode()
        val bottomLineNode = composeRule.onNodeWithTag("hexagram_line_0").performScrollTo().assertIsDisplayed().fetchSemanticsNode()
        val topY = topLineNode.layoutInfo.coordinates.positionInParent().y
        val bottomY = bottomLineNode.layoutInfo.coordinates.positionInParent().y
        assertTrue(
            "Expected line 5 (top) above line 0 (bottom), got top=$topY, bottom=$bottomY",
            topY < bottomY,
        )
        composeRule.onNodeWithContentDescription("翻转初爻，初九，阳爻").performScrollTo().assertIsDisplayed()

        // 2. Verify all 4 reading tabs on Tongren (#13)
        composeRule.onNodeWithText("同人于野，亨。利涉大川，利君子贞。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reading_tab_TUAN").performScrollTo().performClick()
        composeRule.onNodeWithText("柔得位得中，而应乎乾", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reading_tab_XIANG").performScrollTo().performClick()
        composeRule.onNodeWithText("天与火，同人；君子以类族辨物", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reading_tab_HELOU").performScrollTo().performClick()
        composeRule.onNodeWithText("同人示例 · 河洛理数").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("吉").performScrollTo().assertIsDisplayed()

        // 3. Expand yaoci and verify bottom-to-top order (index 0 初九 above index 5 上九)
        composeRule.onNodeWithText("读六爻爻辞").performScrollTo().performClick()
        composeRule.waitForIdle()
        val yao0Node = composeRule.onNodeWithTag("yaoci_row_0").performScrollTo().assertIsDisplayed().fetchSemanticsNode()
        val yao5Node = composeRule.onNodeWithTag("yaoci_row_5").performScrollTo().assertIsDisplayed().fetchSemanticsNode()
        val yao0Y = yao0Node.layoutInfo.coordinates.positionInParent().y
        val yao5Y = yao5Node.layoutInfo.coordinates.positionInParent().y
        assertTrue(
            "Expected yaoci row 0 (初九) above row 5 (上九), got yao0=$yao0Y, yao5=$yao5Y",
            yao0Y < yao5Y,
        )
        composeRule.onNodeWithText("同人于门，无咎。").performScrollTo().assertIsDisplayed()

        // 4. Tongren 3-step interactive experience:
        //    Step A: flip 初九 -> #33 天山遁, then popBack
        composeRule.onNodeWithTag("hexagram_line_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("hero_hexagram_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("天山遁").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()

        //    Step B: open 互卦 -> 天风姤, 综卦 -> 火天大有, 错卦 -> 地水师
        composeRule.onNodeWithTag("related_HU").performScrollTo().performClick()
        composeRule.onNodeWithText("天风姤").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()

        composeRule.onNodeWithTag("related_ZONG").performScrollTo().performClick()
        composeRule.onNodeWithText("火天大有").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()

        composeRule.onNodeWithTag("related_CUO").performScrollTo().performClick()
        composeRule.onNodeWithText("地水师").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回同人").performScrollTo().performClick()
    }

    @Test
    fun qianAndKunDisplaySeparateYongLines() {
        composeRule.setContent {
            XuanPaperTheme {
                DailyHexagramApp(viewModel = viewModel)
            }
        }

        // Open #1 乾 via Catalog and expand yaoci -> 用九 visible separately
        composeRule.runOnUiThread {
            viewModel.openFromCatalog(1)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("乾为天").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("读六爻爻辞").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yaoci_yong_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("用九").assertIsDisplayed()
        composeRule.onNodeWithText("见群龙无首，吉。").assertIsDisplayed()

        // Open #2 坤 via Catalog and expand yaoci -> 用六 visible separately
        composeRule.runOnUiThread {
            viewModel.openFromCatalog(2)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("坤为地").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("读六爻爻辞").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yaoci_yong_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("用六").assertIsDisplayed()
        composeRule.onNodeWithText("利永贞。").assertIsDisplayed()
    }

    @Test
    fun librarySearchSupportsNumberOrdinalUnicodeAndEmptyHint() {
        composeRule.setContent {
            XuanPaperTheme {
                DailyHexagramApp(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("nav_tab_${AppDestination.LIBRARY.name}").performClick()
        composeRule.onNodeWithText("64 / 64 卦").assertIsDisplayed()

        // Search "13"
        composeRule.onNodeWithTag("library_search_input").performTextInput("13")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").assertIsDisplayed()

        // Search "第十三卦"
        composeRule.onNodeWithTag("library_search_input").performTextReplacement("第十三卦")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").assertIsDisplayed()

        // Search Unicode hexagram symbol "䷘" (U+4DD8 = #25 天雷无妄)
        composeRule.onNodeWithTag("library_search_input").performTextReplacement("䷘")
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithText("天雷无妄").assertIsDisplayed()

        // Search non-existent "错误名字" -> empty hint
        composeRule.onNodeWithTag("library_search_input").performTextReplacement("错误名字")
        composeRule.onNodeWithText("0 / 64 卦").assertIsDisplayed()
        composeRule.onNodeWithTag("library_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("没有找到“错误名字”。可以试试卦名、全称或卦序。").assertIsDisplayed()

        // Clear query restores 64 / 64 卦
        composeRule.onNodeWithTag("library_search_clear").performClick()
        composeRule.onNodeWithText("64 / 64 卦").assertIsDisplayed()
    }
}
