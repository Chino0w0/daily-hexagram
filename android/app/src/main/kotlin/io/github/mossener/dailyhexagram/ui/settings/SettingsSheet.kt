package io.github.mossener.dailyhexagram.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mossener.dailyhexagram.data.backup.BackupInspectResult
import io.github.mossener.dailyhexagram.data.backup.BackupJsonFile
import io.github.mossener.dailyhexagram.data.backup.BackupRepository
import io.github.mossener.dailyhexagram.data.backup.BackupValidationException
import io.github.mossener.dailyhexagram.data.backup.ImportConflictMode
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.theme.XuanColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.time.LocalDate

/** Keep the validated snapshot across picker rotation without putting private JSON into a Bundle. */
internal class JsonExportSnapshot : ViewModel() {
    var bytes: ByteArray? = null
}

internal data class BackupStatusMessage(
    val text: String,
    val isError: Boolean = false,
)

private data class PendingBackupImport(
    val rawJson: String,
    val inspect: BackupInspectResult,
)

/**
 * Material 3 Settings sheet hosting theme selection, an optional reminder slot,
 * and zero-permission Storage Access Framework (SAF) local backup export/import.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    onDismiss: () -> Unit,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    backupRepository: BackupRepository,
    modifier: Modifier = Modifier,
    onImportSuccess: () -> Unit = {},
    reminderSettingsSection: @Composable () -> Unit = {},
) {
    val colors = XuanColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val jsonExport = viewModel<JsonExportSnapshot>()
    var isBusy by remember { mutableStateOf(jsonExport.bytes != null) }
    var statusMessage by remember { mutableStateOf<BackupStatusMessage?>(null) }
    var pendingImport by remember { mutableStateOf<PendingBackupImport?>(null) }
    var selectedConflictMode by remember { mutableStateOf(ImportConflictMode.MERGE_KEEP_EXISTING) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val bytes = jsonExport.bytes
        jsonExport.bytes = null
        if (uri == null || bytes == null) {
            isBusy = false
            if (uri != null) statusMessage = BackupStatusMessage("备份准备已中断，请重新导出", isError = true)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            statusMessage = try {
                withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    BackupJsonFile.writeNew(
                        bytes,
                        openForRead = { resolver.openInputStream(uri) },
                        openForWrite = { resolver.openOutputStream(uri, "w") },
                    )
                }
                BackupStatusMessage("已导出 JSON 备份")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupStatusMessage("导出 JSON 备份失败：${e.message ?: "未知错误"}", isError = true)
            } finally {
                isBusy = false
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusMessage = try {
                val markdown = backupRepository.exportMarkdown()
                writeTextToSafUri(context, uri, markdown)
                BackupStatusMessage("已导出 Markdown 手记")
            } catch (e: Exception) {
                BackupStatusMessage("导出 Markdown 失败：${e.message ?: "未知错误"}", isError = true)
            } finally {
                isBusy = false
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            try {
                val rawJson = readTextFromSafUri(context, uri)
                val inspect = backupRepository.inspectBackup(rawJson)
                selectedConflictMode = ImportConflictMode.MERGE_KEEP_EXISTING
                pendingImport = PendingBackupImport(rawJson = rawJson, inspect = inspect)
                statusMessage = null
            } catch (e: BackupValidationException) {
                statusMessage = BackupStatusMessage(e.message ?: "备份校验失败", isError = true)
            } catch (e: Exception) {
                statusMessage = BackupStatusMessage("读取备份失败：${e.message ?: "未知错误"}", isError = true)
            } finally {
                isBusy = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.ink,
        modifier = modifier.testTag("settings_sheet"),
    ) {
        SettingsSheetContent(
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            onDismiss = onDismiss,
            onExportJsonClick = {
                if (!isBusy) {
                    isBusy = true
                    statusMessage = null
                    scope.launch {
                        try {
                            // Validate exactly the bytes we will write before asking for any destination.
                            jsonExport.bytes = withContext(Dispatchers.IO) { backupRepository.prepareJsonExport() }
                            exportJsonLauncher.launch("daily-hexagram-backup-${LocalDate.now()}.json")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            jsonExport.bytes = null
                            isBusy = false
                            statusMessage = BackupStatusMessage("未导出 JSON 备份：${e.message ?: "未知错误"}", isError = true)
                        }
                    }
                }
            },
            onExportMarkdownClick = {
                exportMarkdownLauncher.launch("daily-hexagram-journal-${LocalDate.now()}.md")
            },
            onImportJsonClick = {
                importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            isBusy = isBusy,
            statusMessage = statusMessage,
            reminderSettingsSection = reminderSettingsSection,
        )
    }

    pendingImport?.let { pending ->
        ImportBackupPreviewDialog(
            inspect = pending.inspect,
            selectedMode = selectedConflictMode,
            isBusy = isBusy,
            onSelectMode = { selectedConflictMode = it },
            onConfirm = {
                scope.launch {
                    isBusy = true
                    try {
                        val result = backupRepository.importBackup(
                            rawJson = pending.rawJson,
                            mode = selectedConflictMode,
                        )
                        pendingImport = null
                        onImportSuccess()
                        statusMessage = BackupStatusMessage(
                            "导入完成：新增 ${result.insertedCount} 条，" +
                                "补缺 ${result.mergedCount} 条，" +
                                "覆盖 ${result.overwrittenCount} 条",
                        )
                    } catch (e: Exception) {
                        pendingImport = null
                        statusMessage = BackupStatusMessage(
                            "导入失败：${e.message ?: "未知错误"}",
                            isError = true,
                        )
                    } finally {
                        isBusy = false
                    }
                }
            },
            onDismiss = {
                if (!isBusy) {
                    pendingImport = null
                }
            },
        )
    }
}

@Composable
internal fun SettingsSheetContent(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    onExportJsonClick: () -> Unit,
    onExportMarkdownClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    isBusy: Boolean = false,
    statusMessage: BackupStatusMessage? = null,
    reminderSettingsSection: @Composable () -> Unit = {},
) {
    val colors = XuanColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "偏好与数据",
                    color = colors.seal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "设置",
                    color = colors.ink,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    modifier = Modifier.semantics { heading() },
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_close_button"),
            ) {
                Icon(
                    imageVector = YiIcons.Close,
                    contentDescription = "关闭设置",
                    tint = colors.slate,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.paper,
            border = BorderStroke(1.dp, colors.line),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "外观主题",
                    color = colors.ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "支持宣纸浅色与夜墨深色阅读模式。",
                    color = colors.muted,
                    fontSize = 12.sp,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val isSelected = mode == themeMode
                        ThemeOptionRow(
                            label = mode.label,
                            subtitle = when (mode) {
                                ThemeMode.SYSTEM -> "随系统浅色 / 深色设置自动切换"
                                ThemeMode.LIGHT -> "宣纸暖白底色，适合日间阅读"
                                ThemeMode.DARK -> "夜墨深青底色，低眩光护眼"
                            },
                            selected = isSelected,
                            onClick = { onSelectThemeMode(mode) },
                            modifier = Modifier.testTag("settings_theme_${mode.name}"),
                        )
                    }
                }
            }
        }

        reminderSettingsSection()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.paper,
            border = BorderStroke(1.dp, colors.line),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "本地备份与导出",
                    color = colors.ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "全程零网络、零额外存储权限，通过系统文件选择器完成备份或归档。",
                    color = colors.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )

                OutlinedButton(
                    onClick = onExportJsonClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, colors.line),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_export_json"),
                ) {
                    Text(
                        text = "导出 JSON 备份",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                OutlinedButton(
                    onClick = onExportMarkdownClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, colors.line),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_export_markdown"),
                ) {
                    Text(
                        text = "导出 Markdown 手记",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Button(
                    onClick = onImportJsonClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.seal,
                        contentColor = colors.onSeal,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_import_json"),
                ) {
                    Text(
                        text = if (isBusy) "处理中…" else "导入 JSON 备份",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (statusMessage != null) {
                    Text(
                        text = statusMessage.text,
                        color = if (statusMessage.isError) colors.seal else colors.slate,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("settings_backup_status"),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = XuanColors
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) colors.chipSelectedBg else colors.surface)
            .border(
                width = 1.dp,
                color = if (selected) colors.chipSelectedBorder else colors.line,
                shape = shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = "$label，$subtitle"
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 5.dp else 1.5.dp,
                    color = if (selected) colors.seal else colors.muted,
                    shape = CircleShape,
                ),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                color = if (selected) colors.chipSelectedText else colors.ink,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
            Text(
                text = subtitle,
                color = colors.muted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
internal fun ImportBackupPreviewDialog(
    inspect: BackupInspectResult,
    selectedMode: ImportConflictMode,
    isBusy: Boolean,
    onSelectMode: (ImportConflictMode) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = XuanColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Text(
                text = "预览导入备份",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag("import_preview_dialog"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.recordBoxBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "共 ${inspect.total} 条记录",
                        color = colors.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "新增日期：${inspect.newDays} 天 · 冲突日期：${inspect.conflictDays} 天",
                        color = colors.slate,
                        fontSize = 13.sp,
                    )
                    if (inspect.skippedBlank > 0) {
                        Text(
                            text = "空白记录（将跳过）：${inspect.skippedBlank} 条",
                            color = colors.muted,
                            fontSize = 12.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "冲突处理方式",
                    color = colors.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                ImportConflictMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    ThemeOptionRow(
                        label = mode.label,
                        subtitle = when (mode) {
                            ImportConflictMode.MERGE_KEEP_EXISTING -> "保留已有卦象与非空手记，仅补全缺失字段"
                            ImportConflictMode.OVERWRITE_CONFLICTS -> "用备份记录替换同日期的本地记录"
                        },
                        selected = isSelected,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier.testTag("import_mode_${mode.name}"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.seal,
                    contentColor = colors.onSeal,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("import_confirm_button"),
            ) {
                Text(if (isBusy) "导入中…" else "确认导入")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("import_cancel_button"),
            ) {
                Text("取消", color = colors.slate)
            }
        },
    )
}

internal suspend fun writeTextToSafUri(
    context: Context,
    uri: Uri,
    content: String,
) = withContext(Dispatchers.IO) {
    val resolver: ContentResolver = context.contentResolver
    val stream = try {
        resolver.openOutputStream(uri, "wt") ?: resolver.openOutputStream(uri)
    } catch (_: Exception) {
        resolver.openOutputStream(uri)
    } ?: throw IOException("无法打开写入目标")

    stream.use { output ->
        output.write(content.toByteArray(StandardCharsets.UTF_8))
        output.flush()
    }
}

internal suspend fun readTextFromSafUri(
    context: Context,
    uri: Uri,
): String = withContext(Dispatchers.IO) {
    val resolver: ContentResolver = context.contentResolver
    val input = resolver.openInputStream(uri) ?: throw IOException("无法读取所选文件")
    input.use { BackupJsonFile.read(it) }
}
