package com.cov.justdiary.ui.diary

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cov.justdiary.JustDiaryApplication
import com.cov.justdiary.app.AppForeground
import com.cov.justdiary.R
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.ui.components.locPrecisionLabelFor
import com.cov.justdiary.data.DiaryProgress
import com.cov.justdiary.data.ShareLayout
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.service.DateFormats
import com.cov.justdiary.service.LocationCaptureResult
import com.cov.justdiary.service.ShareIntents
import androidx.compose.ui.graphics.asImageBitmap
import com.cov.justdiary.ui.theme.isDarkTheme
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * 日记页宿主：**一个页面、两种形态**。对应 iOS `Views/Diary/DiaryPageView.swift`。
 *
 * 阅读态渲染 [DiaryReadScreen]，编辑态渲染 [EditorScreen]；两者的状态都来自同一个
 * [DiaryPageViewModel]，因此"阅读 → 点片段 → 编辑 → 保存 → 回到阅读"是一条链，
 * 不存在两个页面互相推送的栈（与 iOS 的 `isRead` 切换一致）。
 *
 * 与 iOS 的差异（平台事实）：
 * - 分享长图用 `Intent.ACTION_SEND`（`ShareIntents`），iOS 用 `ShareLink`；
 * - 系统返回使用 `PredictiveBackHandler`，日记页会随手势位移、缩放并显露下层页面；
 *   编辑态仍由 ViewModel 决定是否回阅读态或显示放弃确认。
 */
@Composable
fun DiaryPageScreen(
    dayKey: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onDataChanged: () -> Unit = {},
    /**
     * 进入时直接开写（首页当日面板的「写日记 / 继续写日记」走这条）。
     *
     * iOS 的 `openEditor(dayKey)` 就是这样：面板按钮直接进编辑器，不是先进阅读页再点一次。
     * 只有当天可写时才生效（[DiaryPageViewModel.enterWrite] 自己会再判一次）。
     */
    startInWrite: Boolean = false,
    /**
     * 设置版本号（设置页保存一次 +1）。
     *
     * 本页要跟着刷新的是**"今天"**：`dayStartHour` 改了之后，"今天"可能变成另一天，
     * 而本页的 `todayKey` 是在 [DiaryPageViewModel.open] 时算好并一直存着的 ——
     * 不刷新的话，用户改完换日时刻回来，保存时的跨日判定用的是**旧规则**（少一次确认）。
     */
    settingsVersion: Int = 0,
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as JustDiaryApplication).container
    }
    // 页面级 ViewModelStore。以前 key 每天一个但 owner 是 Activity，
    // 翻 30 天就在 Activity 里留下 30 个 VM；关闭页面时把整个 store 清掉。
    val pageOwner = remember(dayKey) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(pageOwner) {
        onDispose { pageOwner.viewModelStore.clear() }
    }
    val viewModel: DiaryPageViewModel = viewModel(
        viewModelStoreOwner = pageOwner,
        key = "diary:${dayKey.orEmpty()}",
        factory = DiaryPageViewModel.factory(container),
    )
    val state by viewModel.state.collectAsState()
    // 编辑器有没有未保存内容 —— 由编辑器上报，返回键据此决定是否二次确认
    var editorDirty by remember { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    // 编辑器的把手：顶栏动作与返回键都要用它，因此放在页面级（随 loadToken 重建）。
    val editorActions = remember(state.loadToken) { EditorActions() }

    // 插入地点时的权限申请：Android 必须从 Activity 的结果通道发起，因此放在宿主。
    // 编辑器调用 suspend 的 captureLocation 时，如果未授权就在这里挂起，等用户选择后继续。
    val locationPermissions = remember(container) { container.locationService.requiredPermissions() }
    var permissionContinuation by remember { mutableStateOf<CancellableContinuation<Boolean>?>(null) }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }
    val activity = remember(context) { context.findActivity() }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it }
        permissionDeniedPermanently = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        val continuation = permissionContinuation
        permissionContinuation = null
        if (continuation?.isActive == true) continuation.resume(granted)
    }
    suspend fun ensureLocationPermission(): Boolean {
        if (container.locationService.isAuthorized()) return true
        return suspendCancellableCoroutine { continuation ->
            permissionContinuation = continuation
            continuation.invokeOnCancellation {
                if (permissionContinuation === continuation) permissionContinuation = null
            }
            locationPermissionLauncher.launch(locationPermissions)
        }
    }
    // 权限检查通过（且定位服务已开）才让编辑器放临时「定位中」卡。
    val checkLocationAccess: suspend () -> LocationCaptureResult? = {
        if (!ensureLocationPermission()) {
            if (permissionDeniedPermanently) {
                LocationCaptureResult.PermissionPermanentlyDenied
            } else {
                LocationCaptureResult.PermissionDenied
            }
        } else if (!container.locationService.isLocationEnabled()) {
            LocationCaptureResult.ServicesOff
        } else {
            null
        }
    }
    val captureLocation: suspend () -> LocationCaptureResult = {
        viewModel.captureLocationCard()
    }
    val openAppSettings: () -> Unit = {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
    }
    val openLocationSettings: () -> Unit = {
        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    LaunchedEffect(dayKey) {
        // 配置变更（深色/字号/分屏）后 Compose 会重跑这个 effect，但同一个
        // ViewModel 里已经是编辑态了 —— 再 open 会把 isRead 复位成阅读态并清掉草稿恢复。
        // 只有“这个 ViewModel 还没打开过这一天”时才真正 open。
        val current = viewModel.state.value
        val sameDay = if (dayKey.isNullOrBlank()) {
            current.dayKey.isNotEmpty()
        } else {
            current.dayKey == dayKey
        }
        // 只有“同一天且正在编辑/多选”才跳过 open —— 那正是配置变更后要保住的状态。
        // 阅读态重进同一天仍要 open：它会清掉上一次的 requestDismiss 并重新读库。
        val keepEditing = sameDay && (!current.isRead || current.selectMode)
        if (!keepEditing) {
            viewModel.open(dayKey, startInWrite)
        }
    }
    // 设置变过（尤其是"新一天的开始时间"）：重算 todayKey 与位置/时间等显示设置。
    // 编辑态与待确认的保存**一律不动** —— 只换设置，不碰内容。
    // 首帧跳过：那时 `open` 还没跑，refreshSettings 会先按默认设置算一次 todayKey。
    val lastSettingsVersion = remember { mutableIntStateOf(settingsVersion) }
    LaunchedEffect(settingsVersion) {
        if (settingsVersion == lastSettingsVersion.intValue) return@LaunchedEffect
        lastSettingsVersion.intValue = settingsVersion
        viewModel.refreshSettings()
    }
    // 回到前台同样要重算：在编辑页切出去待一会儿再回来，"今天"可能已经是另一天了
    // （iOS 的 `scenePhase == .active` 分支；这也是保存时跨日确认能问对问题的前提）。
    val foregroundTick by AppForeground.tick.collectAsState()
    val lastForegroundTick = remember { mutableIntStateOf(foregroundTick) }
    LaunchedEffect(foregroundTick) {
        if (foregroundTick == lastForegroundTick.intValue) return@LaunchedEffect
        lastForegroundTick.intValue = foregroundTick
        viewModel.refreshSettings()
    }
    LaunchedEffect(state.requestDismiss) {
        if (state.requestDismiss) {
            viewModel.consumeDismiss()
            onDataChanged()
            onClose()
        }
    }
    // 分享面板里的「分享…」：交给系统 Sharesheet。
    // 这里**不再**用 `LaunchedEffect(state.shareImageFile)` 自动弹 —— 面板要先把预览画出来，
    // 由用户点「分享…」才走系统面板（规范 §4.2；iOS 是内嵌 UIActivityViewController，
    // Android 的系统面板是独立 UI，只能按钮触发）。
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val shareNow2: () -> Unit = {
        state.shareImageFile?.let { file ->
            val sent = runCatching {
                context.startActivity(ShareIntents.shareImage(context, file, shareChooserTitle))
            }.isSuccess
            if (!sent) viewModel.notifyNoShareApp()
        }
    }

    // 一次性提示（保存到相册的结果）→ Snackbar。
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.share_saved)
    val saveFailedMessage = stringResource(R.string.share_save_failed)
    val noShareAppMessage = stringResource(R.string.share_no_app)
    val textCopiedMessage = stringResource(R.string.share_text_copied)
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (message) {
                DiaryPageMessage.SavedToGallery -> savedMessage
                DiaryPageMessage.SaveToGalleryFailed -> saveFailedMessage
                DiaryPageMessage.NoShareApp -> noShareAppMessage
                DiaryPageMessage.TextCopied -> textCopiedMessage
            },
        )
        viewModel.consumeMessage()
    }

    PredictiveBackHandler { progress ->
        var committed = false
        try {
            progress.collect { event -> backProgress = event.progress }
            committed = true
            // 返回和顶栏返回一致：先取消还在进行的定位并移除「定位中」占位，
            // 再把最新草稿同步落盘，最后决定保留/舍弃 —— 250ms 防抖窗口内的输入也不能丢。
            editorActions.cancelPendingLocation()
            editorActions.flushDraft()
            viewModel.handleBack(editorHasContent = editorDirty)
        } finally {
            // A committed close hands the current gesture position to the route's slide-out.
            // Cancelled gestures and back actions that stay on this page return to rest.
            if (!committed || !viewModel.state.value.requestDismiss) backProgress = 0f
        }
    }

    // 离开编辑态（保存 / 放弃 / 返回）要把键盘收掉：编辑器是被整个换掉的，
    // `EditText` 一走，没人负责收 IME —— 真机上保存之后键盘还杵在阅读页上。
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(state.isRead) {
        if (state.isRead) keyboard?.hide()
    }

    val formats = remember(state.settings.appLanguage, state.dayKey) {
        DateFormats.forContext(context, state.settings.appLanguage)
    }
    // 分享图的深浅色跟随"当下界面"的取色规则（与 iOS 的 `UITraitCollection` 一致）
    val darkTheme = isDarkTheme(state.settings.themeMode)
    // 「分享」：**一步**弹面板（规范 §4.1）。面板先画进度圈，渲染完成换成预览
    // （iOS `DiaryViewModel.shareDiary` 同一条链：先拉起面板 → 后台渲染 → 预览替换进度）。
    //
    // 分享图里的文案全部在这里用 `DateFormats` 备好（跟随语言 / 12-24 小时制 / `auto_time` 与分享时间开关）：
    // 品牌行与页脚的「一页时光」是应用名，与 iOS 的 `EntryAbility_label` 同一个来源。
    val appLabel = stringResource(R.string.app_name)
    val locationPrecisionLabels = LocPrecision.all.associateWith { precision ->
        locPrecisionLabelFor(context, precision)
    }
    val shareTextsFor: (String) -> ShareLayout.ShareTexts = { dayKey ->
        val date = com.cov.justdiary.model.DateUtil.parseDayKey(dayKey) ?: java.time.LocalDate.now()
        val firstTime = state.blocks.firstOrNull()?.startTimeUtc ?: 0L
        ShareLayout.ShareTexts(
            brand = appLabel,
            year = formats.year(date.year),
            date = formats.dateOnly(date),
            weekday = formats.weekdayShort(date),
            // 头部第二行**只有时间**（`read_start_time`）：地点在第一条记录的时间行里
            startLine = if (firstTime > 0) {
                formats.startTimeOnly(formats.timeOf(java.time.Instant.ofEpochMilli(firstTime)))
            } else {
                null
            },
            footerBrand = "$appLabel · JustDiary",
            dayKey = dayKey,
            locationPrecisionLabels = locationPrecisionLabels,
        )
    }
    val shareNow: (DiaryPageState) -> Unit = { current ->
        viewModel.openSharePanel()
        viewModel.shareDiary(
            isDark = darkTheme,
            // 分享时间由独立的 `share_show_time` 控制，不影响阅读/首页/编辑器。
            showTime = current.settings.shareShowTime,
            textsFor = shareTextsFor,
            timeLabel = { epoch -> formats.timeOf(java.time.Instant.ofEpochMilli(epoch)) },
        )
    }

    // 外层 Box 只为一件事：把一次性提示（Snackbar）与分享面板叠在页面之上。
    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                // Follow Android's predictive back gesture: reveal the calendar underneath
                // while the diary page tracks the user's finger and gently scales down.
                val p = backProgress.coerceIn(0f, 1f)
                translationX = size.width * p
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            },
        color = MaterialTheme.colorScheme.background,
    ) {
        // 全屏路由没有外层 Scaffold，系统栏避让要自己做（对应 iOS 的 safeArea）
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 顶栏由宿主提供，**钉在页面顶部不进滚动区**（规范 §2.2；iOS 早期挂在
            // safeAreaInset 上，键盘一弹就被滚出屏幕）。三种形态共用一个 `DiaryTopBar`，
            // 形态判断全交给纯函数 `DiaryTopBarState.of`。
            val topBarState = DiaryTopBarState.of(
                isRead = state.isRead,
                editingIndex = state.editingIndex,
                selectMode = state.selectMode,
                selectedIds = state.selectedIds,
                canEditToday = state.canEditToday,
                showSearch = state.showSearch,
            )
            // 进后台前把最新草稿同步落盘；进程此时随时可能被回收。
            // 用 Activity（LocalContext）而不是已废弃的 LocalLifecycleOwner；预览环境下为 null 时跳过。
            val lifecycleOwner = LocalContext.current as? LifecycleOwner
            DisposableEffect(lifecycleOwner, editorActions) {
                if (lifecycleOwner == null) return@DisposableEffect onDispose { }
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) editorActions.flushDraft()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    DiaryTopBar(
                        state = topBarState,
                        onBack = {
                            // 返回会取消还在进行的定位并移除临时占位；草稿本来就不含它。
                            editorActions.cancelPendingLocation()
                            editorActions.flushDraft()
                            viewModel.handleBack(editorHasContent = editorActions.dirty)
                        },
                        onToggleSearch = { viewModel.setSearchVisible(!state.showSearch) },
                        onWrite = viewModel::enterWrite,
                        onShare = { shareNow(state) },
                        onExitSelect = { viewModel.handleBack(editorHasContent = false) },
                        onDeleteSelected = viewModel::confirmDeleteSelected,
                        onInsertImage = editorActions::insertImage,
                        onInsertLocation = editorActions::insertLocation,
                        insertingLocation = editorActions.locatingLocation,
                        onSave = editorActions::save,
                        onTapBlank = editorActions::dismissKeyboard,
                    )
                },
            ) { innerPadding ->
              if (state.isRead || state.selectMode) {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    DiaryReadScreen(
                        dayTitle = formats.dayTitle(
                            com.cov.justdiary.model.DateUtil.parseDayKey(state.actualDayKey)
                                ?: java.time.LocalDate.now(),
                        ),
                        isToday = state.canEditToday,
                        blocks = state.blocks.map { block ->
                            ReadBlock(
                                id = block.id,
                                startTimeUtc = block.startTimeUtc,
                                // `auto_time` 关闭时不显示开始时间（只显示地点），与 iOS 的
                                // `vm.showsTime` 同一语义。数据层照旧记录 start_time_utc。
                                timeLabel = if (state.settings.autoTime) {
                                    formats.timeOf(java.time.Instant.ofEpochMilli(block.startTimeUtc))
                                } else {
                                    ""
                                },
                                parts = state.partsByBlock[block.id].orEmpty(),
                            )
                        },
                        modifier = Modifier.fillMaxSize(),
                        showSearch = state.showSearch,
                        keyword = state.searchText,
                        // 当前命中（计数指向的那一处）用更强的高亮，与其余命中区分
                        currentHitBlockId = currentHit(state)?.blockId,
                        currentHit = currentHit(state)?.let {
                            DiarySearch.Match(it.partIndex, it.itemIndex, it.start, it.end)
                        },
                        onToggleTodo = { blockIndex, partIndex, itemIndex ->
                            state.blocks.getOrNull(blockIndex)?.let { block ->
                                // 段落下标由阅读层一路带上来，不再猜"第一个 items 段"。
                                viewModel.toggleTodo(block.id, partIndex, itemIndex)
                            }
                        },
                        // 点整卡 → 编辑；长按 → 多选（规范 §2.4/§2.8）——
                        // 这三条链路原先一个都没接线，点了没反应。
                        onEditBlock = viewModel::enterEditBlock,
                        onLongPressBlock = { index ->
                            state.blocks.getOrNull(index)?.let { viewModel.enterSelect(it.id) }
                        },
                        onToggleSelect = { index ->
                            state.blocks.getOrNull(index)?.let { viewModel.toggleSelection(it.id) }
                        },
                        onDeleteBlock = { index ->
                            state.blocks.getOrNull(index)?.let { viewModel.confirmDeleteBlock(it.id) }
                        },
                        selectMode = state.selectMode,
                        selectedIds = state.selectedIds,
                        scrollTargetBlockId = state.scrollTargetBlockId,
                        onScrollTargetConsumed = viewModel::consumeScrollTarget,
                        imageLoader = { part ->
                            part.src?.let { src -> container.mediaStore.image(src)?.asImageBitmap() }
                        },
                        previewImageLoader = { src ->
                            container.mediaStore.imageOriginalAsync(src)?.asImageBitmap()
                        },
                        // 读到底也能接着写（用户 2026-11-14）：与顶栏同一动作，只限当天。
                        showWriteButton = state.canEditToday,
                        onWrite = viewModel::enterWrite,
                    )
                    // 页内搜索栏悬浮在内容之上（钉住不滚动）：跳到命中处时
                    // 「第几个/共几个」与步进键都还在手边
                    if (state.showSearch) {
                        DiarySearchBarOverlay(
                            keyword = state.searchText,
                            hitOrdinal = DiaryProgress.hitOrdinal(state.hitIndex, state.hits.size),
                            hitCount = state.hits.size,
                            onSearchChange = viewModel::onSearchTextChange,
                            onSearchStep = viewModel::stepHit,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
              } else {
                EditorScreen(
                    initialParts = state.loadParts,
                    loadToken = state.loadToken,
                    isNewBlock = !state.isEditingExistingBlock,
                    startTimeUtc = state.startTimeUtc,
                    actions = editorActions,
                    initialDraft = state.editorDraft,
                    onDraftChanged = viewModel::onEditorDraftChanged,
                    contentPadding = innerPadding,
                    autoTime = state.settings.autoTime,
                    startTimeLabel = formats.timeOf(java.time.Instant.ofEpochMilli(state.startTimeUtc)),
                    onCheckLocationAccess = checkLocationAccess,
                    onCaptureLocation = captureLocation,
                    onLocationPrecisionChange = viewModel::setDefaultLocationPrecision,
                    onOpenAppSettings = openAppSettings,
                    onOpenLocationSettings = openLocationSettings,
                    onSave = viewModel::save,
                    onImportImage = { uri ->
                        viewModel.importImage(uri)?.let { src ->
                            // /回读尺寸也要在 IO 上做，别让大图解码卡住主线程。
                            val bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                container.mediaStore.image(src)
                            }
                            ImportedImage(
                                src = src,
                                width = bitmap?.width?.toDouble(),
                                height = bitmap?.height?.toDouble(),
                            )
                        }
                    },
                    loadImage = { src, maxPixel ->
                        container.mediaStore.imageAsync(src, maxPixel)
                    },
                    loadOriginalImage = { src ->
                        container.mediaStore.imageOriginalAsync(src)
                    },
                    onDirtyChange = { editorDirty = it },
                )
              }
            }
        }
    }

    // 一次性提示（保存到相册成功/失败）。
    //
    // **钉在顶部**，不是底部：分享面板是 M3 `ModalBottomSheet`，它自带一个**独立窗口**
    // 盖住整屏 —— 底部的 Snackbar 会被那个窗口整个遮住（真机实测：提示根本不出现）。
    // 顶部这一段在面板占位之上（面板最高到 `skipPartiallyExpanded` 的顶部留白），
    // 因此"已保存到相册"能真的被看见。
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = DiaryTopBarHeight),
    )

    // 分享面板（规范 §4）：预览 + 「分享…」+「保存到相册」。关闭时清掉临时分享图。
    val diaryPlainText = remember(state.dayKey, state.blocks, state.partsByBlock, formats) {
        val date = com.cov.justdiary.model.DateUtil.parseDayKey(state.dayKey)
            ?: java.time.LocalDate.now()
        DiaryText.format(
            title = formats.dayTitle(date),
            blocks = state.blocks,
            partsByBlock = state.partsByBlock,
        )
    }
    ShareSheet(
        visible = state.sharePanelVisible,
        rendering = state.sharing,
        imageFile = state.shareImageFile,
        plainText = diaryPlainText,
        onDismiss = viewModel::dismissSharePanel,
        onShare = shareNow2,
        onSaveToGallery = viewModel::saveShareToGallery,
        onCopyText = {
            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
            val copied = runCatching {
                clipboard?.setPrimaryClip(
                    android.content.ClipData.newPlainText(appLabel, diaryPlainText),
                )
            }.isSuccess
            if (copied) viewModel.notifyTextCopied()
        },
        onShareText = {
            val sent = runCatching {
                context.startActivity(
                    ShareIntents.shareText(context, diaryPlainText, shareChooserTitle),
                )
            }.isSuccess
            if (!sent) viewModel.notifyNoShareApp()
        },
    )

    state.alert?.let { alert ->
        DiaryAlertDialog(
            alert = alert,
            state = state,
            viewModel = viewModel,
            onClose = {
                viewModel.consumeAlert()
                onDataChanged()
                onClose()
            },
        )
    }
    }
}

/**
 * 当前命中（`当前序号` 指向的那一处）。搜索栏收起、关键词为空或下标越界时为 null。
 *
 * 下标越界是真实场景：删掉片段后 `hits` 可能已经变短。
 */
private fun currentHit(state: DiaryPageState): DiaryPageSearchHit? =
    if (state.showSearch) state.hits.getOrNull(state.hitIndex) else null

@Composable
private fun DiaryAlertDialog(
    alert: DiaryPageAlert,
    state: DiaryPageState,
    viewModel: DiaryPageViewModel,
    onClose: () -> Unit,
) {
    val title: String
    val message: String
    if (alert == DiaryPageAlert.ExitConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::consumeAlert,
            title = { Text(EXIT_TITLE) },
            text = { Text(EXIT_MESSAGE) },
            confirmButton = {
                TextButton(onClick = viewModel::exitKeepDraft) { Text(KEEP_DRAFT_LABEL) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::exitDiscardDraft) {
                    Text(DISCARD_LABEL, color = MaterialTheme.colorScheme.error)
                }
            },
        )
        return
    }

    var confirmLabel: String? = null
    var onConfirm: (() -> Unit)? = null

    when (alert) {
        DiaryPageAlert.HistoryNoAdd -> {
            title = HISTORY_NO_ADD_TITLE
            message = HISTORY_NO_ADD_MESSAGE
        }

        DiaryPageAlert.ReadOnly -> {
            title = READONLY_TITLE
            message = READONLY_MESSAGE
        }

        DiaryPageAlert.ExitConfirm -> {
            // 已在上方单独渲染（两个显式动作）。
            error("ExitConfirm should be handled before this dialog")
        }

        is DiaryPageAlert.CrossDay -> {
            title = CROSS_DAY_TITLE
            message = stringResource(R.string.editor_cross_day_msg, alert.dayKey)
            confirmLabel = SAVE_EXIT_LABEL
            onConfirm = viewModel::confirmCrossDay
        }

        DiaryPageAlert.SaveFailed -> {
            title = SAVE_FAILED_TITLE
            message = SAVE_FAILED_MESSAGE
        }

        is DiaryPageAlert.DeleteConfirm -> {
            title = DELETE_TITLE
            message = stringResource(R.string.editor_delete_msg, alert.count)
            confirmLabel = DELETE_LABEL
            onConfirm = viewModel::performDeleteSelected
        }

        DiaryPageAlert.ImageInsertFailed -> {
            title = IMAGE_FAILED_TITLE
            message = IMAGE_FAILED_MESSAGE
        }

        DiaryPageAlert.ShareFailed -> {
            title = SHARE_FAILED_TITLE
            message = SHARE_FAILED_MESSAGE
        }
    }

    // 跨日确认的「取消」意味着放弃这次保存：待写入项也要一起丢掉。
    val alertIsSaveConfirm = alert is DiaryPageAlert.CrossDay
    val cancel: () -> Unit = if (alertIsSaveConfirm) viewModel::cancelPendingSave else viewModel::consumeAlert

    AlertDialog(
        onDismissRequest = cancel,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            if (confirmLabel != null && onConfirm != null) {
                TextButton(onClick = onConfirm) { Text(confirmLabel) }
            } else {
                TextButton(onClick = viewModel::consumeAlert) { Text(OK_LABEL) }
            }
        },
        dismissButton = if (confirmLabel != null) {
            { TextButton(onClick = cancel) { Text(CANCEL_LABEL) } }
        } else {
            null
        },
    )
}


/** 从 Context 链里找 Activity（权限 rationale 需要它）。 */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

/** 顶栏高度（一次性提示要落在它下面）。与 `DiaryTopBar` 的 64dp 一致。 */
private val DiaryTopBarHeight = 64.dp

private val OK_LABEL: String
    @Composable get() = stringResource(R.string.ok)
private val CANCEL_LABEL: String
    @Composable get() = stringResource(R.string.cancel)
private val DELETE_LABEL: String
    @Composable get() = stringResource(R.string.delete)
private val SAVE_EXIT_LABEL: String
    @Composable get() = stringResource(R.string.editor_save_exit)

private val HISTORY_NO_ADD_TITLE: String
    @Composable get() = stringResource(R.string.editor_history_no_add_title)
private val HISTORY_NO_ADD_MESSAGE: String
    @Composable get() = stringResource(R.string.editor_history_no_add_msg)
private val READONLY_TITLE: String
    @Composable get() = stringResource(R.string.editor_readonly_title)
private val READONLY_MESSAGE: String
    @Composable get() = stringResource(R.string.editor_readonly_msg)
private val EXIT_TITLE: String
    @Composable get() = stringResource(R.string.editor_exit_title)
private val EXIT_MESSAGE: String
    @Composable get() = stringResource(R.string.editor_exit_content_msg)
private val KEEP_DRAFT_LABEL: String
    @Composable get() = stringResource(R.string.editor_exit_keep)
private val DISCARD_LABEL: String
    @Composable get() = stringResource(R.string.editor_exit_discard)
private val CROSS_DAY_TITLE: String
    @Composable get() = stringResource(R.string.editor_cross_day_title)
private val SAVE_FAILED_TITLE: String
    @Composable get() = stringResource(R.string.editor_save_failed_title)
private val SAVE_FAILED_MESSAGE: String
    @Composable get() = stringResource(R.string.editor_save_failed_msg)
private val DELETE_TITLE: String
    @Composable get() = stringResource(R.string.editor_delete_title)
private val IMAGE_FAILED_TITLE: String
    @Composable get() = stringResource(R.string.editor_image_failed_title)
private val IMAGE_FAILED_MESSAGE: String
    @Composable get() = stringResource(R.string.editor_image_failed_msg)
private val SHARE_FAILED_TITLE: String
    @Composable get() = stringResource(R.string.read_share_failed_title)
private val SHARE_FAILED_MESSAGE: String
    @Composable get() = stringResource(R.string.read_share_failed_msg)
