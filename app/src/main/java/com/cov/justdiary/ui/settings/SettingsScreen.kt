package com.cov.justdiary.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.R
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.ui.components.LocalBottomDockClearance
import com.cov.justdiary.ui.theme.JustDiaryEasing
import com.cov.justdiary.ui.theme.JustDiaryMotion
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.rememberReduceMotion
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
 * | `Menu` 弹菜单选值 | 带预览 tile 的圆角底部单选面板，选择后立即生效 |
 * | 滚轮 `Picker` / `DatePicker` 选提醒时刻 | Material 3 Vibrant TimePicker 底部面板（跟随设备 12/24 小时制） |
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
            updateEnabled = updaterState !is UpdaterUiState.Checking &&
                updaterState !is UpdaterUiState.Downloading &&
                updaterState !is UpdaterUiState.Available &&
                updaterState !is UpdaterUiState.Ready,
            updateStatus = when (val update = updaterState) {
                UpdaterUiState.Checking -> stringResource(R.string.update_checking)
                is UpdaterUiState.Downloading -> stringResource(R.string.update_progress, update.percent)
                is UpdaterUiState.Current -> stringResource(R.string.update_current)
                is UpdaterUiState.Available -> stringResource(R.string.update_available)
                is UpdaterUiState.Ready -> stringResource(R.string.update_ready_title)
                is UpdaterUiState.Failed -> stringResource(R.string.update_failed)
                UpdaterUiState.Idle -> ""
            },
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
        is UpdaterUiState.Available -> UpdateAvailableSheet(
            versionName = update.release.versionName,
            currentVersion = state.appVersion,
            releaseNotes = update.release.notes,
            onDismiss = { updateController.dismissAvailableUpdate() },
            onDownload = { updateController.download(update.release) },
        )
        is UpdaterUiState.Ready -> UpdateReadyDialog(
            versionName = update.release.versionName,
            onDismiss = updateController::dismissDownloadResult,
            onInstall = {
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
            },
        )
        is UpdaterUiState.Failed -> UpdateFailedDialog(
            message = update.message,
            onDismiss = updateController::dismissDownloadResult,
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
) {
    var remindPickerVisible by remember { mutableStateOf(false) }
    val settings = state.settings
    val scheme = MaterialTheme.colorScheme
    val expressive = LocalJustDiaryExpressiveColors.current
    // Settings 是根导航里主动铺到状态栏下的页面（AppTab.drawsBehindStatusBar）：
    // Hero 背景全宽出血，只有内容消费 safeDrawing 顶部 inset；其余卡片随滚动从状态栏下方经过。
    val heroTopInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomDockClearance = LocalBottomDockClearance.current
    val reduceMotion = rememberReduceMotion()
    val locationValueColors = when (state.locationPermission) {
        LocationPermissionState.NONE -> scheme.surfaceContainerHigh to scheme.onSurface
        LocationPermissionState.EXACT -> scheme.primaryContainer to scheme.onPrimaryContainer
        LocationPermissionState.FUZZY -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        LocationPermissionState.DENIED, LocationPermissionState.SERVICES_OFF ->
            scheme.errorContainer to scheme.onErrorContainer
    }
    val languageOptions = listOf(
        MenuOption(
            label = stringResource(R.string.settings_lang_system),
            selected = settings.appLanguage == AppSettings.LANGUAGE_SYSTEM,
            onSelect = { actions.setLanguage(AppSettings.LANGUAGE_SYSTEM) },
            supportingText = stringResource(R.string.settings_lang_system_sub),
            visual = OptionVisual.LanguageSystem,
        ),
        MenuOption(
            label = stringResource(R.string.settings_lang_zh),
            selected = settings.appLanguage == AppSettings.LANGUAGE_ZH,
            onSelect = { actions.setLanguage(AppSettings.LANGUAGE_ZH) },
            supportingText = stringResource(R.string.settings_lang_zh_sub),
            visual = OptionVisual.LanguageZh,
        ),
        MenuOption(
            label = stringResource(R.string.settings_lang_en),
            selected = settings.appLanguage == AppSettings.LANGUAGE_EN,
            onSelect = { actions.setLanguage(AppSettings.LANGUAGE_EN) },
            supportingText = stringResource(R.string.settings_lang_en_sub),
            visual = OptionVisual.LanguageEn,
        ),
    )
    val themeOptions = listOf(
        MenuOption(
            label = stringResource(R.string.settings_theme_system),
            selected = settings.themeMode == AppSettings.THEME_SYSTEM,
            onSelect = { actions.setTheme(AppSettings.THEME_SYSTEM) },
            supportingText = stringResource(R.string.settings_theme_system_sub),
            visual = OptionVisual.ThemeSystem,
        ),
        MenuOption(
            label = stringResource(R.string.settings_theme_light),
            selected = settings.themeMode == AppSettings.THEME_LIGHT,
            onSelect = { actions.setTheme(AppSettings.THEME_LIGHT) },
            supportingText = stringResource(R.string.settings_theme_light_sub),
            visual = OptionVisual.ThemeLight,
        ),
        MenuOption(
            label = stringResource(R.string.settings_theme_dark),
            selected = settings.themeMode == AppSettings.THEME_DARK,
            onSelect = { actions.setTheme(AppSettings.THEME_DARK) },
            supportingText = stringResource(R.string.settings_theme_dark_sub),
            visual = OptionVisual.ThemeDark,
        ),
    )
    val weekOptions = listOf(
        MenuOption(
            label = stringResource(R.string.settings_week_monday),
            selected = settings.weekStart != AppSettings.WEEK_START_SUNDAY,
            onSelect = { actions.setWeekStart(AppSettings.WEEK_START_MONDAY) },
            supportingText = stringResource(R.string.settings_week_monday_sub),
            visual = OptionVisual.WeekMonday,
        ),
        MenuOption(
            label = stringResource(R.string.settings_week_sunday),
            selected = settings.weekStart == AppSettings.WEEK_START_SUNDAY,
            onSelect = { actions.setWeekStart(AppSettings.WEEK_START_SUNDAY) },
            supportingText = stringResource(R.string.settings_week_sunday_sub),
            visual = OptionVisual.WeekSunday,
        ),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(expressive.page),
        // 内容可以从悬浮底栏下方经过；只在滚动末端留出让最后一张卡完整露出的空间。
        contentPadding = PaddingValues(bottom = bottomDockClearance + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsHero(topInset = heroTopInset)
        }

        // ---------------------------------------------------------- 通用
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Quiet) {
                    SettingsSectionPill(stringResource(R.string.settings_section_general))
                    MenuRow(
                        icon = SettingsIcons.language,
                        title = stringResource(R.string.settings_language),
                        sub = null,
                        value = languageLabel(settings.appLanguage),
                        options = languageOptions,
                    )
                    SettingsRowDivider()
                    MenuRow(
                        icon = SettingsIcons.theme,
                        title = stringResource(R.string.settings_theme),
                        sub = null,
                        value = themeLabel(settings.themeMode),
                        options = themeOptions,
                        iconContainer = scheme.secondaryContainer,
                        iconContent = scheme.onSecondaryContainer,
                    )
                    DynamicColorTile(
                        checked = settings.dynamicColor,
                        onCheckedChange = actions.setDynamicColor,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 时间
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Time) {
                    SettingsSectionPill(stringResource(R.string.settings_section_time))
                    MenuRow(
                        icon = SettingsIcons.weekStart,
                        title = stringResource(R.string.settings_week_start),
                        sub = null,
                        value = if (settings.weekStart == AppSettings.WEEK_START_SUNDAY) {
                            stringResource(R.string.settings_week_sunday)
                        } else {
                            stringResource(R.string.settings_week_monday)
                        },
                        options = weekOptions,
                    )
                    SettingsRowDivider()
                    SwitchRow(
                        icon = SettingsIcons.autoTime,
                        title = stringResource(R.string.settings_auto_time),
                        sub = stringResource(R.string.settings_auto_time_sub),
                        checked = settings.autoTime,
                        onCheckedChange = actions.setAutoTime,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 隐私
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Quiet) {
                    SettingsSectionPill(stringResource(R.string.settings_section_privacy))
                    ValueRow(
                        icon = SettingsIcons.locationPermission,
                        title = stringResource(R.string.settings_loc_permission),
                        sub = stringResource(R.string.settings_loc_permission_sub),
                        value = locationPermissionLabel(state.locationPermission),
                        valueContainer = locationValueColors.first,
                        valueContent = locationValueColors.second,
                        onClick = actions.onLocationPermissionRowClick,
                    )
                    SettingsRowDivider()
                    SwitchRow(
                        icon = SettingsIcons.shareTime,
                        title = stringResource(R.string.settings_share_time),
                        sub = null,
                        checked = settings.shareShowTime,
                        onCheckedChange = actions.setShareShowTime,
                        iconContainer = scheme.tertiaryContainer,
                        iconContent = scheme.onTertiaryContainer,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 日记
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Diary) {
                    SettingsSectionPill(stringResource(R.string.settings_section_diary))
                    SwitchRow(
                        icon = SettingsIcons.historyEdit,
                        title = stringResource(R.string.settings_history_edit),
                        sub = stringResource(R.string.settings_history_edit_sub),
                        checked = settings.allowHistoryEdit,
                        onCheckedChange = actions.setAllowHistoryEdit,
                    )
                }
            }
        }

        // ---------------------------------------------------------- 提醒
        item {
            val tone = if (settings.remindEnabled) SettingsCardTone.Reminder else SettingsCardTone.Quiet
            SettingsCardSlot {
                ExpressiveSettingsCard(tone = tone, animateTone = true) {
                    SettingsSectionPill(stringResource(R.string.settings_section_remind))
                    SwitchRow(
                        icon = SettingsIcons.reminder,
                        title = stringResource(R.string.settings_remind_enabled),
                        sub = stringResource(R.string.settings_remind_enabled_sub),
                        checked = settings.remindEnabled,
                        onCheckedChange = actions.setRemindEnabled,
                    )
                    AnimatedVisibility(
                        visible = settings.remindEnabled,
                        enter = settingsRevealEnter(reduceMotion),
                        exit = settingsRevealExit(reduceMotion),
                    ) {
                        Column {
                            ReminderTimeTile(
                                value = formats.timeOf(settings.remindHour, settings.remindMinute),
                                onClick = { remindPickerVisible = true },
                            )
                            AnimatedVisibility(
                                visible = !state.notificationsGranted,
                                enter = settingsRevealEnter(reduceMotion),
                                exit = settingsRevealExit(reduceMotion),
                            ) {
                                ValueRow(
                                    icon = SettingsIcons.notificationPermission,
                                    title = stringResource(R.string.settings_notif_permission),
                                    sub = stringResource(R.string.settings_notif_permission_sub),
                                    value = stringResource(R.string.settings_notif_off),
                                    valueContainer = scheme.secondaryContainer,
                                    valueContent = scheme.onSecondaryContainer,
                                    onClick = actions.onNotificationPermissionRowClick,
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------- 数据
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Data) {
                    SettingsSectionPill(stringResource(R.string.settings_section_data))
                    ValueRow(
                        icon = SettingsIcons.storage,
                        title = stringResource(R.string.settings_storage),
                        sub = stringResource(
                            R.string.settings_storage_total,
                            formatBytes(state.storage.totalBytes),
                        ),
                        value = "",
                        enabled = false,
                    )
                    SettingsDataActions(onExport = onExport, onImport = onImport)
                }
            }
        }

        // ---------------------------------------------------------- 关于
        item {
            SettingsCardSlot {
                ExpressiveSettingsCard(SettingsCardTone.Quiet) {
                    SettingsSectionPill(stringResource(R.string.settings_section_about))
                    ValueRow(
                        icon = SettingsIcons.update,
                        title = stringResource(R.string.update_check),
                        sub = updateStatus.takeIf { it.isNotBlank() },
                        value = state.appVersion,
                        enabled = updateEnabled,
                        onClick = onCheckUpdate,
                        iconContainer = scheme.tertiaryContainer,
                        iconContent = scheme.onTertiaryContainer,
                    )
                    SettingsRowDivider()
                    ValueRow(
                        icon = SettingsIcons.mirror,
                        title = stringResource(R.string.update_mirror_auth_title),
                        sub = stringResource(R.string.update_mirror_auth_sub),
                        value = if (mirrorAuthConfigured) {
                            stringResource(R.string.update_mirror_auth_configured)
                        } else {
                            stringResource(R.string.update_mirror_auth_not_configured)
                        },
                        onClick = onEditMirrorAuth,
                        iconContainer = scheme.secondaryContainer,
                        iconContent = scheme.onSecondaryContainer,
                    )
                }
            }
        }

        item {
            SettingsFooter(Modifier.padding(horizontal = 16.dp))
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

/**
 * 设置卡内条件行的统一展开/收起节奏。
 *
 * 行出现在开关下方，所以从顶部展开、向顶部收起；颜色由
 * `ExpressiveSettingsCard(animateTone = true)` 同步过渡。reduce-motion 直接落终态。
 */
private fun settingsRevealEnter(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) {
        EnterTransition.None
    } else {
        expandVertically(
            animationSpec = tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            animationSpec = tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard),
        )
    }

private fun settingsRevealExit(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) {
        ExitTransition.None
    } else {
        shrinkVertically(
            animationSpec = tween(JustDiaryMotion.DefaultMs, easing = JustDiaryEasing.Standard),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(JustDiaryMotion.FastMs, easing = JustDiaryEasing.Standard),
        )
    }

@Composable
private fun SettingsCardSlot(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}
