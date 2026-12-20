package com.cov.justdiary.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.GitHubReleaseUpdater
import com.cov.justdiary.service.OssCredentialStore
import com.cov.justdiary.service.OssCredentials
import com.cov.justdiary.service.ReleaseDownloadWorker
import com.cov.justdiary.service.UpdateSource
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.components.SectionTitle
import com.cov.justdiary.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.io.File

private sealed interface UpdaterUiState {
    data object Idle : UpdaterUiState
    data object Checking : UpdaterUiState
    data class Current(val source: UpdateSource) : UpdaterUiState
    data class Downloading(val percent: Int = 0, val source: UpdateSource? = null) : UpdaterUiState
    data class Available(val release: GitHubReleaseUpdater.Release) : UpdaterUiState
    data class Ready(val file: File, val release: GitHubReleaseUpdater.Release) : UpdaterUiState
    data class Failed(val message: String) : UpdaterUiState
}

/**
 * 设置页。对应 iOS `Views/Settings/SettingsView.swift`。
 *
 * 设置按**通用 / 时间 / 隐私 / 日记 / 提醒 / 数据 / 关于**分组；
 * 隐私卡常驻定位权限与分享时间，提醒关掉就不显示时间行。
 *
 * ## 与 iOS 的差异（都是平台事实，不是取舍）
 *
 * | iOS | Android |
 * | --- | --- |
 * | `Menu` 弹菜单选值 | 带单选标记的圆角对话框 |
 * | 滚轮 `Picker` 选小时 | 24 小时列表对话框（显示设备时间格式） |
 * | 滚轮 `DatePicker` 选提醒时刻 | Material 3 [TimePicker]（跟随设备 12/24 小时制） |
 * | `UIDocumentPicker` + `ShareLink` | SAF：`CreateDocument` 导出 / `OpenDocument` 导入 |
 * | 权限随时可申请 | 权限申请必须回到 Activity，故经 [SettingsViewModel.events] 转一手 |
 * | 主题切换重建整树 | 主题/动态取色由 `MainActivity` 观察同一个 ViewModel 直接生效 |
 *
 * 额外多一行 **动态取色**（Android 专有，Q4 已确认），不进入 `settingsJson`。
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as JustDiaryApplication).container
    }
    // 与 MainActivity 取到的是同一个实例（同一个 ViewModelStore + 默认 key）
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val updater = remember(context) { GitHubReleaseUpdater(context.applicationContext) }
    var updaterState by remember { mutableStateOf<UpdaterUiState>(UpdaterUiState.Idle) }
    var terminalWorkId by remember { mutableStateOf<String?>(null) }
    val mirrorCredentialStore = remember(context) { OssCredentialStore(context.applicationContext) }
    var mirrorAuthConfigured by remember { mutableStateOf(mirrorCredentialStore.load() != null) }
    var mirrorAuthDialogVisible by remember { mutableStateOf(false) }
    var exportPassphraseDialogVisible by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    fun dismissDownloadResult() {
        terminalWorkId?.let { context.getSharedPreferences("release_download", android.content.Context.MODE_PRIVATE)
            .edit().putString("dismissed_work_id", it).apply() }
        terminalWorkId = null
        updaterState = UpdaterUiState.Idle
    }
    var pendingInstallerFile by remember { mutableStateOf<File?>(null) }
    fun launchInstaller(file: File) {
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(updater.installerUri(file), "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }
    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val file = pendingInstallerFile
        pendingInstallerFile = null
        if (file != null && context.packageManager.canRequestPackageInstalls()) {
            runCatching { launchInstaller(file) }
                .onFailure { updaterState = UpdaterUiState.Failed(it.message ?: "Could not open Android installer") }
        } else if (file != null) {
            updaterState = UpdaterUiState.Failed(context.getString(R.string.update_install_permission_required))
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.onLocationPermissionResult(result.values.any { it })
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MIME_BACKUP),
    ) { uri ->
        if (uri != null) {
            viewModel.exportTo(
                context,
                uri,
                includeSettings = true,
                credentialPassphrase = pendingExportPassphrase,
            )
        }
        pendingExportPassphrase = null
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.stageImport(context, uri)
    }

    LaunchedEffect(viewModel) {
        viewModel.refreshStatus()
        viewModel.events.collect { event ->
            when (event) {
                SettingsUiEvent.RequestLocationPermission ->
                    locationLauncher.launch(container.locationService.requiredPermissions())

                SettingsUiEvent.RequestNotificationPermission ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }

                SettingsUiEvent.OpenAppSettings ->
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )

                SettingsUiEvent.OpenLocationSettings ->
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        }
    }

    LaunchedEffect(context, updater) {
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(ReleaseDownloadWorker.UNIQUE_WORK).collect { infos ->
            val work = infos.firstOrNull() ?: return@collect
            val dismissedWorkId = context.getSharedPreferences("release_download", android.content.Context.MODE_PRIVATE)
                .getString("dismissed_work_id", null)
            if (work.id.toString() == dismissedWorkId && work.state.isFinished) return@collect
            when (work.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED -> {
                    val size = work.progress.getLong(ReleaseDownloadWorker.KEY_SIZE, 0L)
                    val downloaded = work.progress.getLong(ReleaseDownloadWorker.KEY_DOWNLOADED, 0L)
                    val percent = if (size > 0) (downloaded * 100 / size).toInt().coerceIn(0, 100) else 0
                    val progressSource = work.progress.getString(ReleaseDownloadWorker.KEY_SOURCE)?.let { name ->
                        UpdateSource.entries.firstOrNull { it.name == name }
                    }
                    val previousSource = (updaterState as? UpdaterUiState.Downloading)?.source
                    updaterState = UpdaterUiState.Downloading(percent, progressSource ?: previousSource)
                }
                WorkInfo.State.SUCCEEDED -> {
                    terminalWorkId = work.id.toString()
                    val path = work.outputData.getString(ReleaseDownloadWorker.KEY_FILE) ?: return@collect
                    val release = runCatching { ReleaseDownloadWorker.releaseFrom(work.outputData) }
                        .getOrNull() ?: return@collect
                    updaterState = UpdaterUiState.Ready(File(path), release)
                }
                WorkInfo.State.FAILED -> {
                    terminalWorkId = work.id.toString()
                    updaterState = UpdaterUiState.Failed(
                        work.outputData.getString(ReleaseDownloadWorker.KEY_ERROR) ?: "APK verification failed",
                    )
                }
                WorkInfo.State.CANCELLED -> if (updaterState is UpdaterUiState.Downloading) updaterState = UpdaterUiState.Idle
            }
        }
    }

    // Importing an encrypted credential only changes the prefs file, not UiState.
    LaunchedEffect(state.alert) {
        mirrorAuthConfigured = mirrorCredentialStore.load() != null
    }

    val formats = remember(state.settings.appLanguage) {
        DateFormats.forContext(context, state.settings.appLanguage)
    }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsBody(
            state = state,
            formats = formats,
            viewModel = viewModel,
            updateEnabled = updaterState !is UpdaterUiState.Checking && updaterState !is UpdaterUiState.Downloading &&
                updaterState !is UpdaterUiState.Available && updaterState !is UpdaterUiState.Ready,
            updateStatus = when (val update = updaterState) {
                UpdaterUiState.Checking -> stringResource(R.string.update_checking)
                is UpdaterUiState.Downloading -> {
                    val progress = stringResource(R.string.update_progress, update.percent)
                    if (update.source == null) progress
                    else "$progress · ${stringResource(R.string.update_source_line, updateSourceLabel(update.source))}"
                }
                is UpdaterUiState.Current ->
                    "${stringResource(R.string.update_current)} · ${stringResource(R.string.update_source_line, updateSourceLabel(update.source))}"
                is UpdaterUiState.Available ->
                    "${stringResource(R.string.update_available)} · ${stringResource(R.string.update_source_line, updateSourceLabel(update.release.source))}"
                is UpdaterUiState.Ready ->
                    "${stringResource(R.string.update_available)} · ${stringResource(R.string.update_source_line, updateSourceLabel(update.release.source))}"
                is UpdaterUiState.Failed -> stringResource(R.string.update_failed)
                UpdaterUiState.Idle -> ""
            },
            onCheckUpdate = {
                updaterState = UpdaterUiState.Checking
                scope.launch {
                    updaterState = runCatching { updater.check() }
                        .fold(
                            onSuccess = { result ->
                                when (result) {
                                    is GitHubReleaseUpdater.CheckResult.UpToDate -> UpdaterUiState.Current(result.source)
                                    is GitHubReleaseUpdater.CheckResult.Available -> UpdaterUiState.Available(result.release)
                                }
                            },
                            onFailure = { UpdaterUiState.Failed(it.message ?: "Update check failed") },
                        )
                }
            },
            mirrorAuthConfigured = mirrorAuthConfigured,
            onEditMirrorAuth = { mirrorAuthDialogVisible = true },
            onExport = {
                if (mirrorAuthConfigured) {
                    exportPassphraseDialogVisible = true
                } else {
                    pendingExportPassphrase = null
                    exportLauncher.launch(defaultBackupFileName())
                }
            },
            onImport = { importLauncher.launch(arrayOf("*/*")) },
        )
        state.busy?.let { BusyOverlay(it) }
    }

    state.alert?.let { alert ->
        SettingsAlertDialog(alert = alert, onDismiss = viewModel::consumeAlert)
    }

    if (mirrorAuthDialogVisible) {
        MirrorAuthDialog(
            initial = mirrorCredentialStore.load(),
            onDismiss = { mirrorAuthDialogVisible = false },
            onSave = { accessKeyId, accessKeySecret ->
                mirrorCredentialStore.save(accessKeyId, accessKeySecret)
                mirrorAuthConfigured = true
                mirrorAuthDialogVisible = false
            },
            onClear = {
                mirrorCredentialStore.clear()
                mirrorAuthConfigured = false
                mirrorAuthDialogVisible = false
            },
        )
    }

    if (exportPassphraseDialogVisible) {
        ExportBackupDialog(
            onDismiss = { exportPassphraseDialogVisible = false },
            onConfirm = { passphrase ->
                pendingExportPassphrase = passphrase
                exportPassphraseDialogVisible = false
                exportLauncher.launch(defaultBackupFileName())
            },
        )
    }

    when (val update = updaterState) {
        is UpdaterUiState.Available -> AlertDialog(
            onDismissRequest = { updaterState = UpdaterUiState.Idle },
            title = { Text(stringResource(R.string.update_available_title, update.release.versionName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.update_source_line, updateSourceLabel(update.release.source)))
                    Text(
                        if (update.release.notes.isBlank()) stringResource(R.string.update_release_notes_empty)
                        else update.release.notes,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    updaterState = UpdaterUiState.Downloading(source = update.release.source)
                    val request = OneTimeWorkRequestBuilder<ReleaseDownloadWorker>()
                        .setInputData(ReleaseDownloadWorker.input(update.release))
                        .build()
                    WorkManager.getInstance(context).enqueueUniqueWork(
                        ReleaseDownloadWorker.UNIQUE_WORK, ExistingWorkPolicy.KEEP, request,
                    )
                }) { Text(stringResource(R.string.update_download_install)) }
            },
            dismissButton = { TextButton(onClick = { updaterState = UpdaterUiState.Idle }) { Text(stringResource(R.string.cancel)) } },
        )
        is UpdaterUiState.Ready -> AlertDialog(
            onDismissRequest = ::dismissDownloadResult,
            title = { Text(stringResource(R.string.update_ready_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.update_ready_message,
                        update.release.versionName,
                        updateSourceLabel(update.release.source),
                    ),
                )
            },
            confirmButton = { TextButton(onClick = {
                dismissDownloadResult()
                if (context.packageManager.canRequestPackageInstalls()) {
                    runCatching { launchInstaller(update.file) }
                        .onFailure { updaterState = UpdaterUiState.Failed(it.message ?: "Could not open Android installer") }
                } else {
                    pendingInstallerFile = update.file
                    unknownSourcesLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            }) { Text(stringResource(R.string.update_open_installer)) } },
            dismissButton = { TextButton(onClick = ::dismissDownloadResult) { Text(stringResource(R.string.cancel)) } },
        )
        is UpdaterUiState.Failed -> AlertDialog(
            onDismissRequest = ::dismissDownloadResult,
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = { Text(update.message) },
            confirmButton = { TextButton(onClick = ::dismissDownloadResult) { Text(stringResource(R.string.ok)) } },
        )
        else -> Unit
    }


    if (state.importModePromptVisible) {
        ImportModeDialog(
            onSkip = { viewModel.onImportModeChosen(ImportMode.SKIP) },
            onOverwrite = { viewModel.onImportModeChosen(ImportMode.OVERWRITE) },
            onDismiss = viewModel::cancelImportPrompt,
        )
    }
    if (state.importCredentialPromptVisible) {
        ImportCredentialPassphraseDialog(
            onDismiss = viewModel::cancelImportPrompt,
            onSkip = { viewModel.submitImportCredentialPassphrase(null) },
            onConfirm = viewModel::submitImportCredentialPassphrase,
        )
    }
}

@Composable
private fun updateSourceLabel(source: UpdateSource): String = stringResource(
    when (source) {
        UpdateSource.MIRROR -> R.string.update_source_mirror
        UpdateSource.GITHUB -> R.string.update_source_github
    },
)

@Composable
private fun MirrorAuthDialog(
    initial: OssCredentials?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onClear: () -> Unit,
) {
    var accessKeyId by remember(initial) { mutableStateOf(initial?.accessKeyId.orEmpty()) }
    var accessKeySecret by remember(initial) { mutableStateOf(initial?.accessKeySecret.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_mirror_auth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.update_mirror_auth_hint))
                OutlinedTextField(
                    value = accessKeyId,
                    onValueChange = { accessKeyId = it },
                    label = { Text(stringResource(R.string.update_mirror_auth_key_id)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = accessKeySecret,
                    onValueChange = { accessKeySecret = it },
                    label = { Text(stringResource(R.string.update_mirror_auth_key_secret)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (initial != null) {
                    TextButton(onClick = onClear) {
                        Text(stringResource(R.string.update_mirror_auth_clear))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(accessKeyId, accessKeySecret) },
                enabled = accessKeyId.isNotBlank() && accessKeySecret.isNotBlank(),
            ) { Text(stringResource(R.string.update_mirror_auth_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

// ---------------------------------------------------------------------- 页面主体

@Composable
private fun SettingsBody(
    state: SettingsUiState,
    formats: DateFormats,
    viewModel: SettingsViewModel,
    updateEnabled: Boolean,
    updateStatus: String,
    onCheckUpdate: () -> Unit,
    mirrorAuthConfigured: Boolean,
    onEditMirrorAuth: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    var remindPickerVisible by remember { mutableStateOf(false) }
    val settings = state.settings
    // 手机设置维持单列顺序，横屏仍可滚动浏览。
    val columns = LocalAdaptiveLayout.current.settingsColumns

    // ⚠️ 页头放在网格**外面**：原来它是网格里一个跨列 item，网格的 16dp contentPadding
    // 与 PageHeader 自己的 16dp 内边距叠成了 32dp，再加上网格的 12dp 顶边距 ——
    // 实测「设置」标题在 32dp/72dp，而「搜索」「足迹」在 16dp/60dp（用户反馈：顶部不一致）。
    Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(title = stringResource(R.string.settings_title))
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Spacing.page,
                end = Spacing.page,
                top = 0.dp,
                // 底栏在 RootScreen 的 Scaffold 里、**参与布局**（不是 iOS 那种浮条），
                // 内容已经被 innerPadding 抬到它之上，这里只需要一点呼吸空间（规范 §4）。
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.card),
            horizontalArrangement = Arrangement.spacedBy(Spacing.card),
        ) {
        // ---------------------------------------------------------- 通用
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_general),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                MenuRow(
                    icon = SettingsIcons.language,
                    title = stringResource(R.string.settings_language),
                    sub = stringResource(R.string.settings_language_sub),
                    value = languageLabel(settings.appLanguage),
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_lang_system), settings.appLanguage == AppSettings.LANGUAGE_SYSTEM) { viewModel.setLanguage(AppSettings.LANGUAGE_SYSTEM) },
                        MenuOption(stringResource(R.string.settings_lang_zh), settings.appLanguage == AppSettings.LANGUAGE_ZH) { viewModel.setLanguage(AppSettings.LANGUAGE_ZH) },
                        MenuOption(stringResource(R.string.settings_lang_en), settings.appLanguage == AppSettings.LANGUAGE_EN) { viewModel.setLanguage(AppSettings.LANGUAGE_EN) },
                    ),
                )
                RowDivider()
                MenuRow(
                    icon = SettingsIcons.theme,
                    title = stringResource(R.string.settings_theme),
                    sub = stringResource(R.string.settings_theme_sub),
                    value = themeLabel(settings.themeMode),
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_theme_system), settings.themeMode == AppSettings.THEME_SYSTEM) { viewModel.setTheme(AppSettings.THEME_SYSTEM) },
                        MenuOption(stringResource(R.string.settings_theme_light), settings.themeMode == AppSettings.THEME_LIGHT) { viewModel.setTheme(AppSettings.THEME_LIGHT) },
                        MenuOption(stringResource(R.string.settings_theme_dark), settings.themeMode == AppSettings.THEME_DARK) { viewModel.setTheme(AppSettings.THEME_DARK) },
                    ),
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.dynamicColor,
                    title = stringResource(R.string.settings_dynamic_color),
                    sub = stringResource(R.string.settings_dynamic_color_sub),
                    checked = settings.dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor,
                )
            }
        }

        // ---------------------------------------------------------- 时间
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_time),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                MenuRow(
                    icon = SettingsIcons.weekStart,
                    title = stringResource(R.string.settings_week_start),
                    sub = stringResource(R.string.settings_week_start_sub),
                    value = if (settings.weekStart == AppSettings.WEEK_START_SUNDAY) {
                        stringResource(R.string.settings_week_sunday)
                    } else {
                        stringResource(R.string.settings_week_monday)
                    },
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_week_monday), settings.weekStart != AppSettings.WEEK_START_SUNDAY) { viewModel.setWeekStart(AppSettings.WEEK_START_MONDAY) },
                        MenuOption(stringResource(R.string.settings_week_sunday), settings.weekStart == AppSettings.WEEK_START_SUNDAY) { viewModel.setWeekStart(AppSettings.WEEK_START_SUNDAY) },
                    ),
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.autoTime,
                    title = stringResource(R.string.settings_auto_time),
                    sub = stringResource(R.string.settings_auto_time_sub),
                    checked = settings.autoTime,
                    onCheckedChange = viewModel::setAutoTime,
                )
            }
        }

        // ---------------------------------------------------------- 隐私
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_privacy),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                ValueRow(
                    icon = SettingsIcons.locationPermission,
                    title = stringResource(R.string.settings_loc_permission),
                    sub = stringResource(R.string.settings_loc_permission_sub),
                    value = locationPermissionLabel(state.locationPermission),
                    onClick = viewModel::onLocationPermissionRowClick,
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.autoTime,
                    title = stringResource(R.string.settings_share_time),
                    sub = stringResource(R.string.settings_share_time_sub),
                    checked = settings.shareShowTime,
                    onCheckedChange = viewModel::setShareShowTime,
                )
            }
        }

        // ---------------------------------------------------------- 日记
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_diary),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SwitchRow(
                    icon = SettingsIcons.historyEdit,
                    title = stringResource(R.string.settings_history_edit),
                    sub = stringResource(R.string.settings_history_edit_sub),
                    checked = settings.allowHistoryEdit,
                    onCheckedChange = viewModel::setAllowHistoryEdit,
                )
            }
        }

        // ---------------------------------------------------------- 提醒
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_remind),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SwitchRow(
                    icon = SettingsIcons.reminder,
                    title = stringResource(R.string.settings_remind_enabled),
                    sub = stringResource(R.string.settings_remind_enabled_sub),
                    checked = settings.remindEnabled,
                    onCheckedChange = viewModel::setRemindEnabled,
                )
                if (settings.remindEnabled) {
                    RowDivider()
                    ValueRow(
                        icon = SettingsIcons.remindTime,
                        title = stringResource(R.string.settings_remind_time),
                        sub = stringResource(R.string.settings_remind_time_sub),
                        value = formats.timeOf(settings.remindHour, settings.remindMinute),
                        onClick = { remindPickerVisible = true },
                    )
                }
                if (settings.remindEnabled && !state.notificationsGranted) {
                    RowDivider()
                    ValueRow(
                        icon = SettingsIcons.notificationPermission,
                        title = stringResource(R.string.settings_notif_permission),
                        sub = stringResource(R.string.settings_notif_permission_sub),
                        value = stringResource(R.string.settings_notif_off),
                        onClick = viewModel::onNotificationPermissionRowClick,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 数据
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_data),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                // 存储占用；孤儿图片由启动时后台清理。
                val storage = state.storage
                ValueRow(
                    icon = SettingsIcons.storage,
                    title = stringResource(R.string.settings_storage),
                    sub = stringResource(
                        R.string.settings_storage_sub,
                        formatBytes(storage.databaseBytes),
                        formatBytes(storage.imagesBytes),
                        formatBytes(storage.backupBytes),
                    ),
                    value = stringResource(R.string.settings_storage_total, formatBytes(storage.totalBytes)),
                    enabled = false,
                )
                RowDivider()
                ValueRow(
                    icon = SettingsIcons.export,
                    title = stringResource(R.string.settings_export),
                    sub = stringResource(R.string.settings_export_sub),
                    value = "",
                    onClick = onExport,
                )
                RowDivider()
                ValueRow(
                    icon = SettingsIcons.import,
                    title = stringResource(R.string.settings_import),
                    sub = stringResource(R.string.settings_import_sub),
                    value = "",
                    onClick = onImport,
                )
            }
        }

        // ---------------------------------------------------------- 关于
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_about),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                ValueRow(
                    icon = SettingsIcons.about,
                    title = stringResource(R.string.settings_version),
                    sub = null,
                    value = state.appVersion,
                    enabled = updateEnabled,
                    onClick = onCheckUpdate,
                    actionLabel = stringResource(R.string.update_check),
                    status = updateStatus,
                )
                RowDivider()
                ValueRow(
                    icon = SettingsIcons.about,
                    title = stringResource(R.string.update_mirror_auth_title),
                    sub = stringResource(R.string.update_mirror_auth_sub),
                    value = if (mirrorAuthConfigured) {
                        stringResource(R.string.update_mirror_auth_configured)
                    } else {
                        stringResource(R.string.update_mirror_auth_not_configured)
                    },
                    onClick = onEditMirrorAuth,
                )
            }
        }
    }
    }

    if (remindPickerVisible) {
        ReminderTimeDialog(
            initialHour = settings.remindHour,
            initialMinute = settings.remindMinute,
            onDismiss = { remindPickerVisible = false },
            onConfirm = { hour, minute ->
                remindPickerVisible = false
                viewModel.applyRemindTime(hour, minute)
            },
        )
    }
}
