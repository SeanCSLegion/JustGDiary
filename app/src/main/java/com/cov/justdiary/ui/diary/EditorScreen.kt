package com.cov.justdiary.ui.diary

import android.graphics.Bitmap
import android.net.Uri
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatEditText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cov.justdiary.R
import com.cov.justdiary.ui.components.DiaryHorizontalDivider
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.CardImage
import com.cov.justdiary.model.DiaryCard
import com.cov.justdiary.service.EditorDraft
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.service.LocationCaptureResult
import com.cov.justdiary.service.LocationCardRules
import com.cov.justdiary.service.MediaStore
import com.cov.justdiary.ui.adaptive.LocalAdaptiveLayout
import com.cov.justdiary.ui.components.AppIcons
import com.cov.justdiary.ui.components.AnchoredMenu
import com.cov.justdiary.ui.components.AppSnackbarHost
import com.cov.justdiary.ui.components.AnchoredMenuItem
import com.cov.justdiary.ui.components.BlockGeometry
import com.cov.justdiary.ui.components.DiaryCard
import com.cov.justdiary.ui.components.DiaryTimeChip
import com.cov.justdiary.ui.components.ImagePreviewOrigin
import com.cov.justdiary.ui.components.LocationCardMetrics
import com.cov.justdiary.ui.components.ReadLayout
import com.cov.justdiary.ui.components.showActionSnackbar
import com.cov.justdiary.ui.components.locPrecisionLabel
import com.cov.justdiary.ui.theme.DynamicTypeMetrics
import com.cov.justdiary.ui.theme.EditorTypography
import com.cov.justdiary.ui.theme.JustDiaryExpressiveType
import com.cov.justdiary.ui.theme.JustDiaryElevation
import com.cov.justdiary.ui.theme.LocalIncreasedContrast
import com.cov.justdiary.ui.theme.LocalJustDiaryColors
import com.cov.justdiary.ui.theme.LocalJustDiaryExpressiveColors
import com.cov.justdiary.ui.theme.Radius
import com.cov.justdiary.ui.theme.Spacing
import com.cov.justdiary.ui.theme.TypeSize
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * 日记编辑页。
 *
 * ```
 * ┌──────────────────────────────────────┐
 * │ ←(拦截)       [插图] [插入地点] [保存]  │  ← 顶栏在 DiaryPageScreen 的 Scaffold 里
 * ├──────────────────────────────────────┤
 * │ ┌────────────────────────────────┐   │
 * │ │ ( 🕐 21:40 )                    │   │  ← 时间胶囊（auto_time 开才显示）
 * │ │ ┌ 📍 深圳湾公园 · 滨海大道 … ┐  │   │  ← 地点卡（正文内容，点卡片改精度）
 * │ │ 字体样式自检|                    │   │
 * │ └────────────────────────────────┘   │
 * │        [格式栏 9 键：悬浮面板]          │  ← 贴键盘上方 8dp
 * └──────────────────────────────────────┘
 * ```
 *
 * ## 与阅读态共用同一把尺子
 *
 * 段落样式 → M3 角色（[EditorTypography]）→ 字号/行高/段距都以 px 传给 `Spannable`
 * （[BlockMetrics]），因此**编辑时看到的排版就是阅读时看到的排版**。
 *
 * ## 键盘与光标
 *
 * 页面的系统栏避让（含 IME）在 `DiaryPageScreen` 统一做，这里只负责把内容排成
 * 「卡片（占满剩余高度）+ 格式栏」，因此格式栏**不可能盖住光标**；
 * `EditText` 自己会在视口变化时把光标滚进可见区。
 *
 * ## 宿主怎么驱动它
 *
 * 顶栏的「插入图片 / 插入地点 / 保存」属于宿主（`Scaffold` 的 `topBar`），
 * 由 [EditorActions] 这个把手转发进来 —— 编辑器不需要把自己的状态提升出去。
 * 地点卡的定位与权限由宿主提供的 [onCaptureLocation] 完成，卡片插入仍发生在这里，
 * 因为只有编辑器知道当前光标位置。
 */
@OptIn(FlowPreview::class)
@Composable
fun EditorScreen(
    initialParts: List<ContentPart>,
    /**
     * 载入令牌：**变化就重建编辑器状态**（换片段、以及「放弃修改」回滚到原文都会 +1）。
     *
     * 不能只用 `initialParts` 当 key：放弃修改时 `loadParts` 是同一个实例，
     * `remember(initialParts)` 不会重建 —— 实测表现为"点了放弃，内容一个字都没回去"。
     */
    loadToken: Int,
    /** 顶栏下的安静日期上下文（现有 dayTitle）；空串只给不渲染该行的旧预览/测试。 */
    dayTitle: String = "",
    isNewBlock: Boolean,
    startTimeUtc: Long,
    actions: EditorActions,
    /** 上次未保存的草稿；非空时优先恢复它，而不是 [initialParts]。 */
    initialDraft: EditorDraft? = null,
    /** 编辑器内容变化后上报草稿（由 ViewModel 落盘）。 */
    onDraftChanged: (EditorDraft) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
    autoTime: Boolean = true,
    /** 时间胶囊的文案（由宿主用 `DateFormats` 备好，跟随语言与 12/24 小时制）。 */
    startTimeLabel: String = "",
    /**
     * 权限 / 定位服务的前置检查，由宿主编排。返回 null 表示已经可以捕获；
     * 否则是权限被拒、永久拒绝或服务关闭的终态（此时不出现临时卡）。
     */
    onCheckLocationAccess: suspend () -> LocationCaptureResult? = { null },
    /**
     * 权限通过后的捕获链路（定位 + 反地理编码），由宿主编排。
     * 成功后把临时卡原位换成正式地点卡；失败由编辑器移除临时卡。
     */
    onCaptureLocation: suspend () -> LocationCaptureResult = { LocationCaptureResult.Failed },
    /** 用户改了某张卡的显示精度：写回 `default_loc_precision`，作为下一张卡的默认值。 */
    onLocationPrecisionChange: (String) -> Unit = {},
    /** Snackbar 的「去设置」。 */
    onOpenAppSettings: () -> Unit = {},
    /** Snackbar 的「打开定位服务」。 */
    onOpenLocationSettings: () -> Unit = {},
    onSave: (EditorSavePayload) -> Unit = {},
    onImportImage: suspend (Uri) -> ImportedImage? = { null },
    /** 图片行的异步位图加载器（由调用方接 `MediaStore.imageAsync`）。 */
    loadImage: suspend (String, Int) -> Bitmap? = { _, _ -> null },
    /** 全屏预览的原图加载器；未注入时回退到已预载的显示图。 */
    loadOriginalImage: suspend (String) -> Bitmap? = { null },
    /** 是否有未保存内容（宿主用它决定返回键是否要二次确认）。 */
    onDirtyChange: (Boolean) -> Unit = {},
) {
    // 末尾是卡片时补一行可编辑空行：否则重开编辑器后卡片下面没有光标落点，
    // 点卡片下方会把光标送回上一行（真机实测：再退格会删掉上一段文字）。
    val originalLines = remember(loadToken) {
        EditorModel.ensureEditableTail(EditorModel.partsToLines(initialParts))
    }
    val restoredLines = remember(loadToken) {
        initialDraft?.let { draft ->
            runCatching {
                EditorModel.ensureEditableTail(
                    EditorModel.partsToLines(ContentFlatten.parseContent(draft.contentJson)),
                )
            }.getOrElse { originalLines }
        } ?: originalLines
    }
    val restoredSelection = remember(loadToken) {
        initialDraft?.let {
            EditorSelection(
                lineIndex = it.lineIndex,
                start = it.selectionStart,
                end = it.selectionEnd,
                endLineIndex = it.endLineIndex,
            )
        } ?: EditorSelection.NONE
    }
    val state = remember(loadToken) { EditorTextState(restoredLines, restoredSelection) }
    var locationJob by remember(loadToken) { mutableStateOf<Job?>(null) }
    // 图片先异步解码进内存表，再让 `EditorTextArea` 用同步 imageProvider 组 Spannable。
    // `imageRevision` 变化时强制回写一次文本（否则图加载完成后 ImageSpan 仍是占位）。
    val images = remember(loadToken) { mutableStateMapOf<String, Bitmap>() }
    var imageRevision by remember(loadToken) { mutableIntStateOf(0) }
    LaunchedEffect(loadToken) {
        val srcs = state.lines.flatMap { line -> line.images.map { it.src } }.distinct()
        for (src in srcs) {
            if (src !in images) {
                loadImage(src, MediaStore.PREVIEW_MAX_PIXEL)?.let { bitmap ->
                    images[src] = bitmap
                }
            }
        }
        if (srcs.isNotEmpty()) imageRevision += 1
    }
    val effectiveStartTimeUtc = initialDraft?.startTimeUtc ?: startTimeUtc
    val dirty = hasChanges(state, originalLines)

    // 草稿快照：内容 + 选区 + 新片段的时间。只在上报时序列化，不在每次重组做。
    fun currentDraft(): EditorDraft = EditorDraft(
        contentJson = ContentFlatten.serializeContent(EditorModel.linesToParts(state.lines)),
        startTimeUtc = effectiveStartTimeUtc,
        lineIndex = state.selection.lineIndex,
        selectionStart = state.selection.start,
        selectionEnd = state.selection.end,
        endLineIndex = state.selection.endLineIndex,
    )

    val latestOnDraftChanged by rememberUpdatedState(onDraftChanged)
    LaunchedEffect(loadToken) {
        snapshotFlow { state.lines to state.selection }
            .drop(1)
            .debounce(250)
            .collect { latestOnDraftChanged(currentDraft()) }
    }
    DisposableEffect(Unit) {
        onDispose { actions.onFlushDraft = {} }
    }
    // 用 SideEffect（每次成功组合后都跑）而不是 LaunchedEffect(脏标记)：
    // 放弃修改会换一个 [EditorActions] 实例，而脏标记本身没变，LaunchedEffect 不会重跑，
    // 新实例就会停在 dirty = false（实测：返回键因此不再拦截）。
    SideEffect {
        actions.dirty = dirty
        onDirtyChange(dirty)
    }

    val scope = rememberCoroutineScope()
    DisposableEffect(loadToken) {
        onDispose {
            locationJob?.cancel()
            actions.onCancelPendingLocation = {}
        }
    }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var editText by remember { mutableStateOf<AppCompatEditText?>(null) }

    // 插图不是瞬时动作（大图解码 + 重新编码可能几百毫秒）。失败要有提示，
    // 导入中要有一个**不挡键盘、不抢焦点**的轻量进度。
    var importingImage by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val imageFailedText = stringResource(R.string.editor_image_failed_msg)
    val importingText = stringResource(R.string.editor_image_importing)
    val locationFailedText = stringResource(R.string.editor_location_failed)
    val locationPermissionText = stringResource(R.string.editor_location_permission_needed)
    val locationServicesText = stringResource(R.string.editor_location_services_off)
    val locationSettingsText = stringResource(R.string.editor_location_go_settings)
    val openLocationSettingsText = stringResource(R.string.editor_location_open_location_settings)
    val retryLocationText = stringResource(R.string.editor_location_retry_action)
    val locatingLocationText = stringResource(R.string.editor_location_locating)
    val latestCheckLocationAccess by rememberUpdatedState(onCheckLocationAccess)
    val latestCapture by rememberUpdatedState(onCaptureLocation)
    var insertingLocation by remember { mutableStateOf(false) }

    /** 定位失败时的可执行 Snackbar；返回是否要立刻重试。 */
    suspend fun showLocationFailure(result: LocationCaptureResult): Boolean = when (result) {
        LocationCaptureResult.PermissionDenied -> {
            val action = snackbarHostState.showActionSnackbar(
                message = locationPermissionText,
                actionLabel = retryLocationText,
                withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Long,
            )
            action
        }

        LocationCaptureResult.PermissionPermanentlyDenied -> {
            val action = snackbarHostState.showActionSnackbar(
                message = locationPermissionText,
                actionLabel = locationSettingsText,
                withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Long,
            )
            if (action) onOpenAppSettings()
            false
        }

        LocationCaptureResult.ServicesOff -> {
            val action = snackbarHostState.showActionSnackbar(
                message = locationServicesText,
                actionLabel = openLocationSettingsText,
                withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Long,
            )
            if (action) onOpenLocationSettings()
            false
        }

        LocationCaptureResult.Failed -> {
            val action = snackbarHostState.showActionSnackbar(
                message = locationFailedText,
                actionLabel = retryLocationText,
                withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Long,
            )
            action
        }

        is LocationCaptureResult.Success -> false
    }

    /**
     * 点顶栏「插入地点」：**权限检查通过后**先在当前光标处放一张内存里的「定位中」卡；
     * 捕获成功原位换成正式卡，失败 / 取消 / 页面离开则移除。临时卡不进入正文、草稿或保存。
     *
     * 定位期间按钮禁用重复点击；保存禁用；返回会取消本次捕获并清掉占位。
     */
    fun startInsertLocation() {
        if (insertingLocation) return
        locationJob = scope.launch {
            insertingLocation = true
            actions.locatingLocation = true
            try {
                var retry = true
                while (retry) {
                    retry = false
                    val blocked = try {
                        latestCheckLocationAccess()
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Throwable) {
                        LocationCaptureResult.Failed
                    }
                    if (blocked != null) {
                        retry = showLocationFailure(blocked)
                        continue
                    }
                    val token = state.beginPendingLocation() ?: continue
                    val result = try {
                        latestCapture()
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        state.cancelPendingLocation(token)
                        throw cancelled
                    } catch (error: Throwable) {
                        LocationCaptureResult.Failed
                    }
                    if (result is LocationCaptureResult.Success) {
                        currentCoroutineContext().ensureActive()
                        state.completePendingLocation(token, result.location)
                    } else {
                        state.cancelPendingLocation(token)
                        retry = showLocationFailure(result)
                    }
                }
            } finally {
                insertingLocation = false
                actions.locatingLocation = false
                locationJob = null
            }
        }
    }
    // 多张图片共用同一条导入链：逐张导入 → 预载 → **一次插成一张多图卡**。
    // 任何一张失败只提示一次，其余成功的图片仍然进入卡片（不会因为一张坏图丢整组）。
    suspend fun importAndInsert(uris: List<Uri>): Boolean {
        var failed = false
        val cards = mutableListOf<CardImage>()
        uris.forEach { uri ->
            val imported = onImportImage(uri)
            if (imported == null) {
                failed = true
                return@forEach
            }
            loadImage(imported.src, MediaStore.PREVIEW_MAX_PIXEL)?.let { bitmap ->
                images[imported.src] = bitmap
            }
            cards.add(CardImage(imported.src, imported.width, imported.height))
        }
        if (cards.isNotEmpty()) {
            state.insertImages(cards)
            imageRevision += 1
        }
        return failed
    }

    // 图片选择：Photo Picker（无需存储权限）。一次选多张时按选择顺序插成**一张图片卡**，
    // 编辑/阅读态都横向滑动查看；分享长图只取第一张。
    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES_PER_PICK),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                importingImage = true
                try {
                    if (importAndInsert(uris)) {
                        snackbarHostState.showSnackbar(imageFailedText)
                    }
                } finally {
                    importingImage = false
                }
            }
        }
    }

    // 顶栏（宿主）驱动的三个动作：插图 / 插入地点 / 保存
    SideEffect {
        actions.onInsertImage = {
            pickImages.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
        actions.onInsertLocation = { startInsertLocation() }
        // 「保存时还没有位置」的二次确认（规范 §3.6 ）在 **ViewModel** 里做，
        // 不在这一层：它后面还紧跟着跨日确认，两个弹窗共用同一个待写入项，
        // 分在两处会出现"弹窗点确认时编辑器内容已经变了"这种不一致。
        // 定位期间没有可保存的正式内容：保存按钮也同步禁用，这里再兜底防半成品落库。
        actions.onSave = {
            if (!state.hasPendingLocation) {
                onSave(buildPayload(state.lines, effectiveStartTimeUtc))
            }
        }
        actions.onFlushDraft = { latestOnDraftChanged(currentDraft()) }
        actions.onCancelPendingLocation = { locationJob?.cancel() }
        actions.onDismissKeyboard = { dismissKeyboard(context, editText, focusManager) }
    }

    val currentLine = state.currentLine
    val flags = state.activeFlags
    val fontScale = LocalDensity.current.fontScale
    val metricsFor = rememberBlockMetrics()
    val quoteStyle = rememberQuoteStyle()
    val markerStyle = rememberMarkerStyle()
    val imageStyle = rememberImageStyle()
    val locationStyle = rememberLocationCardStyle(fontScale)
    val galleryStyle = rememberGalleryStyle()
    // 精度菜单与卡片标签的所有文案都在组合期解析（编辑器 span 是纯绘制层，不能读资源）。
    val precisionLabels = LocPrecision.all.associateWith { locPrecisionLabel(it) }
    val noneLabel = locPrecisionLabel(LocPrecision.none)
    val precisionLabelFor: (String) -> String = { precision ->
        precisionLabels[precision] ?: noneLabel
    }
    // 正文列宽与阅读态同一条公式（规范 §2.6：阅读 = 编辑）
    val columnWidth: Dp = LocalAdaptiveLayout.current
        .contentColumn(EditorLayout.CONTENT_MAX_WIDTH).dp

    // 段落样式菜单与地点精度菜单都画在**这个 Box 的最上层**（同一个窗口 → 不收键盘）。
    // 两者共用一条"格式栏上沿"的对齐：菜单从格式栏上边长出来。
    var styleMenuOpen by remember { mutableStateOf(false) }
    // 长按卡片打开的操作菜单（地点：精度 + 删除；图片：删除）。
    var cardMenuIndex by remember { mutableStateOf<Int?>(null) }
    // 点图片卡：全屏预览的起点。来源与下标一起记，避免预览期间模型变化后错位。
    var imagePreview by remember { mutableStateOf<EditorImagePreviewRequest?>(null) }
    val page = LocalJustDiaryExpressiveColors.current.page
    val paper = LocalJustDiaryExpressiveColors.current.quietCard

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(page)
            .padding(contentPadding),
    ) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (dayTitle.isNotEmpty()) {
            EditorDateContext(dayTitle)
        }
        // 编辑卡占满剩余高度（weight 挂在有界高度的外层 Column 上），格式栏钉在底部：
        // 两者不重叠，所以格式栏**不可能**盖住光标（规范 §3.5 的 caret-not-hidden 结果）
        Column(modifier = Modifier.weight(1f).width(columnWidth)) {
            DiaryCard(
                modifier = Modifier
                    .fillMaxSize()
                    // 点卡片内的空白收键盘（规范 §3.8 路径 1）
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { dismissKeyboard(context, editText, focusManager) },
                contentPadding = PaddingValues(Spacing.card),
                color = paper,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 时间胶囊：auto_time 关闭时不显示（`start_time_utc` 照常入库）
                    if (autoTime && startTimeLabel.isNotEmpty()) {
                        DiaryTimeChip(
                            label = startTimeLabel,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    EditorTextArea(
                        state = state,
                        placeholder = if (isNewBlock) PLACEHOLDER_NEW else PLACEHOLDER_EDIT,
                        onViewReady = { editText = it },
                        imageProvider = { src -> images[src] },
                        imageRevision = imageRevision,
                        metricsFor = metricsFor,
                        quoteStyle = quoteStyle,
                        markerStyle = markerStyle,
                        imageStyle = imageStyle,
                        locationStyle = locationStyle,
                        galleryStyle = galleryStyle,
                        precisionLabelFor = precisionLabelFor,
                        locationPendingLabel = locatingLocationText,
                        // 点地点卡 = 切换显示精度（细 → 粗 → 回到细）；
                        // 长按才打开菜单（直接选档 / 删除）。
                        onLocationTap = { lineIndex ->
                            state.cycleLocationPrecision(lineIndex)?.let { updated ->
                                onLocationPrecisionChange(updated.displayPrecision)
                            }
                        },
                        onImageTap = { lineIndex, imageIndex, origin ->
                            val sources = state.lines.getOrNull(lineIndex)?.images?.map { it.src }
                            if (!sources.isNullOrEmpty()) {
                                imagePreview = EditorImagePreviewRequest(
                                    sources = sources,
                                    index = imageIndex.coerceIn(0, sources.lastIndex),
                                    origin = origin,
                                )
                            }
                        },
                        onCardLongPress = { lineIndex -> cardMenuIndex = lineIndex },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        minHeight = EditorLayout.minInputHeight(fontScale),
                    )
                }
            }
        }

        // 格式栏：悬浮面板（28dp 圆角 + shadow-2），贴键盘上方 8dp / 手势条上方 8dp。
        // 宽度按规范 §3.3 的预算走**页面宽 − 2×8**（不是正文列宽）：那一行 384dp 要在
        // 412dp 手机上放得下，靠的就是这 8dp 的外边距；宽屏再被 660 卡住。
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth()) {
            DiaryFormatBar(
                activeBlock = EditorBlockStyle.fromPartStyle(currentLine.blockStyle),
                flags = flags,
                isQuote = currentLine.blockStyle == ContentPartStyle.quote,
                isList = currentLine.isListItem,
                isTodo = currentLine.isTodoItem,
                isImage = currentLine.isImage,
                isCentered = currentLine.align == EditorModel.ALIGN_CENTER,
                // IME 组合期间禁用整栏（[FormatGate]：组合区里改 span 会被输入法覆盖）；
                // 居中还要额外过一道"与列表/引用/待办互斥"（规则 5）——判据是**整个选区**，
                // 只要选中的行里有一行是那三类，就置灰（不再是只看光标那一行）。
                // 卡片是独立的内容块：光标即使落在卡片行上，段落样式按钮也不该改它。
                enabled = !state.composing && !currentLine.isCard,
                centerEnabled = state.centerEnabled && !currentLine.isCard,
                styleMenuOpen = styleMenuOpen,
                onStyleMenuChange = { styleMenuOpen = it },
                // 段落样式菜单：**只应用、不切换**（大标题/小标题/正文是六选一里的三项）。
                // 六种段落格式与四种行内样式的接线统一在 `EditorFormatActions` 里
                // （那一层有单测逐个按钮驱动；这里只负责菜单开关与界面状态）
                onBlockStyle = { style ->
                    styleMenuOpen = false
                    EditorFormatActions.applyBlockStyle(state, style)
                },
                onToggleCenter = { EditorFormatActions.toggleCenter(state) },
                onToggleList = { EditorFormatActions.toggleList(state) },
                onToggleQuote = { EditorFormatActions.toggleQuote(state) },
                onToggleTodo = { EditorFormatActions.toggleTodo(state) },
                onToggleInline = { flag -> EditorFormatActions.toggleInline(state, flag) },
                modifier = Modifier.fillMaxWidth(),
            )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

        // ---- 浮层：两个菜单都画在这里（同一个窗口 → 打开菜单不收键盘）----------------
        //
        // 对齐到「格式栏上沿」：格式栏高 56 + 与它的间距 8 + 内容底边距 8 = 72dp。
        // 两者共用同一条对齐，因此段落样式菜单与精度菜单出现在**同一个位置**，
        // 与 iOS 的 `Menu` 一样是"从格式栏长出来的"。
        AnchoredMenu(
            expanded = styleMenuOpen,
            onDismiss = { styleMenuOpen = false },
            alignment = Alignment.BottomStart,
            modifier = Modifier.padding(start = 8.dp, bottom = MenuBarOffset),
            paneTitle = stringResource(R.string.editor_tool_style),
        ) {
            ParagraphStyleMenu(
                activeBlock = EditorBlockStyle.fromPartStyle(currentLine.blockStyle),
                onSelect = { style ->
                    styleMenuOpen = false
                    state.apply { EditorModel.setBlockStyle(it, state.lineRange, style.partStyle) }
                },
            )
        }
        // 卡片操作菜单：长按卡片打开。地点卡列出可表达的精度档 + 删除；
        // 图片卡只给删除（点图片本身是全屏预览）。
        val menuIndex = cardMenuIndex
        val menuCard: DiaryCard? = menuIndex?.let { index ->
            state.lines.getOrNull(index)?.takeIf { it.pendingLocationId == null }?.card
        }
        AnchoredMenu(
            expanded = menuCard != null,
            onDismiss = { cardMenuIndex = null },
            alignment = Alignment.BottomStart,
            modifier = Modifier.padding(start = 8.dp, bottom = MenuBarOffset),
            paneTitle = stringResource(R.string.card_actions),
        ) {
            val index = menuIndex
            if (index == null || menuCard == null) return@AnchoredMenu
            when (menuCard) {
                is DiaryCard.Location -> {
                    val location = menuCard.location
                    val cardPrecision = LocationCardRules.effectiveDisplayPrecision(location)
                    LocationCardRules.availableLevels(location).forEach { option ->
                        AnchoredMenuItem(
                            label = locPrecisionLabel(option),
                            selected = option == cardPrecision,
                            trailingIcon = if (option == cardPrecision) Icons.Filled.Check else null,
                            onClick = {
                                cardMenuIndex = null
                                val updated = LocationCardRules.withDisplayPrecision(location, option)
                                state.updateLocation(index, updated)
                                onLocationPrecisionChange(updated.displayPrecision)
                            },
                        )
                    }
                    DiaryHorizontalDivider()
                    AnchoredMenuItem(
                        label = stringResource(R.string.location_card_delete),
                        selected = false,
                        trailingIcon = Icons.Filled.Delete,
                        destructive = true,
                        onClick = {
                            cardMenuIndex = null
                            state.deleteCard(index)
                        },
                    )
                }

                is DiaryCard.Images -> {
                    AnchoredMenuItem(
                        label = stringResource(R.string.card_delete),
                        selected = false,
                        trailingIcon = Icons.Filled.Delete,
                        destructive = true,
                        onClick = {
                            cardMenuIndex = null
                            state.deleteCard(index)
                        },
                    )
                }

                null -> Unit
            }
        }

        // 插图失败 / 提示（不阻塞键盘）
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = MenuBarOffset),
        )
        // 导入中的轻量进度：贴在格式栏上方，不抢焦点、不挡 IME
        if (importingImage) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = MenuBarOffset)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = importingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 图片卡全屏预览：滑动翻页，缺图时按需从 MediaStore 解码。
        val preview = imagePreview
        if (preview != null) {
            DiaryImageGalleryPreview(
                sources = preview.sources,
                initialIndex = preview.index,
                // 先按原始分辨率解码；失败/未注入时回退到已预载的 1600px 显示图。
                load = { src ->
                    loadOriginalImage(src)?.asImageBitmap()
                        ?: images[src]?.asImageBitmap()
                        ?: loadImage(src, MediaStore.PREVIEW_MAX_PIXEL)?.asImageBitmap()
                },
                onDismiss = { imagePreview = null },
                origin = preview.origin,
            )
        }
    }
}

/** 编辑器里点开图片卡时的预览请求：图片源顺序 + 起始下标。 */
private data class EditorImagePreviewRequest(
    val sources: List<String>,
    val index: Int,
    val origin: ImagePreviewOrigin? = null,
)

/** 菜单底边距：格式栏（56）+ 与它的间距（8）+ 页面底边距（8）。 */
private val MenuBarOffset = 72.dp

/**
 * 顶栏驱动编辑器的把手（宿主 `remember` 一个，编辑器在组合时把动作挂上来）。
 *
 * 这样顶栏的「插图 / 插入地点 / 保存」不必把编辑器的状态提升到宿主：
 * 编辑器仍是一个自洽的组件，`DiaryPageScreen` 只拿到 [dirty] 与三个动作。
 */
class EditorActions {
    internal var onInsertImage: () -> Unit = {}
    internal var onInsertLocation: () -> Unit = {}
    internal var onSave: () -> Unit = {}
    internal var onDismissKeyboard: () -> Unit = {}
    internal var onFlushDraft: () -> Unit = {}
    internal var onCancelPendingLocation: () -> Unit = {}

    /** 有未保存内容（顶栏据此决定返回是否拦截）。 */
    var dirty: Boolean by mutableStateOf(false)

    /** 正在获取位置：顶栏按钮显示进度并禁用重复点击。 */
    var locatingLocation: Boolean by mutableStateOf(false)

    fun insertImage() = onInsertImage()
    fun insertLocation() = onInsertLocation()
    fun save() = onSave()

    /** 点顶栏空白 / 内容空白时收键盘（规范 §3.8）。 */
    fun dismissKeyboard() = onDismissKeyboard()

    /**
     * 把编辑器当前内容立刻上报给宿主（同步更新 controller 的 pendingDraft 并重启 250ms 去抖）。
     *
     * 本方法本身不写盘；进后台等要立即落盘的路径，调用方还需紧接着调用
     * `viewModel.flushEditorDraft()`。
     */
    fun flushDraft() = onFlushDraft()

    /** 返回时取消还在进行的定位并移除「定位中」占位。 */
    fun cancelPendingLocation() = onCancelPendingLocation()
}

/** 一次最多选几张图（Photo Picker 的 `maxItems`；与 iOS 多图上限同量级）。 */
private const val MAX_IMAGES_PER_PICK = 9

/** 编辑页的版面常量。 */
object EditorLayout {
    /** 正文列宽上限（与阅读态同一条公式：`min(660, 宽 − 32)`）。 */
    const val CONTENT_MAX_WIDTH = 660f

    /** 输入区最小高度：160dp × 正文字号系数（规范 §3.1，AX5 约 240dp）。 */
    @Composable
    fun minInputHeight(fontScale: Float) =
        EditorTypography.minimumInputHeight * DynamicTypeMetrics.effectiveMultiplier(16f, fontScale)
}

/** 编辑顶栏下独立的日期上下文行：不绑定输入区，2.0× 下允许自然变高换行。 */
@Composable
private fun EditorDateContext(dayTitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.page, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = AppIcons.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.padding(top = 1.dp).size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = dayTitle,
            modifier = Modifier.weight(1f),
            style = JustDiaryExpressiveType.listSupporting(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 地点卡在编辑器里的外观（与阅读态/首页预览同一套语义色与尺寸）。
 *
 * 宽度由 [EditorTextArea] 按实际可用宽度补上（那里才知道卡片内容区的宽度）。
 */
@Composable
private fun rememberLocationCardStyle(fontScale: Float): LocationCardStyle {
    val density = LocalDensity.current
    val background = MaterialTheme.colorScheme.surfaceContainerLow
    val border = LocalJustDiaryColors.current.contentBorder
    val borderWidth = if (LocalIncreasedContrast.current) {
        JustDiaryElevation.borderWidthStrong
    } else {
        JustDiaryElevation.borderWidth
    }
    val pin = MaterialTheme.colorScheme.primary
    val text = MaterialTheme.colorScheme.onSurface
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    // 与阅读/首页的 MaterialTheme.typography.bodyMedium / labelSmall 同一把动态字号尺子：
    // 14sp 正文封顶 1.65x，11sp 标签封顶 1.75x；不能直接 sp.toPx() 线性乘 fontScale。
    val bodyMultiplier = DynamicTypeMetrics.effectiveMultiplier(14f, fontScale)
    val labelMultiplier = DynamicTypeMetrics.effectiveMultiplier(11f, fontScale)
    return remember(
        density, background, border, borderWidth, pin, text, label, bodyMultiplier, labelMultiplier,
    ) {
        val cardHeight = (LocationCardMetrics.minHeight.value * bodyMultiplier) * density.density
        LocationCardStyle(
            widthPx = 0,
            backgroundColor = background.toArgb(),
            borderColor = border.toArgb(),
            borderWidthPx = with(density) { borderWidth.toPx() },
            pinColor = pin.toArgb(),
            textColor = text.toArgb(),
            labelColor = label.toArgb(),
            chevronColor = label.toArgb(),
            cornerRadiusPx = with(density) { Radius.field.toPx() },
            horizontalPaddingPx = with(density) { LocationCardMetrics.horizontalPadding.toPx() }.toInt(),
            verticalPaddingPx = with(density) { LocationCardMetrics.verticalPadding.toPx() }.toInt(),
            iconSizePx = with(density) { LocationCardMetrics.iconSize.toPx() }.toInt(),
            textSizePx = 14f * bodyMultiplier * density.density,
            labelSizePx = 11f * labelMultiplier * density.density,
            lineSpacingPx = with(density) { 4.dp.toPx() },
            oneLineHeightPx = cardHeight.toInt(),
            twoLineHeightPx = cardHeight.toInt(),
            paragraphSpacingPx = with(density) { BlockGeometry.ParagraphGap.toPx() }.toInt(),
            // 编辑态不再画"可点"的右箭头与精度标签：点击卡片本身就是切精度，
            // 当前档位在长按菜单里有勾选；卡片外观因此与阅读态更接近。
            showChevron = false,
            showPrecisionLabel = false,
            lineHeightPx = 20f * bodyMultiplier * density.density,
            labelLineHeightPx = 16f * labelMultiplier * density.density,
            iconTextGapPx = with(density) { LocationCardMetrics.iconTextGap.toPx() }.toInt(),
            chevronWidthPx = with(density) { 18.dp.toPx() }.toInt(),
        )
    }
}

/**
 * 段落样式 → 编辑器排版（px）。字号/行高来自 M3 角色，段后距 8dp（规范 §2.5）。
 *
 * 这四个值随主题与系统字号变化，所以在这里解析一次、以纯数据传进桥接层。
 */
@Composable
private fun rememberBlockMetrics(): (String) -> BlockMetrics {
    val density = LocalDensity.current
    val styles: Map<String, TextStyle> = mapOf(
        ContentPartStyle.title to EditorTypography.textStyleFor(ContentPartStyle.title),
        ContentPartStyle.heading to EditorTypography.textStyleFor(ContentPartStyle.heading),
        ContentPartStyle.quote to EditorTypography.textStyleFor(ContentPartStyle.quote),
        ContentPartStyle.body to EditorTypography.textStyleFor(ContentPartStyle.body),
    )
    val paragraphSpacingPx = with(density) { BlockGeometry.ParagraphGap.toPx() }.toInt()
    return remember(density, styles) {
        { style ->
            // 字号 / 行高 / **字距 / 字重**统一走 [blockMetricsOf]：阅读态的 M3 角色带
            // letterSpacing（正文 0.5sp、引用 0.25sp），早先编辑态只同步字号与行高，
            // 两边同一段文字的换行位置就会不同（用户反馈的"排版不一致"）。
            blockMetricsOf(
                style = styles[style] ?: styles.getValue(ContentPartStyle.body),
                density = density,
                paragraphSpacingPx = paragraphSpacingPx,
            )
        }
    }
}

/**
 * 引用段的外观（编辑态）。**参数与阅读态、首页预览逐项相同**（[BlockGeometry]）：
 * `surfaceContainerHigh` 底 + 4dp 圆角 + 上下 6dp + 左侧 4dp 竖条 + 文字内缩 16dp。
 *
 * 编辑态以前只挂了块样式 span，点「引用」时正文外观**逐像素不变**（R30 记的 F1）——
 * 而阅读态与 iOS 编辑态都是有底的。这里把这套几何交给 `DiaryEditText.onDraw` 画
 * （**不能**用 `LineBackgroundSpan`：平台先画光标、再画行背景 span，底会把光标盖住，
 * 见 [QuoteStyle] 与 R33 的记录）。
 */
@Composable
private fun rememberQuoteStyle(): QuoteStyle {
    val density = LocalDensity.current
    val background = MaterialTheme.colorScheme.surfaceContainerHigh
    val bar = MaterialTheme.colorScheme.outlineVariant
    return remember(density, background, bar) {
        QuoteStyle(
            backgroundColor = background.toArgb(),
            cornerRadiusPx = with(density) { BlockGeometry.QuoteRadius.toPx() },
            textInsetPx = with(density) { BlockGeometry.QuoteTextInset.toPx() }.toInt(),
            paddingVerticalPx = with(density) { BlockGeometry.QuotePadding.toPx() }.toInt(),
            barLeadingPx = with(density) { BlockGeometry.QuoteBarLeading.toPx() },
            barWidthPx = with(density) { BlockGeometry.QuoteBarWidth.toPx() },
            barInsetPx = with(density) { BlockGeometry.QuoteBarInset.toPx() },
            barRadiusPx = with(density) { BlockGeometry.QuoteBarRadius.toPx() },
            barColor = bar.toArgb(),
            // ⚠️ 必须与段落排版里的段距是同一个值（引用底的末行要把它减掉）
            paragraphSpacingPx = with(density) { BlockGeometry.ParagraphGap.toPx() }.toInt(),
        )
    }
}

/**
 * 列表 / 待办的标记（编辑态）：几何全部来自 [BlockGeometry]，颜色用 M3 语义色 ——
 * 与阅读态的 `BulletRow` / `TodoBox` 是同一套数（那边按 dp 直接用同一批常量）。
 */
@Composable
private fun rememberMarkerStyle(): MarkerStyle {
    val density = LocalDensity.current
    val outline = MaterialTheme.colorScheme.onSurfaceVariant
    val fill = MaterialTheme.colorScheme.primary
    val onFill = MaterialTheme.colorScheme.onPrimary
    return remember(density, outline, fill, onFill) {
        MarkerStyle(
            indentPx = with(density) { BlockGeometry.MarkerIndent.toPx() }.toInt(),
            centerXPx = with(density) { BlockGeometry.MarkerSlot.toPx() } / 2f,
            bulletDiameterPx = with(density) { BlockGeometry.BulletSize.toPx() },
            checkboxSizePx = with(density) { BlockGeometry.CheckboxSize.toPx() },
            checkboxRadiusPx = with(density) { BlockGeometry.CheckboxRadius.toPx() },
            checkboxBorderPx = with(density) { BlockGeometry.CheckboxBorder.toPx() },
            outlineColor = outline.toArgb(),
            fillColor = fill.toArgb(),
            checkColor = onFill.toArgb(),
            doneTextColor = outline.toArgb(),
        )
    }
}

/**
 * 图片行的外观（编辑态）：圆角与上下留白**与阅读态的 `InlineImage` 同源**
 * （`Radius.image` / `ReadLayout.IMAGE_SPACING`），占位色用阅读态的 `surfaceContainerHighest`。
 *
 * 阅读态是 Compose `Image`，圆角与留白由布局直接给；编辑态是 `ImageSpan`，
 * 平台只把 drawable 塞进行里 —— 所以这两项必须由 [RoundedImageDrawable] 自己带。
 */
@Composable
private fun rememberImageStyle(): ImageStyle {
    val density = LocalDensity.current
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    return remember(density, placeholder) {
        ImageStyle(
            verticalPaddingPx = with(density) { ReadLayout.IMAGE_SPACING.dp.toPx() }.toInt(),
            cornerRadiusPx = with(density) { Radius.image.toPx() },
            placeholderColor = placeholder.toArgb(),
        )
    }
}

/**
 * 多图卡的外观：固定 220dp 高、12dp 圆角、8dp 图间距，右侧露出下一张。
 *
 * 与阅读态/首页的 `DiaryImageCard` 同参数：单页是正方形，最大 280dp；
 * 宽度与高度由 [EditorTextArea] 按实际可用宽度算成 px。
 */
@Composable
internal fun rememberGalleryStyle(): GalleryStyle {
    val density = LocalDensity.current
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    val indicatorBackground = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
    val indicatorText = MaterialTheme.colorScheme.onSurface
    return remember(density, placeholder, indicatorBackground, indicatorText) {
        GalleryStyle(
            widthPx = 0,
            heightPx = 0,
            verticalPaddingPx = with(density) { ReadLayout.IMAGE_SPACING.dp.toPx() }.toInt(),
            itemWidthRatio = ReadLayout.GALLERY_ITEM_RATIO.toFloat(),
            maxItemWidthPx = with(density) { ReadLayout.GALLERY_MAX_ITEM.dp.toPx() }.toInt(),
            gapPx = with(density) { ReadLayout.GALLERY_PAGE_SPACING.dp.toPx() }.toInt(),
            cornerRadiusPx = with(density) { Radius.image.toPx() },
            placeholderColor = placeholder.toArgb(),
            indicatorBackgroundColor = indicatorBackground.toArgb(),
            indicatorTextColor = indicatorText.toArgb(),
            // 「2 / 5」角标也走 DynamicTypeMetrics 的逐档封顶，不再直接 11.sp × 系统 fontScale。
            indicatorTextSizePx = with(density) {
                DynamicTypeMetrics.effectiveSp(11.dp, density.fontScale).toPx()
            },
            indicatorPaddingPx = with(density) { 6.dp.toPx() }.toInt(),
            paragraphSpacingPx = with(density) { BlockGeometry.ParagraphGap.toPx() }.toInt(),
        )
    }
}

/** 收键盘：清焦点 + 主动收起 IME（Android 的 `clearFocus` 不保证收起）。 */
private fun dismissKeyboard(
    context: android.content.Context,
    editText: AppCompatEditText?,
    focusManager: FocusManager,
) {
    focusManager.clearFocus()
    val view = editText ?: return
    view.clearFocus()
    val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
}

/** 与进入编辑时的快照比较，判断是否有改动（决定"放弃修改"是否需要确认）。 */
private fun hasChanges(
    state: EditorTextState,
    initialLines: List<EditorLine>,
): Boolean = EditorModel.linesToParts(state.lines) != EditorModel.linesToParts(initialLines)

/**
 * 保存载荷：内容 + **这一刻的起始时刻**。地点卡已经在 `parts` 里，保存时无需额外快照。
 */
data class EditorSavePayload(
    val parts: List<ContentPart>,
    val startTimeUtc: Long,
)

/** 一张已导入应用目录的图片（`MediaStore.importImage` 的结果）。 */
data class ImportedImage(val src: String, val width: Double?, val height: Double?)

private fun buildPayload(
    lines: List<EditorLine>,
    startTimeUtc: Long,
): EditorSavePayload = EditorSavePayload(
    parts = EditorModel.linesToParts(lines),
    // 开始时间**永远**记录，与 `auto_time` 无关：
    // `day_key` / `created_utc` / 排序都依赖它，写 0 或改写都会破坏跨端契约。
    startTimeUtc = startTimeUtc,
)

private val PLACEHOLDER_NEW: String
    @Composable get() = stringResource(R.string.editor_placeholder_new)
private val PLACEHOLDER_EDIT: String
    @Composable get() = stringResource(R.string.editor_placeholder_existing)
