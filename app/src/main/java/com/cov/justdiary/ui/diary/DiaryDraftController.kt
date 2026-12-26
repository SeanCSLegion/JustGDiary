package com.cov.justdiary.ui.diary

import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.service.EditorDraft
import com.cov.justdiary.service.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 草稿的读取、去抖落盘与清理。
 *
 * 从 [DiaryPageViewModel] 拆出：`state` / `update` 两个函数由 ViewModel 注入，
 * 与 [DiaryPageShareController] 采用同一种写法。
 */
internal class DiaryDraftController(
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val state: () -> DiaryPageState,
    private val update: (DiaryPageState) -> Unit,
) {
    private val drafts = container.editorDrafts
    private var draftSaveJob: Job? = null
    private var pendingDraft: EditorDraft? = null
    private var pendingDraftKey: String? = null

    /** `dayKey#blockId` / `dayKey#new`；只用于落盘键，不进 UI。 */
    private fun draftKey(dayKey: String, blockId: Long?): String =
        "${dayKey.ifEmpty { "-" }}#${blockId ?: "new"}"

    private fun draftKeyFor(state: DiaryPageState = this.state()): String {
        val blockId = state.editingIndex?.let { state.blocks.getOrNull(it)?.id }
        return draftKey(state.actualDayKey.ifEmpty { state.dayKey }, blockId)
    }

    /**
     * 进入编辑时读草稿；已有片段且草稿与库内容完全一致时，视为“保存过的旧草稿”清掉。
     */
    fun loadDraftFor(dayKey: String, blockId: Long?): EditorDraft? {
        val key = draftKey(dayKey, blockId)
        val draft = drafts.load(key) ?: return null
        if (draft.contentJson.isBlank()) {
            drafts.clear(key)
            return null
        }
        if (blockId != null) {
            val block = state().blocks.firstOrNull { it.id == blockId }
            val cached = state().partsByBlock[blockId]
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
     * 配置变更时 ViewModel 不销毁。
     */
    fun onEditorDraftChanged(draft: EditorDraft) {
        if (state().isRead || state().selectMode) return
        val key = draftKeyFor()
        pendingDraft = draft
        pendingDraftKey = key
        update(state().copy(editorDraft = draft))
        draftSaveJob?.cancel()
        draftSaveJob = scope.launch(Dispatchers.IO) {
            delay(DiaryPageViewModel.DRAFT_SAVE_DEBOUNCE_MS)
            drafts.save(key, draft)
        }
    }

    /**
     * 把内存里的最新草稿同步落盘。
     *
     * 调用前须先经 [onEditorDraftChanged] 同步更新 `pendingDraft`（ON_STOP / 返回路径：
     * `editorActions.flushDraft()` → `onEditorDraftChanged`）。本方法会取消尚未触发的
     * 250ms 去抖，不依赖它。
     */
    fun flushEditorDraft() {
        val draft = pendingDraft ?: return
        val key = pendingDraftKey ?: return
        draftSaveJob?.cancel()
        drafts.save(key, draft)
    }

    /** 保存 / 放弃 / 空内容退出时清掉当前草稿。 */
    fun clearEditorDraft(key: String = draftKeyFor()) {
        draftSaveJob?.cancel()
        draftSaveJob = null
        pendingDraft = null
        pendingDraftKey = null
        drafts.clear(key)
        scope.launch(Dispatchers.IO) {
            runCatching {
                val protected = drafts.referencedImageSources()
                container.repository.cleanupOrphanImages(protected)
            }.onFailure { Log.db.w("放弃草稿后清理孤儿图片失败：${it.message}") }
        }
        if (state().editorDraft != null) {
            update(state().copy(editorDraft = null))
        }
    }

    fun savePendingDraft() {
        draftSaveJob?.cancel()
        pendingDraft?.let { draft ->
            pendingDraftKey?.let { key -> drafts.save(key, draft) }
        }
    }

    fun onCleared() {
        draftSaveJob?.cancel()
        // 兜底：极端情况下 ON_STOP 没跑到；写文件很小，阻塞一下换不丢稿。
        runCatching {
            val draft = pendingDraft
            val key = pendingDraftKey
            if (draft != null && key != null) drafts.save(key, draft)
        }
    }
}
