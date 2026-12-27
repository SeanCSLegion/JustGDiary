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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.diaryOutlinedTextFieldColors
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.OssCredentials
import com.cov.justdiary.service.UpdateSource
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.PageHeader
import com.cov.justdiary.ui.components.SectionTitle
import com.cov.justdiary.ui.theme.Spacing
import java.io.File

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
    val updateController = remember(context) { SettingsUpdateController(context, scope) }
    val updaterState = updateController.state
    val updateSource = when (val update = updaterState) {
        is UpdaterUiState.Checking -> stringResource(R.string.update_source_checking)
        is UpdaterUiState.Downloading -> update.source?.let { updateSourceLabel(it) }
            ?: stringResource(R.string.update_source_unavailable)
        is UpdaterUiState.Current -> updateSourceLabel(update.source)
        is UpdaterUiState.Available -> updateSourceLabel(update.release.source)
        is UpdaterUiState.Ready -> updateSourceLabel(update.release.source)
        is UpdaterUiState.Failed -> stringResource(R.string.update_source_unavailable)
        UpdaterUiState.Idle -> stringResource(R.string.update_source_unchecked)
    }
    val mirrorCredentialsController = remember(context) { MirrorCredentialsController(context) }
    val mirrorAuthConfigured = mirrorCredentialsController.mirrorAuthConfigured
    var mirrorAuthDialogVisible by remember { mutableStateOf(false) }
    var exportPassphraseDialogVisible by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingInstallerFile by remember { mutableStateOf<File?>(null) }
    fun launchInstaller(file: File) {
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(updateController.installerUri(file), "application/vnd.android.package-archive")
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
                .onFailure { updateController.onInstallerLaunchFailed(it.message) }
        } else if (file != null) {
            updateController.onInstallPermissionRequired()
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

    LaunchedEffect(updateController) {
        updateController.observeWork()
    }

    // Importing an encrypted credential only changes the prefs file, not UiState.
    LaunchedEffect(state.alert) {
        mirrorCredentialsController.refresh()
    }

    val formats = remember(state.settings.appLanguage) {
        DateFormats.forContext(context, state.settings.appLanguage)
    }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsBody(
            state = state,
            formats = formats,
            actions = SettingsBodyActions(
                setLanguage = viewModel::setLanguage,
                setTheme = viewModel::setTheme,
                setWeekStart = viewModel::setWeekStart,
                setDynamicColor = viewModel::setDynamicColor,
                setAutoTime = viewModel::setAutoTime,
                onLocationPermissionRowClick = viewModel::onLocationPermissionRowClick,
                setShareShowTime = viewModel::setShareShowTime,
                setAllowHistoryEdit = viewModel::setAllowHistoryEdit,
                setRemindEnabled = viewModel::setRemindEnabled,
                onNotificationPermissionRowClick = viewModel::onNotificationPermissionRowClick,
                applyRemindTime = viewModel::applyRemindTime,
            ),
            updateEnabled = updaterState !is UpdaterUiState.Checking && updaterState !is UpdaterUiState.Downloading &&
                updaterState !is UpdaterUiState.Available && updaterState !is UpdaterUiState.Ready,
            updateStatus = when (val update = updaterState) {
                UpdaterUiState.Checking -> stringResource(R.string.update_checking)
                is UpdaterUiState.Downloading -> stringResource(R.string.update_progress, update.percent)
                is UpdaterUiState.Current -> stringResource(R.string.update_current)
                is UpdaterUiState.Available -> stringResource(R.string.update_available)
                is UpdaterUiState.Ready -> stringResource(R.string.update_ready_title)
                is UpdaterUiState.Failed -> stringResource(R.string.update_failed)
                UpdaterUiState.Idle -> ""
            },
            updateSource = updateSource,
            onCheckUpdate = updateController::checkForUpdate,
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
            initial = mirrorCredentialsController.load(),
            onDismiss = { mirrorAuthDialogVisible = false },
            onSave = { accessKeyId, accessKeySecret ->
                mirrorCredentialsController.save(accessKeyId, accessKeySecret)
                mirrorAuthDialogVisible = false
            },
            onClear = {
                mirrorCredentialsController.clear()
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
            onDismissRequest = { updateController.dismissAvailableUpdate() },
            title = { Text(stringResource(R.string.update_available_title, update.release.versionName)) },
            text = {
                Text(
                    if (update.release.notes.isBlank()) stringResource(R.string.update_release_notes_empty)
                    else update.release.notes,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    updateController.download(update.release)
                }) { Text(stringResource(R.string.update_download_install)) }
            },
            dismissButton = { TextButton(onClick = { updateController.dismissAvailableUpdate() }) { Text(stringResource(R.string.cancel)) } },
        )
        is UpdaterUiState.Ready -> AlertDialog(
            onDismissRequest = updateController::dismissDownloadResult,
            title = { Text(stringResource(R.string.update_ready_title)) },
            text = {
                Text(stringResource(R.string.update_ready_message, update.release.versionName))
            },
            confirmButton = { TextButton(onClick = {
                updateController.dismissDownloadResult()
                if (context.packageManager.canRequestPackageInstalls()) {
                    runCatching { launchInstaller(update.file) }
                        .onFailure { updateController.onInstallerLaunchFailed(it.message) }
                } else {
                    pendingInstallerFile = update.file
                    unknownSourcesLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            }) { Text(stringResource(R.string.update_open_installer)) } },
            dismissButton = { TextButton(onClick = updateController::dismissDownloadResult) { Text(stringResource(R.string.cancel)) } },
        )
        is UpdaterUiState.Failed -> AlertDialog(
            onDismissRequest = updateController::dismissDownloadResult,
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = { Text(update.message) },
            confirmButton = { TextButton(onClick = updateController::dismissDownloadResult) { Text(stringResource(R.string.ok)) } },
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
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(stringResource(R.string.update_mirror_auth_hint))
                OutlinedTextField(
                    colors = diaryOutlinedTextFieldColors(),
                    value = accessKeyId,
                    onValueChange = { accessKeyId = it },
                    label = { Text(stringResource(R.string.update_mirror_auth_key_id)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    colors = diaryOutlinedTextFieldColors(),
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

/**
 * [SettingsBody] 的交互回调。
 *
 * 把原先直接注入的 [SettingsViewModel] 换成回调，使 C2 的 Settings 静态截图 preview 可以用
 * 纯内存状态渲染同一套真实页面（不创建 ViewModel / 数据库 / 权限 / 网络）；生产
 * [SettingsScreen] 仍把每一项逐一委托给 ViewModel，行为不变。
 */
internal class SettingsBodyActions(
    val setLanguage: (String) -> Unit = {},
    val setTheme: (String) -> Unit = {},
    val setWeekStart: (String) -> Unit = {},
    val setDynamicColor: (Boolean) -> Unit = {},
    val setAutoTime: (Boolean) -> Unit = {},
    val onLocationPermissionRowClick: () -> Unit = {},
    val setShareShowTime: (Boolean) -> Unit = {},
    val setAllowHistoryEdit: (Boolean) -> Unit = {},
    val setRemindEnabled: (Boolean) -> Unit = {},
    val onNotificationPermissionRowClick: () -> Unit = {},
    val applyRemindTime: (Int, Int) -> Unit = { _, _ -> },
)

@Composable
internal fun SettingsBody(
    state: SettingsUiState,
    formats: DateFormats,
    actions: SettingsBodyActions,
    updateEnabled: Boolean,
    updateStatus: String,
    onCheckUpdate: () -> Unit,
    mirrorAuthConfigured: Boolean,
    onEditMirrorAuth: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    updateSource: String = "",
    initiallyAdvancedExpanded: Boolean = false,
) {
    var remindPickerVisible by remember { mutableStateOf(false) }
    // C6.5：更新源诊断与镜像凭证收进可折叠的「高级」；默认收起，展开态可跨配置变更恢复。
    var advancedExpanded by rememberSaveable { mutableStateOf(initiallyAdvancedExpanded) }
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
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.card),
            horizontalArrangement = Arrangement.spacedBy(Spacing.card),
        ) {
        // ---------------------------------------------------------- 通用
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_general),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                MenuRow(
                    icon = SettingsIcons.language,
                    title = stringResource(R.string.settings_language),
                    sub = null,
                    value = languageLabel(settings.appLanguage),
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_lang_system), settings.appLanguage == AppSettings.LANGUAGE_SYSTEM) { actions.setLanguage(AppSettings.LANGUAGE_SYSTEM) },
                        MenuOption(stringResource(R.string.settings_lang_zh), settings.appLanguage == AppSettings.LANGUAGE_ZH) { actions.setLanguage(AppSettings.LANGUAGE_ZH) },
                        MenuOption(stringResource(R.string.settings_lang_en), settings.appLanguage == AppSettings.LANGUAGE_EN) { actions.setLanguage(AppSettings.LANGUAGE_EN) },
                    ),
                )
                RowDivider()
                MenuRow(
                    icon = SettingsIcons.theme,
                    title = stringResource(R.string.settings_theme),
                    sub = null,
                    value = themeLabel(settings.themeMode),
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_theme_system), settings.themeMode == AppSettings.THEME_SYSTEM) { actions.setTheme(AppSettings.THEME_SYSTEM) },
                        MenuOption(stringResource(R.string.settings_theme_light), settings.themeMode == AppSettings.THEME_LIGHT) { actions.setTheme(AppSettings.THEME_LIGHT) },
                        MenuOption(stringResource(R.string.settings_theme_dark), settings.themeMode == AppSettings.THEME_DARK) { actions.setTheme(AppSettings.THEME_DARK) },
                    ),
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.dynamicColor,
                    title = stringResource(R.string.settings_dynamic_color),
                    sub = stringResource(R.string.settings_dynamic_color_sub),
                    checked = settings.dynamicColor,
                    onCheckedChange = actions.setDynamicColor,
                )
            }
        }

        // ---------------------------------------------------------- 时间
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_time),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                MenuRow(
                    icon = SettingsIcons.weekStart,
                    title = stringResource(R.string.settings_week_start),
                    sub = null,
                    value = if (settings.weekStart == AppSettings.WEEK_START_SUNDAY) {
                        stringResource(R.string.settings_week_sunday)
                    } else {
                        stringResource(R.string.settings_week_monday)
                    },
                    options = listOf(
                        MenuOption(stringResource(R.string.settings_week_monday), settings.weekStart != AppSettings.WEEK_START_SUNDAY) { actions.setWeekStart(AppSettings.WEEK_START_MONDAY) },
                        MenuOption(stringResource(R.string.settings_week_sunday), settings.weekStart == AppSettings.WEEK_START_SUNDAY) { actions.setWeekStart(AppSettings.WEEK_START_SUNDAY) },
                    ),
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.autoTime,
                    title = stringResource(R.string.settings_auto_time),
                    sub = stringResource(R.string.settings_auto_time_sub),
                    checked = settings.autoTime,
                    onCheckedChange = actions.setAutoTime,
                )
            }
        }

        // ---------------------------------------------------------- 隐私
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_privacy),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                ValueRow(
                    icon = SettingsIcons.locationPermission,
                    title = stringResource(R.string.settings_loc_permission),
                    sub = stringResource(R.string.settings_loc_permission_sub),
                    value = locationPermissionLabel(state.locationPermission),
                    onClick = actions.onLocationPermissionRowClick,
                )
                RowDivider()
                SwitchRow(
                    icon = SettingsIcons.autoTime,
                    title = stringResource(R.string.settings_share_time),
                    sub = null,
                    checked = settings.shareShowTime,
                    onCheckedChange = actions.setShareShowTime,
                )
            }
        }

        // ---------------------------------------------------------- 日记
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_diary),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                SwitchRow(
                    icon = SettingsIcons.historyEdit,
                    title = stringResource(R.string.settings_history_edit),
                    sub = stringResource(R.string.settings_history_edit_sub),
                    checked = settings.allowHistoryEdit,
                    onCheckedChange = actions.setAllowHistoryEdit,
                )
            }
        }

        // ---------------------------------------------------------- 提醒
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_remind),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                SwitchRow(
                    icon = SettingsIcons.reminder,
                    title = stringResource(R.string.settings_remind_enabled),
                    sub = stringResource(R.string.settings_remind_enabled_sub),
                    checked = settings.remindEnabled,
                    onCheckedChange = actions.setRemindEnabled,
                )
                if (settings.remindEnabled) {
                    RowDivider()
                    ValueRow(
                        icon = SettingsIcons.remindTime,
                        title = stringResource(R.string.settings_remind_time),
                        sub = null,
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
                        onClick = actions.onNotificationPermissionRowClick,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 数据
        item {
            SettingsCard {
                SectionTitle(
                    text = stringResource(R.string.settings_section_data),
                    modifier = Modifier.padding(horizontal = Spacing.lg),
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
                    subMaxLines = 3,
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
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                ValueRow(
                    icon = SettingsIcons.about,
                    title = stringResource(R.string.update_check),
                    sub = updateStatus.takeIf { it.isNotBlank() },
                    value = state.appVersion,
                    enabled = updateEnabled,
                    onClick = onCheckUpdate,
                )
                RowDivider()
                ExpandableRow(
                    icon = SettingsIcons.advanced,
                    title = stringResource(R.string.settings_advanced),
                    sub = stringResource(R.string.settings_advanced_sub),
                    expanded = advancedExpanded,
                    onClick = { advancedExpanded = !advancedExpanded },
                )
                if (advancedExpanded) {
                    RowDivider()
                    ValueRow(
                        icon = SettingsIcons.about,
                        title = stringResource(R.string.update_source_title),
                        sub = null,
                        value = updateSource.ifBlank { stringResource(R.string.update_source_unchecked) },
                        enabled = false,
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
    }

    if (remindPickerVisible) {
        ReminderTimeDialog(
            initialHour = settings.remindHour,
            initialMinute = settings.remindMinute,
            onDismiss = { remindPickerVisible = false },
            onConfirm = { hour, minute ->
                remindPickerVisible = false
                actions.applyRemindTime(hour, minute)
            },
        )
    }
}
