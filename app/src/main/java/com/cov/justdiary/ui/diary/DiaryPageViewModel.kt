package com.cov.justdiary.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.EditorDraft
import com.cov.justdiary.service.LocationCaptureResult
import com.cov.justdiary.service.LocationCardRules
import com.cov.justdiary.service.LocationFix
import com.cov.justdiary.service.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 日记页状态。对应 iOS `ViewModels/DiaryViewModel.swift`（534 行，本页是全 app 最重的一块）。
 *
 * ## 一个页面、两种形态
 *
 * iOS 把"读"和"写"放在同一个 `DiaryPageView` 里，用 `isRead` 切换。Android 侧保持同样的模型：
 * [DiaryPageState.isRead] 为真时渲染 [DiaryReadScreen]，为假时渲染 [EditorScreen]，
 * 因此"从阅读态点某个片段进编辑"仍然只有一条路径，不会出现两个栈。
 *
 * ## 地点卡
 *
 * 2.0 起地点是正文内容：编辑器手动插入、以 `ContentLocation` 存在 `content_json` 里；
 * 本 ViewModel 只负责"取点 + 反地理编码 + 构造卡片"的捕获链路，插入与改精度由编辑器完成。
 *
 * ## 与 iOS 的差异
 *
 * | iOS | Android |
 * | --- | --- |
 * | `RichEditorController` 直接持有 `UITextView` | 编辑内容是 `List<EditorLine>`（纯模型），由 `EditorScreen` 持有；保存时通过 `onSave(EditorSavePayload)` 回投 |
 * | `NotificationCenter.diaryVersionChanged` | 显式的 `refresh()` 调用 |
 * | `onDismiss` 闭包 | [DiaryPageState.requestDismiss] 一次性标志，由宿主导航消费 |
 */
class DiaryPageViewModel(private val container: AppContainer) : ViewModel() {


    private val _state = MutableStateFlow(DiaryPageState())
    val state: StateFlow<DiaryPageState> = _state.asStateFlow()

    private val drafts = container.editorDrafts
    private var draftSaveJob: Job? = null
    private var pendingDraft: EditorDraft? = null
    private var pendingDraftKey: String? = null

    private var searchJob: Job? = null

    private val shareController by lazy {
        DiaryPageShareController(
            container = container,
            scope = viewModelScope,
            state = { _state.value },
            update = { _state.value = it },
        )
    }


    /** 打开某一天。`dayKey` 为空表示"今天"。 */
    /**
     * 打开某一天。
     *
     * [startInWrite] 为 true 时，**在 `reload()` 之后**直接进入编辑态 ——
     * 顺序很重要：`reload()` 是异步的，但它会把 `isRead` 复位成阅读态；
     * 先 `enterWrite()` 会被它覆盖回去（实测：面板点「写日记」仍然停在阅读页）。
     */
    fun open(dayKey: String?, startInWrite: Boolean = false) {
        val settings = container.settings.load()
        val today = DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour)
        val key = dayKey?.takeIf { it.isNotBlank() } ?: today
        _state.value = _state.value.copy(
            dayKey = key,
            todayKey = today,
            actualDayKey = key,
            startTimeUtc = System.currentTimeMillis(),
            settings = settings,
            hits = emptyList(),
            hitIndex = 0,
            searchText = "",
            showSearch = false,
            editorDraft = null,
            requestDismiss = false,
            alert = null,
            pendingSave = null,
            isRead = true,
            editingIndex = null,
            selectMode = false,
            selectedIds = emptySet(),
        )
        viewModelScope.launch {
            reload()
            if (startInWrite) enterWrite()
        }
    }

    fun refreshSettings() {
        val settings = container.settings.load()
        _state.value = _state.value.copy(
            settings = settings,
            todayKey = DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour),
        )
    }

    // ------------------------------------------------------------------ 草稿（P0-1）

    /** `dayKey#blockId` / `dayKey#new`；只用于落盘键，不进 UI。 */
    private fun draftKey(dayKey: String, blockId: Long?): String =
        "${dayKey.ifEmpty { "-" }}#${blockId ?: "new"}"

    private fun draftKeyFor(state: DiaryPageState = _state.value): String {
        val blockId = state.editingIndex?.let { state.blocks.getOrNull(it)?.id }
        return draftKey(state.actualDayKey.ifEmpty { state.dayKey }, blockId)
    }

    /**
     * 进入编辑时读草稿；已有片段且草稿与库内容完全一致时，视为“保存过的旧草稿”清掉。
     */
    private fun loadDraftFor(dayKey: String, blockId: Long?): EditorDraft? {
        val key = draftKey(dayKey, blockId)
        val draft = drafts.load(key) ?: return null
        if (draft.contentJson.isBlank()) {
            drafts.clear(key)
            return null
        }
        if (blockId != null) {
            val block = _state.value.blocks.firstOrNull { it.id == blockId }
            val cached = _state.value.partsByBlock[blockId]
            val same = block != null && runCatching {
                (cached ?: ContentFlatten.parseContent(block.contentJson)) ==
                    ContentFlatten.parseContent(draft.contentJson)
            }.getOrDefault(false)
            if (same) {
                drafts.clear(key)
                return null
            }
        }
        return draft
    }

    /**
     * 编辑器每次（防抖后）上报最新内容。先更新内存里的待写草稿，再在 IO 上落盘；
     * 配置变更时 ViewModel 不销毁，进程被杀时由 [flushEditorDraft] 兜底。
     */
    fun onEditorDraftChanged(draft: EditorDraft) {
        if (_state.value.isRead || _state.value.selectMode) return
        val key = draftKeyFor()
        pendingDraft = draft
        pendingDraftKey = key
        _state.value = _state.value.copy(editorDraft = draft)
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(DRAFT_SAVE_DEBOUNCE_MS)
            drafts.save(key, draft)
        }
    }

    /** Activity 进入后台前把内存里的最新草稿同步落盘（进程随时可能被回收）。 */
    fun flushEditorDraft() {
        val draft = pendingDraft ?: return
        val key = pendingDraftKey ?: return
        draftSaveJob?.cancel()
        drafts.save(key, draft)
    }

    /** 保存 / 放弃 / 空内容退出时清掉当前草稿。 */
    private fun clearEditorDraft(key: String = draftKeyFor()) {
        draftSaveJob?.cancel()
        draftSaveJob = null
        pendingDraft = null
        pendingDraftKey = null
        drafts.clear(key)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val protected = drafts.referencedImageSources()
                container.repository.cleanupOrphanImages(protected)
            }.onFailure { Log.db.w("放弃草稿后清理孤儿图片失败：${it.message}") }
        }
        if (_state.value.editorDraft != null) {
            _state.value = _state.value.copy(editorDraft = null)
        }
    }

    override fun onCleared() {
        draftSaveJob?.cancel()
        // 兜底：极端情况下 ON_STOP 没跑到；写文件很小，阻塞一下换不丢稿。
        runCatching {
            val draft = pendingDraft
            val key = pendingDraftKey
            if (draft != null && key != null) drafts.save(key, draft)
        }
        super.onCleared()
    }
    /**
     * 重新从库里读这一天（从别处返回、或收到"数据变过"的通知时）。
     *
     * **编辑 / 多选态只换数据，不动形态**：`reload(showRead = true)` 会把 `isRead` 复位成阅读态、
     * 清空 `editingIndex` 与选中集合 —— iOS 的 `.diaryVersionChanged → load()` 就是这么干的，
     * 结果是"正在写的内容被写库通知踢掉"（规范 §1 与本页不变量 7：**这个坑不迁移**）。
     * 保存 / 删除走的仍是 `reload()`（那两处本来就要回到阅读态）。
     */
    fun refresh() {
        val keepMode = !_state.value.isRead || _state.value.selectMode
        viewModelScope.launch { reload(showRead = !keepMode) }
    }

    private suspend fun reload(showRead: Boolean = true) {
        val key = _state.value.actualDayKey.ifEmpty { _state.value.dayKey }
        val diary = runCatching { container.repository.getDiaryByDay(key) }
            .onFailure { Log.db.w("读取 $key 失败：${it.message}") }
            .getOrNull()
        val blocks = if (diary == null) {
            emptyList()
        } else {
            runCatching { container.repository.getBlocks(diary.id) }
                .onFailure { Log.db.w("读取片段失败：${it.message}") }
                .getOrDefault(emptyList())
        }
        // P2-6b：JSON 解析放在 Default，且只解析一次；阅读页/页内搜索/编辑都读这份缓存。
        val partsByBlock = withContext(Dispatchers.Default) {
            blocks.associate { it.id to ContentFlatten.parseContent(it.contentJson) }
        }
        _state.value = _state.value.copy(
            blocks = blocks,
            partsByBlock = partsByBlock,
            isRead = if (showRead) true else _state.value.isRead,
            editingIndex = if (showRead) null else _state.value.editingIndex,
            selectMode = if (showRead) false else _state.value.selectMode,
            selectedIds = if (showRead) emptySet() else _state.value.selectedIds,
        )
        if (showRead) recomputeHits()
    }

    // ------------------------------------------------------------------ 模式切换

    /** 点"写点什么"：新建片段。历史日期不允许（与 iOS 一致）。 */
    fun enterWrite() {
        if (!_state.value.canEditToday) {
            _state.value = _state.value.copy(alert = DiaryPageAlert.HistoryNoAdd)
            return
        }
        val draft = loadDraftFor(_state.value.actualDayKey, null)
        _state.value = _state.value.copy(
            loadParts = emptyList(),
            editorDraft = draft,
            // 新建片段没有"原文"可回退；不清空的话，放弃修改会恢复上一次编辑的片段
            loadToken = _state.value.loadToken + 1,
            isRead = false,
            editingIndex = null,
            startTimeUtc = System.currentTimeMillis(),
            selectedIds = emptySet(),
            selectMode = false,
        )
    }

    /** 点某个片段进编辑。历史日期要 `allow_history_edit`。 */
    fun enterEditBlock(index: Int) {
        val current = _state.value
        if (index !in current.blocks.indices) return
        if (!current.canEditToday && !current.settings.allowHistoryEdit) {
            _state.value = current.copy(alert = DiaryPageAlert.ReadOnly)
            return
        }
        val block = current.blocks[index]
        val parts = current.partsByBlock[block.id] ?: ContentFlatten.parseContent(block.contentJson)
        val draft = loadDraftFor(current.actualDayKey, block.id)
        _state.value = current.copy(
            editingIndex = index,
            loadParts = parts,
            editorDraft = draft,
            loadToken = current.loadToken + 1,
            isRead = false,
            startTimeUtc = block.startTimeUtc,
            selectMode = false,
            selectedIds = emptySet(),
        )
    }

    /** 长按某个片段进入多选。 */
    fun enterSelect(blockId: Long) {
        val current = _state.value
        if (!current.canEditToday && !current.settings.allowHistoryEdit) {
            _state.value = current.copy(alert = DiaryPageAlert.ReadOnly)
            return
        }
        _state.value = current.copy(selectMode = true, selectedIds = current.selectedIds + blockId)
    }

    fun toggleSelection(blockId: Long) {
        val selected = _state.value.selectedIds
        _state.value = _state.value.copy(
            selectedIds = if (blockId in selected) selected - blockId else selected + blockId,
        )
    }

    /** 多选态下点"删除"：先确认。 */
    fun confirmDeleteSelected() {
        val ids = _state.value.selectedIds.toList()
        if (ids.isEmpty()) return
        _state.value = _state.value.copy(
            alert = DiaryPageAlert.DeleteConfirm(ids.size),
            pendingDeleteIds = ids,
        )
    }

    /**
     * 读页卡片的「删除」无障碍动作：只删这一条（P1-13）。
     *
     * 不进入多选态 —— TalkBack 用户执行动作后应当直接看到确认框，而不是界面上多出
     * 一个看不见的选中项。
     */
    fun confirmDeleteBlock(blockId: Long) {
        val current = _state.value
        if (!current.canEditToday && !current.settings.allowHistoryEdit) {
            _state.value = current.copy(alert = DiaryPageAlert.ReadOnly)
            return
        }
        _state.value = current.copy(
            alert = DiaryPageAlert.DeleteConfirm(1),
            pendingDeleteIds = listOf(blockId),
        )
    }

    fun performDeleteSelected() {
        // 正常路径是 `confirmDeleteSelected` / `confirmDeleteBlock` 先填好 pending；
        // 直接调用（测试 / 旧的内部调用）时退回当前多选集合，保持原有语义。
        val ids = _state.value.pendingDeleteIds.ifEmpty { _state.value.selectedIds.toList() }
        _state.value = _state.value.copy(
            alert = null,
            pendingDeleteIds = emptyList(),
            selectMode = false,
            selectedIds = emptySet(),
        )
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { container.repository.deleteBlocks(ids) }
                .onFailure { Log.editor.e("删除片段失败：${it.message}") }
            reload()
        }
    }

    /**
     * 返回键 / 左上角返回。三态的优先级与 iOS `handleBack` 一致：
     *
     * 1. **多选** → 退出多选，页面不关；
     * 2. **编辑且编辑器非空** → 先问「退出编辑」；
     * 3. **编辑且编辑器为空** → 直接回本页的阅读态（**不关页**，iOS E1）；
     * 4. 阅读 → 关闭整页。
     *
     * 第 3 条原先写成了 `close()`：在编辑页按一次返回会直接回首页，
     * 用户看到的是"这一天整个被关掉了"，而不是"回到刚才读的那一页"（真机实测）。
     */
    fun handleBack(editorHasContent: Boolean) {
        val current = _state.value
        if (current.selectMode) {
            _state.value = current.copy(selectMode = false, selectedIds = emptySet())
            return
        }
        if (!current.isRead) {
            if (editorHasContent) {
                _state.value = current.copy(alert = DiaryPageAlert.ExitConfirm)
            } else {
                showRead()
            }
            return
        }
        close()
    }

    /**
     * 回到本页的阅读态（**不关页**），并清掉当前草稿。
     *
     * 保存后、空内容退出时走这里；有未保存内容时由 [exitKeepDraft] /
     * [exitDiscardDraft] 二选一。
     */
    fun showRead() {
        clearEditorDraft()
        leaveEditor()
    }

    /** 返回二选一：保留草稿，回到阅读态。再次进入编辑器时草稿会被恢复。 */
    fun exitKeepDraft() {
        draftSaveJob?.cancel()
        pendingDraft?.let { draft ->
            pendingDraftKey?.let { key -> drafts.save(key, draft) }
        }
        leaveEditor()
    }

    /** 返回二选一：舍弃草稿，回到阅读态。 */
    fun exitDiscardDraft() {
        clearEditorDraft()
        leaveEditor()
    }

    private fun leaveEditor() {
        _state.value = _state.value.copy(
            isRead = true,
            editingIndex = null,
            selectMode = false,
            selectedIds = emptySet(),
            alert = null,
        )
    }

    fun close() {
        _state.value = _state.value.copy(requestDismiss = true)
    }

    fun consumeDismiss() {
        _state.value = _state.value.copy(requestDismiss = false)
    }

    fun consumeAlert() {
        _state.value = _state.value.copy(alert = null, pendingDeleteIds = emptyList())
    }

    fun consumeShareImage() {
        _state.value = _state.value.copy(shareImageFile = null)
    }

    // ------------------------------------------------------------------ 保存

    /** 编辑器点了保存。`payload.parts` 已经是编辑器的最终内容。 */
    fun save(payload: EditorSavePayload) {
        val current = _state.value
        if (payload.parts.isEmpty()) {
            // 空内容 = 什么都没写：新建时直接退出，编辑已有片段时回到阅读态
            clearEditorDraft()
            if (current.isEditingExistingBlock || current.blocks.isNotEmpty()) {
                _state.value = current.copy(isRead = true, editingIndex = null)
            } else {
                close()
            }
            return
        }
        val contentJson = ContentFlatten.serializeContent(payload.parts)
        val index = current.editingIndex
        if (index != null && index in current.blocks.indices) {
            val block = current.blocks[index]
            viewModelScope.launch {
                runCatching {
                    container.repository.updateBlockContent(blockId = block.id, contentJson = contentJson)
                }.onFailure {
                    Log.editor.e("保存片段失败：${it.message}")
                    _state.value = _state.value.copy(alert = DiaryPageAlert.SaveFailed)
                    return@launch
                }
                clearEditorDraft()
                reload()
            }
            return
        }

        // ---- 新建片段：跨日确认 → 落库 ----
        val pending = DiaryPagePendingBlock(
            contentJson = contentJson,
            startTimeUtc = payload.startTimeUtc,
        )
        // 已经点过保存、弹窗还开着时再点一次：用**新内容**刷新待写入项，不叠加弹窗。
        _state.value = current.copy(pendingSave = pending)
        promptCrossDayOrInsert()
    }

    /** 取消这次保存（两个确认弹窗共用的"取消"）。 */
    fun cancelPendingSave() {
        _state.value = _state.value.copy(alert = null, pendingSave = null)
    }

    /** 跨日确认后继续（内容来自 [DiaryPageState.pendingSave]）。 */
    fun confirmCrossDay() {
        val alert = _state.value.alert as? DiaryPageAlert.CrossDay ?: return
        val pending = _state.value.pendingSave ?: return
        insertBlock(alert.dayKey, pending)
    }

    /**
     * 跨日弹窗的判定（D4）：内容会落到**哪一天**由 `start_time_utc` + `dayStartHour` 算，
     * 与"今天"不是同一天就先问一句（iOS `finishNewBlockSave`）。
     */
    private fun promptCrossDayOrInsert() {
        val current = _state.value
        val pending = current.pendingSave ?: return
        val dayKey = DateUtil.dayKeyForUtc(pending.startTimeUtc, current.settings.dayStartHour)
        if (dayKey != current.todayKey) {
            _state.value = current.copy(alert = DiaryPageAlert.CrossDay(dayKey))
            return
        }
        insertBlock(dayKey, pending)
    }

    /**
     * 真正写库。
     *
     * 已有日记 → `addBlockToDiary`；没有则 `addBlock`（它会顺带建"这一天"并重算检索文本）。
     * 内容（包括地点卡）全部来自点保存那一刻的编辑器载荷。
     */
    private fun insertBlock(dayKey: String, pending: DiaryPagePendingBlock) {
        val current = _state.value
        val dayStartHour = current.settings.dayStartHour
        // 弹窗一确认，待写入项就作数了：留着它的话，保存失败再点一次会拿旧内容重来
        _state.value = _state.value.copy(alert = null, pendingSave = null)
        viewModelScope.launch {
            runCatching {
                val existing = container.repository.getDiaryByDay(dayKey)
                if (existing != null) {
                    container.repository.addBlockToDiary(
                        diaryId = existing.id,
                        startTimeUtc = pending.startTimeUtc,
                        contentJson = pending.contentJson,
                    )
                } else {
                    container.repository.addBlock(
                        startTimeUtc = pending.startTimeUtc,
                        contentJson = pending.contentJson,
                        dayStartHour = dayStartHour,
                    )
                }
            }.onFailure {
                Log.editor.e("保存失败：${it.message}")
                _state.value = _state.value.copy(alert = DiaryPageAlert.SaveFailed)
                return@launch
            }
            // 落到了别的 day_key（跨日）：页面要跟着去看那一天，否则用户眼前还是原来那一天，
            // 而刚写的内容在别处。`todayKey` 也跟着刷新，"能不能再写一条"以当下为准。
            _state.value = _state.value.copy(
                actualDayKey = dayKey,
                todayKey = DateUtil.dayKeyForUtc(System.currentTimeMillis(), dayStartHour),
            )
            clearEditorDraft()
            reload()
        }
    }

    // ------------------------------------------------------------------ 待办

    /** 勾选/取消一个待办项（直接改库，不经过编辑器）。 */
    fun toggleTodo(blockId: Long, partIndex: Int, itemIndex: Int) {
        val current = _state.value
        val block = current.blocks.firstOrNull { it.id == blockId } ?: return
        val parts = (current.partsByBlock[blockId]
            ?: ContentFlatten.parseContent(block.contentJson)).toMutableList()
        if (partIndex !in parts.indices) return
        val part = parts[partIndex]
        val done = (part.done ?: List(part.items?.size ?: 0) { false }).toMutableList()
        if (itemIndex !in done.indices) return
        done[itemIndex] = !done[itemIndex]
        parts[partIndex] = part.copy(done = done)
        val json = ContentFlatten.serializeContent(parts)
        viewModelScope.launch {
            runCatching { container.repository.updateBlockContent(blockId = blockId, contentJson = json) }
                .onFailure { Log.editor.e("切换待办失败：${it.message}") }
            reload()
        }
    }

    // ------------------------------------------------------------------ 页内搜索

    fun setSearchVisible(visible: Boolean) {
        _state.value = _state.value.copy(
            showSearch = visible,
            searchText = if (visible) _state.value.searchText else "",
            hits = if (visible) _state.value.hits else emptyList(),
            hitIndex = 0,
        )
    }

    /** 输入变化 → 150ms 防抖后算命中（与 iOS 一致）。 */
    fun onSearchTextChange(value: String) {
        _state.value = _state.value.copy(searchText = value)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            recomputeHits()
        }
    }

    fun stepHit(delta: Int) {
        val hits = _state.value.hits
        if (hits.isEmpty()) return
        val index = ((_state.value.hitIndex + delta) % hits.size + hits.size) % hits.size
        _state.value = _state.value.copy(hitIndex = index, scrollTargetBlockId = hits[index].blockId)
    }

    fun consumeScrollTarget() {
        _state.value = _state.value.copy(scrollTargetBlockId = null)
    }

    /**
     * 重算命中。**与阅读页的高亮共用 [DiarySearch.findMatches]**（规范 §2.7：
     * iOS 那种"计数一套、高亮另一套"会让跨 chunk 的关键词只计数不高亮）。
     *
     * 命中数变化后下标要收回界内：删掉片段 / 改关键词后，`hitIndex` 可能指着旧位置。
     */
    private suspend fun recomputeHits() {
        val snapshot = _state.value
        val keyword = snapshot.searchText
        if (keyword.isBlank()) {
            _state.value = _state.value.copy(hits = emptyList(), hitIndex = 0, scrollTargetBlockId = null)
            return
        }
        // P2-6b：JSON 解析 + findMatches 放 Default；长日记不会再在每次防抖后卡主线程 1–2 帧。
        val blocks = snapshot.blocks
        val found = withContext(Dispatchers.Default) {
            buildList {
                for (block in blocks) {
                    val parts = snapshot.partsByBlock[block.id]
                        ?: ContentFlatten.parseContent(block.contentJson)
                    DiarySearch.findMatches(parts, keyword).forEach { match ->
                        add(
                            DiaryPageSearchHit(
                                blockId = block.id,
                                partIndex = match.partIndex,
                                itemIndex = match.itemIndex,
                                start = match.start,
                                end = match.end,
                            ),
                        )
                    }
                }
            }
        }
        // 计算期间用户又改了词：这一轮结果已经过期，直接丢弃（与搜索 Job 取消同义）。
        if (_state.value.searchText != keyword) return
        val index = _state.value.hitIndex.coerceIn(0, (found.size - 1).coerceAtLeast(0))
        _state.value = _state.value.copy(hits = found, hitIndex = index)
    }

    // ------------------------------------------------------------------ 地点卡

    /**
     * 手动插入地点的捕获链路：权限与系统定位开关由宿主编排，这里只负责取点、反地理编码、
     * 构造卡片。任何一步失败都返回结构化结果，不插入半张卡。
     */
    suspend fun captureLocationCard(): LocationCaptureResult =
        withTimeoutOrNull(CAPTURE_TOTAL_TIMEOUT_MS) {
            if (!container.locationService.isAuthorized()) {
                return@withTimeoutOrNull LocationCaptureResult.PermissionDenied
            }
            if (!container.locationService.isLocationEnabled()) {
                return@withTimeoutOrNull LocationCaptureResult.ServicesOff
            }
            val settings = container.settings.load()
            val fix = container.locationService.currentLocation()
                ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            val placemark = container.locationService.reverseGeocode(
                LocationFix(fix.latitude, fix.longitude),
                settings.appLanguage,
            ) ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            val card = LocationCardRules.build(
                fix = fix,
                placemark = placemark,
                precise = container.locationService.isPrecise(),
                preferred = settings.defaultLocPrecision,
            ) ?: return@withTimeoutOrNull LocationCaptureResult.Failed
            LocationCaptureResult.Success(card)
        } ?: LocationCaptureResult.Failed

    /** 用户在卡片菜单里选了某一档：只写 `default_loc_precision`，不动任何已记录事实。 */
    fun setDefaultLocationPrecision(precision: String) {
        val current = container.settings.load()
        if (current.defaultLocPrecision == precision) return
        container.settings.save(current.copy(defaultLocPrecision = precision))
    }

    // ------------------------------------------------------------------ 图片

    /** 插入图片：落盘到 `images/`，返回可写进段落的 src。 */
    suspend fun importImage(uri: android.net.Uri): String? =
        container.mediaStore.importImage(uri)

    // ------------------------------------------------------------------ 分享

    fun openSharePanel() = shareController.openPanel()

    fun dismissSharePanel() = shareController.dismissPanel()

    fun notifyNoShareApp() = shareController.notifyNoShareApp()

    fun notifyTextCopied() = shareController.notifyTextCopied()

    fun shareDiary(
        isDark: Boolean,
        showTime: Boolean,
        textsFor: (dayKey: String) -> com.cov.justdiary.data.ShareLayout.ShareTexts,
        timeLabel: (Long) -> String,
    ) = shareController.shareDiary(isDark, showTime, textsFor, timeLabel)

    fun saveShareToGallery() = shareController.saveToGallery()

    fun consumeMessage() = shareController.consumeMessage()

    companion object {
        /** 定位 8s + 反地理编码 5s + 余量；超时一定回到 Failed，按钮不会无限转圈。 */
        const val CAPTURE_TOTAL_TIMEOUT_MS: Long = 14_000

        /** 页内搜索的防抖（iOS 为 150ms）。 */
        const val SEARCH_DEBOUNCE_MS = 150L

        /** 分享面板关闭后延迟删除临时文件，避免接收方还在读。 */
        const val SHARE_CLEANUP_DELAY_MS = 30_000L

        /** 草稿落盘防抖；编辑页每 250ms 最多写一次文件。 */
        const val DRAFT_SAVE_DEBOUNCE_MS = 250L


        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { DiaryPageViewModel(container) }
        }
    }
}
