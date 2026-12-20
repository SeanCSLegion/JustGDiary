package com.cov.justdiary.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.BackupStats
import com.cov.justdiary.data.ImportMode
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.StorageUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 设置页的界面状态。
 *
 * 文案**不在这里解析**：这里只给结构化结果（枚举 / 数字），由 Composable 用
 * `stringResource` 渲染。这样 ViewModel 与资源解耦，也能在 JVM 上断言状态迁移。
 */
data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val locationPermission: LocationPermissionState = LocationPermissionState.NONE,
    val notificationsGranted: Boolean = false,
    /** 正在进行的耗时操作（导出 / 导入），非空时界面盖一层进度。 */
    val busy: BusyKind? = null,
    /** 一次性的结果提示；Composable 弹出后调用 [SettingsViewModel.consumeAlert]。 */
    val alert: SettingsAlert? = null,
    /** 导入方式确认对话框是否展开（对应 iOS 的 `confirmationDialog`）。 */
    val importModePromptVisible: Boolean = false,
    /** 选中的备份带有加密的镜像凭证，需要先输入备份口令。 */
    val importCredentialPromptVisible: Boolean = false,
    /** 选中的备份是否带有加密的镜像凭证（决定要不要显示口令框）。 */
    val pendingImportHasEncryptedCredentials: Boolean = false,
    /** 已选好、等待用户选导入方式的备份文件。 */
    val pendingImport: File? = null,
    /** 版本号（"关于"卡片）。 */
    val appVersion: String = "",
    /** 数据库 / 图片 / 备份占用。 */
    val storage: StorageUsage = StorageUsage(),
    /**
     * 启动序列失败（开库 / 迁移）。非空时界面上盖一层显式错误态，而不是展示"空日记本"。
     *
     * 文案由 Composable 用资源渲染；这里只收一个技术细节（异常 message）供诊断。
     */
    val startupError: String? = null,
)

/**
 * 定位权限在设置页的五种状态。
 *
 * - [NONE]：还没申请过（或刚被拒绝、系统仍允许再问）；
 * - [EXACT] / [FUZZY]：已授权；
 * - [DENIED]：永久拒绝，只能去应用设置；
 * - [SERVICES_OFF]：有权限但系统定位服务关闭。
 */
enum class LocationPermissionState { NONE, EXACT, FUZZY, DENIED, SERVICES_OFF }

/** 耗时操作类型（文案：`settings_export_busy` / `settings_import_busy`）。 */
enum class BusyKind { EXPORT, IMPORT }

/** 结果提示（标题/正文由 Composable 用资源拼）。 */
sealed interface SettingsAlert {
    data object ExportFailed : SettingsAlert

    data class ImportFailed(val message: String? = null) : SettingsAlert

    /** `settings_import_success_title` + `settings_import_success_msg`（+ 恢复设置那一行）。 */
    data class ImportSucceeded(val stats: BackupStats) : SettingsAlert

}

/** 需要 Activity 参与的请求（权限、跳系统设置）。 */
sealed interface SettingsUiEvent {
    data object RequestLocationPermission : SettingsUiEvent

    data object RequestNotificationPermission : SettingsUiEvent

    data object OpenAppSettings : SettingsUiEvent

    /** 打开系统的定位服务开关。 */
    data object OpenLocationSettings : SettingsUiEvent
}

/**
 * 设置页的 ViewModel。对应 iOS `ViewModels/SettingsViewModel.swift`。
 *
 * ## 与 iOS 的两处结构性差异（都是 Android 的平台事实）
 *
 * 1. **权限申请必须回到 Activity**：iOS 的 `CLLocationManager.requestWhenInUseAuthorization`
 *    可以在任意地方调；Android 必须走 `ActivityResultLauncher`。因此这里只发
 *    [SettingsUiEvent]，由 Composable 持有 launcher 执行，结果再回到 [onLocationPermissionResult] /
 *    [onNotificationPermissionResult]。
 * 2. **文件选择/保存用 SAF**：iOS 用 `ShareLink` + `UIDocumentPicker`；Android 用
 *    `ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`，拿到 `content://` Uri 后
 *    由 [exportTo] / [stageImport] 落盘处理。
 *
 * 所有写设置的动作都走 [com.cov.justdiary.app.AppSettingsApplier.commit]，
 * 因此"改了设置要连带做什么"始终由纯函数 `SettingsEffects.effectsOf` 决定，不散在各处。
 */
class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val applier = container.appSettingsApplier
    private val settings = container.settings
    private val repository = container.repository
    private val locationService = container.locationService

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val eventChannel = Channel<SettingsUiEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    /**
     * 设置写入串行化。
     *
     * 原来每个 setter 在启动协程前就 `settings.load` 出 old，再整体 `save(new)`；
     * 快速连点两个开关时，两次 transform 可能都基于同一份旧值，最后一个覆盖前一个。
     * 现在把"读 old → transform → commit"整段放进同一把锁，后一个一定看到前一个的结果。
     */
    private val writeMutex = Mutex()
    /** Only held in memory while the passphrase dialog is moving into the import. */
    private var pendingImportPassphrase: String? = null
    private var pendingImportMode: ImportMode? = null

    init {
        _state.value = _state.value.copy(
            settings = settings.load(),
            appVersion = applier.appVersion(),
        )
    }

    /**
     * 进程启动序列（开库 / 迁移 / 索引 / 排提醒）。由 `MainActivity` 调一次。
     *
     * 开库 / 迁移失败不再静默吞掉 —— 写入 [SettingsUiState.startupError]，
     * `MainActivity` 显示"数据读取失败 + 重试"，避免用户看到空日记本后误操作。
     */
    suspend fun bootstrap() {
        val result = runCatching { applier.bootstrap() }
        val error = result.exceptionOrNull()
        if (error != null) {
            Log.app.e("启动序列失败：${error.message}", error)
            _state.value = _state.value.copy(
                startupError = error.message ?: error::class.java.simpleName,
            )
            return
        }
        _state.value = _state.value.copy(startupError = null)
        refreshSettings()
        refreshStatus()
    }

    /** 回到前台：重排提醒 + 刷新权限状态。对应 iOS 的 `didBecomeActive` 分支。 */
    suspend fun onForeground() {
        applier.onForeground()
        refreshStatus()
    }

    /** 重新从存储读设置（对应 iOS `refreshSettings`）。 */
    fun refreshSettings() {
        _state.value = _state.value.copy(settings = settings.load())
    }

    /** 用户是否已经拒绝过一次定位权限（用于区分"未申请"与"永久拒绝"）。 */
    private var locationDeniedOnce: Boolean = settings.locationPermissionDenied

    /**
     * 重新探测定位/通知权限状态。
     *
     * 用户拒绝过一次后显示「已拒绝」并引导去系统设置：Android 无法可靠区分"普通拒绝"
     * 与"永久拒绝"，而插入地点的 Snackbar 会用 Activity 的 rationale 做更细的判断。
     */
    suspend fun refreshStatus() {
        val permission = when {
            !locationService.isAuthorized() ->
                if (locationDeniedOnce) LocationPermissionState.DENIED else LocationPermissionState.NONE

            !locationService.isLocationEnabled() -> LocationPermissionState.SERVICES_OFF
            locationService.isPrecise() -> LocationPermissionState.EXACT
            else -> LocationPermissionState.FUZZY
        }
        if (locationService.isAuthorized()) {
            locationDeniedOnce = false
            settings.locationPermissionDenied = false
        }
        val granted = container.reminderScheduler.canPostNotifications()
        val storage = runCatching {
            withContext(Dispatchers.IO) {
                StorageUsage.measure(container.appContext, repository.imagesDir)
            }
        }.getOrDefault(StorageUsage())
        _state.value = _state.value.copy(
            locationPermission = permission,
            notificationsGranted = granted,
            storage = storage,
        )
    }

    // ------------------------------------------------------------------ 各设置项

    fun setTheme(mode: String) = update(transform = { it.copy(themeMode = mode) })

    fun setLanguage(language: String) = update(transform = { it.copy(appLanguage = language) })

    fun setWeekStart(value: String) = update(transform = { it.copy(weekStart = value) })

    fun setAutoTime(value: Boolean) = update(transform = { it.copy(autoTime = value) })

    fun setDynamicColor(value: Boolean) = update(transform = { it.copy(dynamicColor = value) })

    fun setAllowHistoryEdit(value: Boolean) = update(transform = { it.copy(allowHistoryEdit = value) })

    /** 分享长图是否显示时间（只影响分享图）。 */
    fun setShareShowTime(value: Boolean) = update(transform = { it.copy(shareShowTime = value) })

    fun setRemindEnabled(value: Boolean) {
        val wasEnabled = _state.value.settings.remindEnabled
        update(
            transform = { it.copy(remindEnabled = value) },
            onOutcome = {
                if (value && !wasEnabled && !_state.value.notificationsGranted) {
                    eventChannel.trySend(SettingsUiEvent.RequestNotificationPermission)
                }
            },
        )
    }

    fun applyRemindTime(hour: Int, minute: Int) = update(
        transform = {
            it.copy(remindHour = hour.coerceIn(0, 23), remindMinute = minute.coerceIn(0, 59))
        },
    )

    /** 点"定位权限"行：未申请就申请；永久拒绝/已授权去应用设置；定位服务关闭去系统定位设置。 */
    fun onLocationPermissionRowClick() {
        when (_state.value.locationPermission) {
            LocationPermissionState.NONE -> eventChannel.trySend(SettingsUiEvent.RequestLocationPermission)
            LocationPermissionState.SERVICES_OFF -> eventChannel.trySend(SettingsUiEvent.OpenLocationSettings)
            else -> eventChannel.trySend(SettingsUiEvent.OpenAppSettings)
        }
    }

    /** 点"通知权限"行：直接申请（拒绝过之后用户在系统设置里改，不再反复弹）。 */
    fun onNotificationPermissionRowClick() {
        eventChannel.trySend(SettingsUiEvent.RequestNotificationPermission)
    }

    fun onLocationPermissionResult(granted: Boolean) {
        locationDeniedOnce = !granted
        settings.locationPermissionDenied = !granted
        viewModelScope.launch {
            // 界面会在下一次 onResume 时用实时 rationale 再刷新一次；这里先按"还能再问"处理。
            refreshStatus()
            if (!granted) Log.location.w("用户未授予定位权限")
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            refreshStatus()
            if (granted) {
                container.reminderScheduler.rearm()
            }
        }
    }

    // ------------------------------------------------------------------ 备份

    /**
     * 导出备份到用户选定的位置。
     *
     * iOS 是"先生成到临时目录，再 `ShareLink` 分享"；Android 走 SAF 的"创建文档"，
     * 因此这里生成后直接写进目标 Uri（少一次用户操作，行为等价）。
     */
    fun exportTo(
        context: Context,
        target: Uri,
        includeSettings: Boolean,
        credentialPassphrase: String? = null,
    ) {
        if (_state.value.busy != null) return
        _state.value = _state.value.copy(busy = BusyKind.EXPORT)
        viewModelScope.launch {
            val result = runCatching {
                val source = container.backupService.exportBackup(includeSettings, credentialPassphrase)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(target, "wt")?.use { out ->
                        source.inputStream().use { it.copyTo(out) }
                    } ?: error("无法写入所选位置")
                }
                source.delete()
            }
            _state.value = _state.value.copy(
                busy = null,
                alert = if (result.isFailure) SettingsAlert.ExportFailed else _state.value.alert,
            )
            result.onFailure { Log.backup.e("导出失败：${it.message}") }
        }
    }

    /** 用户从 SAF 选完文件：先把内容拷进缓存，再弹"导入方式"。 */
    fun stageImport(context: Context, source: Uri) {
        if (_state.value.busy != null) return
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val target = File(context.cacheDir, "jdiary_import_${System.currentTimeMillis()}.jdiary")
                    context.contentResolver.openInputStream(source)?.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    } ?: error("无法读取所选文件")
                    target
                }.getOrNull()
            }
            if (file == null) {
                _state.value = _state.value.copy(alert = SettingsAlert.ImportFailed())
                return@launch
            }
            val hasEncryptedCredentials = withContext(Dispatchers.IO) {
                runCatching { container.backupService.hasEncryptedMirrorCredentials(file) }.getOrDefault(false)
            }
            pendingImportPassphrase = null
            pendingImportMode = null
            _state.value = _state.value.copy(
                pendingImport = file,
                pendingImportHasEncryptedCredentials = hasEncryptedCredentials,
                importModePromptVisible = true,
                importCredentialPromptVisible = false,
            )
        }
    }

    fun cancelImportPrompt() {
        pendingImportPassphrase = null
        pendingImportMode = null
        _state.value = _state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = false,
            pendingImportHasEncryptedCredentials = false,
            pendingImport = null,
        )
    }

    /** 选好导入方式；带凭证的备份先问备份口令，再继续导入。 */
    fun onImportModeChosen(mode: ImportMode) {
        if (!_state.value.importModePromptVisible) return
        if (!_state.value.pendingImportHasEncryptedCredentials) {
            runImport(mode)
            return
        }
        pendingImportMode = mode
        _state.value = _state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = true,
        )
    }

    /** 传 `null` 表示不解密（只导入日记与设置，不恢复镜像凭证）。 */
    fun submitImportCredentialPassphrase(passphrase: String?) {
        val mode = pendingImportMode ?: return
        pendingImportPassphrase = passphrase?.takeIf { it.isNotBlank() }
        pendingImportMode = null
        _state.value = _state.value.copy(importCredentialPromptVisible = false)
        runImport(mode)
    }

    /** 执行导入（对应 iOS `runImport(mode:)`）。 */
    fun runImport(mode: ImportMode) {
        val file = _state.value.pendingImport
        val credentialPassphrase = pendingImportPassphrase
        pendingImportPassphrase = null
        pendingImportMode = null
        _state.value = _state.value.copy(
            importModePromptVisible = false,
            importCredentialPromptVisible = false,
            pendingImportHasEncryptedCredentials = false,
            pendingImport = null,
        )
        if (file == null || _state.value.busy != null) return
        val old = settings.load()
        _state.value = _state.value.copy(busy = BusyKind.IMPORT)
        viewModelScope.launch {
            val result = runCatching {
                container.backupService.importBackup(file, mode, credentialPassphrase)
            }
            file.delete()
            result.onSuccess { stats ->
                runCatching {
                    val protected = withContext(Dispatchers.IO) { container.editorDrafts.referencedImageSources() }
                    repository.cleanupOrphanImages(protected)
                }.onFailure { Log.db.w("恢复后清理孤儿图片失败：${it.message}") }
                val restored = stats.restoredSettings
                if (restored == null) {
                    container.reminderScheduler.rearm()
                    _state.value = _state.value.copy(
                        busy = null,
                        settings = settings.load(),
                        alert = SettingsAlert.ImportSucceeded(stats),
                    )
                    return@onSuccess
                }

                runCatching { applier.applyImported(old, restored) }
                    .onFailure { Log.app.e("导入后应用设置失败：${it.message}") }
                _state.value = _state.value.copy(settings = settings.load())

                _state.value = _state.value.copy(
                    busy = null,
                    settings = settings.load(),
                    alert = SettingsAlert.ImportSucceeded(stats),
                )
            }
            result.onFailure { error ->
                Log.backup.e("导入失败：${error.message}")
                _state.value = _state.value.copy(
                    busy = null,
                    alert = SettingsAlert.ImportFailed(error.message),
                )
            }
        }
    }

    fun consumeAlert() {
        _state.value = _state.value.copy(alert = null)
    }

    // ------------------------------------------------------------------ 内部

    /**
     * 保存一项设置并执行副作用。所有 setter 都收敛到这里，保证：
     * 旧值一定是从**存储里读到的当前值**（而不是界面可能过期的副本）。
     */
    private fun update(
        transform: (AppSettings) -> AppSettings,
        onOutcome: () -> Unit = {},
    ) {
        viewModelScope.launch {
            writeMutex.withLock {
                val old = settings.load()
                val new = transform(old)
                if (new == old) {
                    _state.value = _state.value.copy(settings = old)
                    return@withLock
                }
                _state.value = _state.value.copy(settings = new)
                runCatching { applier.commit(old, new) }
                    .onFailure { Log.app.e("应用设置失败：${it.message}") }
                _state.value = _state.value.copy(settings = settings.load())
                onOutcome()
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(container) }
        }
    }
}
