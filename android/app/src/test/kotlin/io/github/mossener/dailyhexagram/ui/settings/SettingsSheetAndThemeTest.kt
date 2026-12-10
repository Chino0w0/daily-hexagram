package io.github.mossener.dailyhexagram.ui.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.mossener.dailyhexagram.data.backup.BackupEnvelope
import io.github.mossener.dailyhexagram.data.backup.BackupInspectResult
import io.github.mossener.dailyhexagram.data.backup.ImportConflictMode
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode
import io.github.mossener.dailyhexagram.ui.theme.NightInkPalette
import io.github.mossener.dailyhexagram.ui.theme.NightInkXuanColors
import io.github.mossener.dailyhexagram.ui.theme.XuanColors
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperColors
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
class SettingsSheetAndThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun darkThemeAppliesNightInkPaletteAndAccessibleContrast() {
        var observedDark = false
        var observedPaper = Color.Unspecified
        var observedSurface = Color.Unspecified
        var observedPine = Color.Unspecified
        var observedInk = Color.Unspecified
        var observedSeal = Color.Unspecified

        composeRule.setContent {
            XuanPaperTheme(themeMode = ThemeMode.DARK) {
                val colors = XuanColors
                observedDark = colors.isDark
                observedPaper = colors.paper
                observedSurface = colors.surface
                observedPine = colors.pine
                observedInk = colors.ink
                observedSeal = colors.seal
            }
        }

        assertTrue(observedDark)
        assertEquals(NightInkPalette.Paper, observedPaper)
        assertEquals(NightInkPalette.Surface, observedSurface)
        assertEquals(NightInkPalette.Pine, observedPine)
        assertEquals(NightInkPalette.Ink, observedInk)
        assertEquals(NightInkPalette.Seal, observedSeal)

        listOf(XuanPaperColors(), NightInkXuanColors).forEach { palette ->
            assertContrastAtLeast(palette.ink, palette.paper, 4.5, "ink on paper (dark=${palette.isDark})")
            assertContrastAtLeast(palette.ink, palette.surface, 4.5, "ink on surface (dark=${palette.isDark})")
            assertContrastAtLeast(palette.slate, palette.surface, 4.5, "slate on surface (dark=${palette.isDark})")
            assertContrastAtLeast(palette.muted, palette.surface, 4.5, "muted on surface (dark=${palette.isDark})")
            assertContrastAtLeast(palette.seal, palette.surface, 4.5, "seal on surface (dark=${palette.isDark})")
            assertContrastAtLeast(palette.onSeal, palette.seal, 4.5, "onSeal on seal (dark=${palette.isDark})")
            assertContrastAtLeast(palette.heroText, palette.pine, 4.5, "heroText on pine (dark=${palette.isDark})")
            assertContrastAtLeast(palette.heroSummaryBody, palette.pine, 4.5, "heroSummaryBody on pine (dark=${palette.isDark})")
            assertContrastAtLeast(palette.figureTitle, palette.figureBg, 4.5, "figureTitle on figureBg (dark=${palette.isDark})")
            assertContrastAtLeast(palette.figureInkLine, palette.figureBg, 4.5, "figureInkLine on figureBg (dark=${palette.isDark})")
            assertContrastAtLeast(palette.tagGoodText, palette.tagGoodBg, 4.5, "tagGood (dark=${palette.isDark})")
            assertContrastAtLeast(palette.tagSmallText, palette.tagSmallBg, 4.5, "tagSmall (dark=${palette.isDark})")
            assertContrastAtLeast(palette.tagBadText, palette.tagBadBg, 4.5, "tagBad (dark=${palette.isDark})")
            assertContrastAtLeast(palette.tagNeutralText, palette.tagNeutralBg, 4.5, "tagNeutral (dark=${palette.isDark})")
        }
    }

    @Test
    fun settingsSheetContentRendersThemeSelectorReminderSlotAndBackupActions() {
        var selectedMode by mutableStateOf(ThemeMode.SYSTEM)

        composeRule.setContent {
            XuanPaperTheme(themeMode = selectedMode) {
                SettingsSheetContent(
                    themeMode = selectedMode,
                    onSelectThemeMode = { selectedMode = it },
                    onDismiss = {},
                    onExportJsonClick = {},
                    onExportMarkdownClick = {},
                    onImportJsonClick = {},
                    reminderSettingsSection = {
                        Text("每日提醒时段槽位")
                    },
                )
            }
        }

        composeRule.onNodeWithText("外观主题").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("每日提醒时段槽位").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_json").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_markdown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_import_json").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_theme_${ThemeMode.DARK.name}").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, selectedMode)
    }

    @Test
    fun importPreviewDialogDisplaysCountsAndSwitchesConflictMode() {
        var chosenMode by mutableStateOf(ImportConflictMode.MERGE_KEEP_EXISTING)
        var confirmed by mutableStateOf(false)
        val inspect = BackupInspectResult(
            envelope = BackupEnvelope(
                schemaVersion = 1,
                exportedAt = "2026-12-10T08:00:00Z",
                contentVersion = "v1",
                appVersion = "0.1.0",
                checksumSha256 = "0".repeat(64),
                entries = emptyList(),
            ),
            total = 5,
            newDays = 3,
            conflictDays = 1,
            skippedBlank = 1,
        )

        composeRule.setContent {
            XuanPaperTheme(themeMode = ThemeMode.DARK) {
                ImportBackupPreviewDialog(
                    inspect = inspect,
                    selectedMode = chosenMode,
                    isBusy = false,
                    onSelectMode = { chosenMode = it },
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("共 5 条记录").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("新增日期：3 天 · 冲突日期：1 天").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("空白记录（将跳过）：1 条").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("import_mode_${ImportConflictMode.OVERWRITE_CONFLICTS.name}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(ImportConflictMode.OVERWRITE_CONFLICTS, chosenMode)

        composeRule.onNodeWithTag("import_confirm_button").performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)
    }

    private fun assertContrastAtLeast(fg: Color, bg: Color, minRatio: Double, label: String) {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val ratio = (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        assertTrue("Contrast too low for $label: $ratio (< $minRatio)", ratio >= minRatio)
    }
}
