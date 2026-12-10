package io.github.mossener.dailyhexagram.reminder

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PendingReminderKind {
    MORNING,
    EVENING,
}

private data class TimePreset(val hour: Int, val minute: Int) {
    fun format(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

private val MORNING_PRESETS = listOf(
    TimePreset(7, 30),
    TimePreset(8, 0),
    TimePreset(8, 30),
    TimePreset(9, 0),
)

private val EVENING_PRESETS = listOf(
    TimePreset(20, 30),
    TimePreset(21, 0),
    TimePreset(21, 30),
    TimePreset(22, 0),
)

@Composable
fun ReminderSettingsSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val repository = remember(appContext) { ReminderPreferencesRepository(appContext) }
    val scope = rememberCoroutineScope()
    val preferences by repository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = ReminderPreferences(),
    )

    var permissionGranted by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(appContext))
    }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var pendingKind by remember { mutableStateOf<PendingReminderKind?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = NotificationHelper.hasNotificationPermission(appContext)
                permissionGranted = nowGranted
                if (nowGranted) {
                    showPermissionRationale = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val enableMorning: (ReminderPreferences) -> Unit = { currentPrefs ->
        scope.launch {
            repository.setMorningEnabled(true)
            ReminderScheduler.scheduleMorning(
                context = appContext,
                hour = currentPrefs.morningHour,
                minute = currentPrefs.morningMinute,
            )
        }
    }

    val enableEvening: (ReminderPreferences) -> Unit = { currentPrefs ->
        scope.launch {
            repository.setEveningEnabled(true)
            ReminderScheduler.scheduleEvening(
                context = appContext,
                hour = currentPrefs.eveningHour,
                minute = currentPrefs.eveningMinute,
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        val requested = pendingKind
        pendingKind = null
        if (granted) {
            showPermissionRationale = false
            when (requested) {
                PendingReminderKind.MORNING -> enableMorning(preferences)
                PendingReminderKind.EVENING -> enableEvening(preferences)
                null -> Unit
            }
        } else {
            showPermissionRationale = true
        }
    }

    ReminderSettingsSectionContent(
        preferences = preferences,
        showPermissionRationale = showPermissionRationale,
        onToggleMorning = { enabled ->
            if (!enabled) {
                scope.launch {
                    repository.setMorningEnabled(false)
                    ReminderScheduler.cancelMorning(appContext)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(appContext)
            ) {
                pendingKind = PendingReminderKind.MORNING
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                showPermissionRationale = false
                enableMorning(preferences)
            }
        },
        onSelectMorningTime = { hour, minute ->
            scope.launch {
                repository.setMorningTime(hour, minute)
                if (preferences.morningEnabled) {
                    ReminderScheduler.scheduleMorning(appContext, hour, minute)
                }
            }
        },
        onToggleEvening = { enabled ->
            if (!enabled) {
                scope.launch {
                    repository.setEveningEnabled(false)
                    ReminderScheduler.cancelEvening(appContext)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(appContext)
            ) {
                pendingKind = PendingReminderKind.EVENING
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                showPermissionRationale = false
                enableEvening(preferences)
            }
        },
        onSelectEveningTime = { hour, minute ->
            scope.launch {
                repository.setEveningTime(hour, minute)
                if (preferences.eveningEnabled) {
                    ReminderScheduler.scheduleEvening(appContext, hour, minute)
                }
            }
        },
        onDismissRationale = { showPermissionRationale = false },
        onOpenNotificationSettings = { openAppNotificationSettings(context) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReminderSettingsSectionContent(
    preferences: ReminderPreferences,
    showPermissionRationale: Boolean,
    onToggleMorning: (Boolean) -> Unit,
    onSelectMorningTime: (Int, Int) -> Unit,
    onToggleEvening: (Boolean) -> Unit,
    onSelectEveningTime: (Int, Int) -> Unit,
    onDismissRationale: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingKind by remember { mutableStateOf<PendingReminderKind?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "本地提醒（默认关闭）",
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "仅在本地定时检测：今日已起卦或已记手记时自动静默跳过，不打扰。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )

        if (showPermissionRationale) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_permission_rationale"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "需要通知权限以发送本地提醒",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "通知仅用于本机按时提醒起卦与写手记，全程离线且可随时关闭。请在系统设置中开启通知权限。",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        TextButton(onClick = onDismissRationale) {
                            Text("暂不开启")
                        }
                        OutlinedButton(onClick = onOpenNotificationSettings) {
                            Text("去系统设置")
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                ReminderToggleItem(
                    title = "晨起起卦提醒",
                    subtitle = "今日尚未起卦时于 ${formatTime(preferences.morningHour, preferences.morningMinute)} 提醒",
                    checked = preferences.morningEnabled,
                    onCheckedChange = onToggleMorning,
                    switchTag = "reminder_morning_switch",
                    selectedHour = preferences.morningHour,
                    selectedMinute = preferences.morningMinute,
                    presets = MORNING_PRESETS,
                    onSelectPreset = onSelectMorningTime,
                    onOpenCustomPicker = { editingKind = PendingReminderKind.MORNING },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                ReminderToggleItem(
                    title = "晚间手记提醒",
                    subtitle = "今日尚未记录感悟或自评时于 ${formatTime(preferences.eveningHour, preferences.eveningMinute)} 提醒",
                    checked = preferences.eveningEnabled,
                    onCheckedChange = onToggleEvening,
                    switchTag = "reminder_evening_switch",
                    selectedHour = preferences.eveningHour,
                    selectedMinute = preferences.eveningMinute,
                    presets = EVENING_PRESETS,
                    onSelectPreset = onSelectEveningTime,
                    onOpenCustomPicker = { editingKind = PendingReminderKind.EVENING },
                )
            }
        }
    }

    val activeEdit = editingKind
    if (activeEdit != null) {
        val initialHour = if (activeEdit == PendingReminderKind.MORNING) {
            preferences.morningHour
        } else {
            preferences.eveningHour
        }
        val initialMinute = if (activeEdit == PendingReminderKind.MORNING) {
            preferences.morningMinute
        } else {
            preferences.eveningMinute
        }
        val pickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { editingKind = null },
            title = {
                Text(
                    text = if (activeEdit == PendingReminderKind.MORNING) "设置晨起提醒时间" else "设置晚间提醒时间",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (activeEdit == PendingReminderKind.MORNING) {
                            onSelectMorningTime(pickerState.hour, pickerState.minute)
                        } else {
                            onSelectEveningTime(pickerState.hour, pickerState.minute)
                        }
                        editingKind = null
                    },
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingKind = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String,
    selectedHour: Int,
    selectedMinute: Int,
    presets: List<TimePreset>,
    onSelectPreset: (Int, Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .testTag(switchTag)
                    .semantics { contentDescription = title },
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            presets.forEach { preset ->
                val isSelected = selectedHour == preset.hour && selectedMinute == preset.minute
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPreset(preset.hour, preset.minute) },
                    label = {
                        Text(
                            text = preset.format(),
                            fontSize = 12.sp,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
            val matchesPreset = presets.any { it.hour == selectedHour && it.minute == selectedMinute }
            FilterChip(
                selected = !matchesPreset,
                onClick = onOpenCustomPicker,
                label = {
                    Text(
                        text = if (matchesPreset) "自定义" else "自定义 ${formatTime(selectedHour, selectedMinute)}",
                        fontSize = 12.sp,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}

private fun formatTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
