package com.cov.justdiary.ui.diary

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.DiaryTopBarState
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.EditorDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 日记页**状态迁移**的运行时验证（Robolectric + 真 SQLite）。
 *
 * 覆盖阅读、编辑、多选和删除之间的状态迁移。
 *
 * 覆盖的不变量：
 * - 点片段 → 进编辑，且载入的是**该片段**的内容；
 * - 长按 → 多选并选中该条；删除 → 回阅读态且选中清空；
 * - **编辑态收到 `refresh` 不改变 `isRead`**（iOS 的坑：写库通知会把编辑踢掉）；
 * - 搜索命中数与阅读页高亮来自**同一个函数**（规范 §2.7 的"一套算法"）；
 * - 非当天不显示写入入口（`canEditToday` → 顶栏三态）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryPageStateTest {

    private lateinit var context: Context
    private lateinit var container: AppContainer
    private lateinit var viewModel: DiaryPageViewModel
    private val scheduler = TestCoroutineScheduler()
    private val createdViewModels = mutableListOf<ViewModel>()

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        container = AppContainer(context)
        viewModel = DiaryPageViewModel(container).also { createdViewModels += it }
    }

    @After
    fun tearDown() {
        // ViewModel 的草稿清理 / 查询可能还在 IO 上；先取消并等它退出，
        // 再归还 Main dispatcher，避免异常泄露到下一个测试类。
        runBlocking {
            createdViewModels.forEach { vm ->
                vm.viewModelScope.coroutineContext[Job]?.cancelAndJoin()
            }
        }
        createdViewModels.clear()
        Dispatchers.resetMain()
        context.deleteDatabase(JustDiarySchema.DB_NAME)
    }

    // ------------------------------------------------------------------ 夹具

    private fun todayKey(): String {
        val settings = container.settings.load()
        return DateUtil.dayKeyForUtc(System.currentTimeMillis(), settings.dayStartHour)
    }

    /** 昨天那一天的 day_key（`dayStartHour` 参与，与 [todayKey] 同一条公式）。 */
    private fun yesterdayKey(): String = DateUtil
        .parseDayKey(todayKey())!!
        .minusDays(1)
        .toString()

    /**
     * 昨天**正午**的 epoch 毫秒。
     *
     * 走 `LocalDate` 的日历运算，拿到的就是本地墙上时钟的昨天 12:00 —— 离前后两条换日线
     * 都隔着 8 小时以上，`dayStartHour` 与时区都不会改变它的归属。
     */
    private fun yesterdayNoonMillis(): Long = DateUtil
        .parseDayKey(yesterdayKey())!!
        .atTime(12, 0)
        .atZone(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    /** 今天正午的 epoch 毫秒；种数据时避开 00:00 前后的真实时钟换日线。 */
    private fun todayNoonMillis(): Long = DateUtil
        .parseDayKey(todayKey())!!
        .atTime(12, 0)
        .atZone(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    /** 今天写两条片段，返回它们的 id。 */
    private fun seedToday(): List<Long> = runBlocking {
        val noon = todayNoonMillis()
        listOf(
            container.repository.addBlock(
                startTimeUtc = noon - 3_600_000,
                contentJson = ContentFlatten.serializeContent(
                    listOf(ContentPart(style = ContentPartStyle.body, text = "第一条：深圳的天气")),
                ),
                dayStartHour = 4,
            ),
            container.repository.addBlockToDiary(
                diaryId = container.repository.getDiaryByDay(todayKey())!!.id,
                startTimeUtc = noon - 60_000,
                contentJson = ContentFlatten.serializeContent(
                    listOf(
                        ContentPart(style = ContentPartStyle.heading, text = "小标题"),
                        ContentPart(style = ContentPartStyle.todo, items = listOf("去深圳", "在家"), done = listOf(true, false)),
                    ),
                ),
            ),
        )
    }

    private fun awaitState(
        predicate: (DiaryPageState) -> Boolean,
    ): DiaryPageState = runBlocking {
        withTimeout(10_000) { viewModel.state.first(predicate) }
    }

    private fun openToday() {
        viewModel.open(todayKey())
        awaitState { it.blocks.size == 2 }
    }

    // ------------------------------------------------------------------ 三条断链

    @Test
    fun `tapping a block enters editing with that block's content`() {
        seedToday()
        openToday()

        viewModel.enterEditBlock(1)
        val state = viewModel.state.value

        assertFalse("点片段必须离开阅读态", state.isRead)
        assertEquals(1, state.editingIndex)
        assertTrue("载入的必须是第 2 条的内容", state.loadParts.any { it.style == ContentPartStyle.heading })
        // 编辑态顶栏：插图 / 放弃 / 保存（这里只断言形态，动作由 EditorScreen 承载）
        val bar = DiaryTopBarState.of(
            isRead = state.isRead,
            editingIndex = state.editingIndex,
            selectMode = state.selectMode,
            selectedIds = state.selectedIds,
            canEditToday = state.canEditToday,
            showSearch = state.showSearch,
        )
        assertEquals(DiaryTopBarState.Mode.Edit, bar.mode)
        assertTrue(bar.canSave)
    }

    @Test
    fun `long press enters select mode and selects that block`() {
        seedToday()
        openToday()
        val ids = viewModel.state.value.blocks.map { it.id }

        viewModel.enterSelect(ids[1])

        val state = viewModel.state.value
        assertTrue("多选是阅读态里的第三个维度，isRead 仍为真", state.isRead)
        assertTrue(state.selectMode)
        assertEquals(setOf(ids[1]), state.selectedIds)

        val bar = DiaryTopBarState.of(
            isRead = state.isRead,
            editingIndex = state.editingIndex,
            selectMode = state.selectMode,
            selectedIds = state.selectedIds,
            canEditToday = state.canEditToday,
            showSearch = state.showSearch,
        )
        assertEquals(DiaryTopBarState.Mode.Select, bar.mode)
        assertEquals(1, bar.selectTitleCount)
        assertTrue(bar.canDeleteSelected)
    }

    @Test
    fun `deleting the selected blocks returns to reading with an empty selection`() {
        seedToday()
        openToday()
        val ids = viewModel.state.value.blocks.map { it.id }

        viewModel.enterSelect(ids[0])
        viewModel.confirmDeleteSelected()
        assertEquals(1, (viewModel.state.value.alert as DiaryPageAlert.DeleteConfirm).count)
        viewModel.performDeleteSelected()

        val state = awaitState { it.blocks.size == 1 }
        assertTrue("删完停在阅读态（不自动关闭路由）", state.isRead)
        assertFalse(state.selectMode)
        assertTrue(state.selectedIds.isEmpty())
        assertEquals(listOf(ids[1]), state.blocks.map { it.id })
    }

    /**
     * 读页卡片的「删除」无障碍动作只删**这一条**。
     *
     * 它不该先把界面切到"已选择 1 项"的多选态 —— TalkBack 用户执行动作后应当直接看到
     * 确认框；确认后只少了那一条。
     */
    @Test
    fun `the card delete accessibility action targets exactly one block`() {
        seedToday()
        openToday()
        val ids = viewModel.state.value.blocks.map { it.id }

        viewModel.confirmDeleteBlock(ids[1])

        val pending = viewModel.state.value
        assertFalse("不进入多选态", pending.selectMode)
        assertTrue("选中集合也不该被动到", pending.selectedIds.isEmpty())
        assertEquals(
            "确认框只该针对被点的那一条",
            DiaryPageAlert.DeleteConfirm(1),
            pending.alert,
        )
        assertEquals(listOf(ids[1]), pending.pendingDeleteIds)

        viewModel.performDeleteSelected()
        val after = awaitState { it.blocks.size == 1 }
        assertEquals(listOf(ids[0]), after.blocks.map { it.id })
        assertFalse(after.selectMode)
    }

    @Test
    fun `deleting every block keeps the page open on the empty state`() {
        seedToday()
        openToday()
        val ids = viewModel.state.value.blocks.map { it.id }

        ids.forEach { viewModel.enterSelect(it) }
        viewModel.performDeleteSelected()

        val state = awaitState { it.blocks.isEmpty() }
        assertTrue(state.isRead)
        assertFalse("删空当天不等于关闭路由", state.requestDismiss)
        assertEquals(0, state.selectedIds.size)
    }

    @Test
    fun `back from an empty editor returns to reading instead of closing the page`() {
        seedToday()
        openToday()

        viewModel.enterEditBlock(0)
        viewModel.handleBack(editorHasContent = false)

        val state = viewModel.state.value
        assertTrue("回到本页阅读态", state.isRead)
        assertNull(state.editingIndex)
        assertFalse("**不关页**：这一天还在，用户能看到刚读的内容", state.requestDismiss)
    }

    @Test
    fun `back from a dirty editor asks first and then returns to reading`() {
        seedToday()
        openToday()

        viewModel.enterEditBlock(0)
        viewModel.handleBack(editorHasContent = true)
        assertEquals(DiaryPageAlert.ExitConfirm, viewModel.state.value.alert)
        assertFalse(viewModel.state.value.requestDismiss)

        viewModel.showRead()
        assertTrue(viewModel.state.value.isRead)
        assertNull(viewModel.state.value.alert)
        assertFalse(viewModel.state.value.requestDismiss)
    }

    @Test
    fun `refresh while editing must not drop the editor`() {
        seedToday()
        openToday()

        viewModel.enterEditBlock(0)
        // 模拟"别处写了库"：刷新必须把新数据读进来（块数 2 → 3），但不能动编辑态。
        // 用块数当同步点，避免"刷新还没落地就断言"的竞态。
        runBlocking {
            container.repository.addBlockToDiary(
                diaryId = container.repository.getDiaryByDay(todayKey())!!.id,
                startTimeUtc = System.currentTimeMillis(),
                contentJson = ContentFlatten.serializeContent(
                    listOf(ContentPart(style = ContentPartStyle.body, text = "别处写的第三条")),
                ),
            )
        }
        viewModel.refresh()

        val state = awaitState { it.blocks.size == 3 }
        assertFalse("写库通知不得把编辑态复位成阅读态（iOS 的坑）", state.isRead)
        assertEquals(0, state.editingIndex)
        assertTrue("编辑态载入的内容不能被重载冲掉", state.loadParts.any { it.text == "第一条：深圳的天气" })
    }

    @Test
    fun `back exits select mode first and only then closes the page`() {
        seedToday()
        openToday()
        val ids = viewModel.state.value.blocks.map { it.id }

        viewModel.enterSelect(ids[0])
        viewModel.handleBack(editorHasContent = false)
        assertFalse(viewModel.state.value.selectMode)
        assertFalse("第一次返回只退多选", viewModel.state.value.requestDismiss)

        viewModel.handleBack(editorHasContent = false)
        assertTrue("再按一次才关页", viewModel.state.value.requestDismiss)
    }

    // ------------------------------------------------------------------ 搜索一套算法

    @Test
    fun `search hits come from the same function that draws the highlights`() {
        seedToday()
        openToday()

        viewModel.setSearchVisible(true)
        viewModel.onSearchTextChange("深圳")
        // 150ms 防抖：推进虚拟时间让命中算出来
        scheduler.advanceTimeBy(DiaryPageViewModel.SEARCH_DEBOUNCE_MS + 50)
        scheduler.runCurrent()

        // 命中计算已移到 Dispatchers.Default，等它真的写回状态。
        val state = awaitState { it.hits.size == 2 }
        // 夹具里 "深圳" 出现两次：正文一次、待办项一次
        assertEquals(2, state.hits.size)

        // 逐条与 DiarySearch 的结果对照（同一个函数 → 同样的 partIndex / itemIndex / 区间）
        val expected = state.blocks.flatMap { block ->
            val parts = ContentFlatten.parseContent(block.contentJson)
            DiarySearch.findMatches(parts, "深圳").map { block.id to it }
        }
        assertEquals(expected.size, state.hits.size)
        expected.forEachIndexed { index, (blockId, match) ->
            val hit = state.hits[index]
            assertEquals(blockId, hit.blockId)
            assertEquals(match.partIndex, hit.partIndex)
            assertEquals(match.itemIndex, hit.itemIndex)
            assertEquals(match.start, hit.start)
            assertEquals(match.end, hit.end)
        }
    }

    @Test
    fun `stepping through hits targets the block that owns them`() {
        seedToday()
        openToday()
        viewModel.setSearchVisible(true)
        viewModel.onSearchTextChange("深圳")
        scheduler.advanceTimeBy(DiaryPageViewModel.SEARCH_DEBOUNCE_MS + 50)
        scheduler.runCurrent()
        awaitState { it.hits.size == 2 }

        viewModel.stepHit(1)
        val target = viewModel.state.value.scrollTargetBlockId
        assertEquals(viewModel.state.value.hits[viewModel.state.value.hitIndex].blockId, target)
        viewModel.consumeScrollTarget()
        assertEquals(null, viewModel.state.value.scrollTargetBlockId)
    }

    // ------------------------------------------------------------------ 顶栏三态

    @Test
    fun `a past day offers no write entry and refuses new blocks`() {
        viewModel.open("2020-01-01")
        awaitState { it.actualDayKey == "2020-01-01" }

        val state = viewModel.state.value
        assertFalse(state.canEditToday)
        val bar = DiaryTopBarState.of(
            isRead = state.isRead,
            editingIndex = state.editingIndex,
            selectMode = state.selectMode,
            selectedIds = state.selectedIds,
            canEditToday = state.canEditToday,
            showSearch = state.showSearch,
        )
        assertFalse("历史日期顶栏没有「写日记」", bar.showWrite)
        assertTrue(bar.showSearch && bar.showShare)

        // 即便被调用（例如深链），也只给一条提示、**不进编辑态**
        viewModel.enterWrite()
        assertTrue("历史日期的新增入口即便被调用也不该进编辑态", viewModel.state.value.isRead)
        assertEquals(DiaryPageAlert.HistoryNoAdd, viewModel.state.value.alert)
    }

    @Test
    fun `an empty day keeps the hero card and the write entry`() {
        viewModel.open(todayKey())
        awaitState { it.actualDayKey == todayKey() }
        val state = viewModel.state.value

        assertTrue(state.blocks.isEmpty())
        assertTrue(state.isRead)
        assertTrue("空的一天也要能写", state.canEditToday)
        assertEquals(null, state.alert)
    }

    // ------------------------------------------------------------------ 新建片段的保存链路

    private fun parts(text: String) =
        listOf(ContentPart(style = ContentPartStyle.body, text = text))

    /** 点「写日记」进编辑态（首页当日面板走的就是这条），并等定位流程收尾。 */
    private fun openTodayInWrite() {
        viewModel.open(todayKey(), startInWrite = true)
        awaitState { !it.isRead && it.loadToken > 0 }
    }

    @Test
    fun `saving a new block writes it and returns to reading`() {
        openTodayInWrite()

        viewModel.save(EditorSavePayload(parts = parts("第一条"), startTimeUtc = System.currentTimeMillis()))

        val saved = awaitState { it.blocks.size == 1 }
        assertTrue("保存后回到阅读态（不关页）", saved.isRead)
        assertNull(saved.alert)
        assertNull("待写入项用完就清掉", saved.pendingSave)
        assertEquals(
            "正文写进 content_json",
            "第一条",
            ContentFlatten.parseContent(saved.blocks[0].contentJson).single().text,
        )
    }

    @Test
    fun `cancelling the cross day confirmation writes nothing`() {
        openTodayInWrite()
        val yesterdayKey = yesterdayKey()
        val yesterday = yesterdayNoonMillis()

        viewModel.save(EditorSavePayload(parts = parts("还是别存了"), startTimeUtc = yesterday))
        assertTrue(viewModel.state.value.alert is DiaryPageAlert.CrossDay)

        viewModel.cancelPendingSave()
        val state = viewModel.state.value
        assertNull(state.alert)
        assertNull(state.pendingSave)
        runBlocking { assertNull("取消跨日 = 那一天也没多出东西", container.repository.getDiaryByDay(yesterdayKey)) }
    }

    @Test
    fun `saving across the day boundary asks where the block will land`() {
        openTodayInWrite()
        val yesterdayKey = yesterdayKey()
        // 起始时刻取"昨天的换日线之后一小时"：不论跑在一天里的什么时候，它都落在昨天
        val yesterday = yesterdayNoonMillis()
        assertEquals("前置条件：起始时刻属于另一天", yesterdayKey, DateUtil.dayKeyForUtc(yesterday, container.settings.load().dayStartHour))

        viewModel.save(EditorSavePayload(parts = parts("熬到后半夜才写完"), startTimeUtc = yesterday))

        val prompting = viewModel.state.value
        assertEquals(DiaryPageAlert.CrossDay(yesterdayKey), prompting.alert)
        assertTrue("跨日弹窗期间同样不落库", prompting.blocks.isEmpty())

        // 「保存并退出」：写进的是弹窗里说的那一天
        viewModel.confirmCrossDay()
        // 等"落库 + 回到阅读态"都到位：`actualDayKey` 先换、`isRead` 由随后的 reload 复位
        val saved = awaitState { it.actualDayKey == yesterdayKey && it.isRead }
        assertNull(saved.alert)
        runBlocking {
            val block = container.repository.getBlocks(
                container.repository.getDiaryByDay(yesterdayKey)!!.id,
            ).single()
            assertEquals("跨日保存写的是那一天的日记", "熬到后半夜才写完", ContentFlatten.parseContent(block.contentJson).single().text)
            // 今天这一天仍然是空的，不能被顺手建出来
            assertNull(container.repository.getDiaryByDay(todayKey()))
        }
    }

    @Test
    fun `an existing block is saved in place without the two confirmations`() {
        seedToday()
        openToday()
        viewModel.enterEditBlock(0)

        // 已有片段：既问不着"未获取到位置"，也问不着跨日（时间戳用片段自己的）
        viewModel.save(
            EditorSavePayload(
                parts = parts("改写过的正文"),
                startTimeUtc = viewModel.state.value.blocks[0].startTimeUtc,
            ),
        )

        val state = awaitState {
            ContentFlatten.parseContent(it.blocks[0].contentJson).firstOrNull()?.text == "改写过的正文"
        }
        assertTrue(state.isRead)
        assertNull(state.alert)
        assertNull(state.pendingSave)
        assertEquals("条数不变（是改不是增）", 2, state.blocks.size)
    }

    @Test
    fun `an empty new block closes the page instead of asking anything`() {
        openTodayInWrite()

        viewModel.save(EditorSavePayload(parts = emptyList(), startTimeUtc = System.currentTimeMillis()))

        val state = viewModel.state.value
        assertNull(state.alert)
        assertTrue("空内容 = 没写：整页关掉", state.requestDismiss)
        runBlocking { assertNull(container.repository.getDiaryByDay(todayKey())) }
    }

    // ------------------------------------------------------------------ 草稿

    @Test
    fun `new block draft is restored when the view model is recreated`() {
        val key = "${todayKey()}#new"
        val content = ContentFlatten.serializeContent(parts("草稿正文"))
        container.editorDrafts.save(
            key,
            EditorDraft(
                contentJson = content,
                startTimeUtc = System.currentTimeMillis() - 60_000,
                lineIndex = 0,
                selectionStart = 4,
                selectionEnd = 4,
                endLineIndex = 0,
            ),
        )

        openTodayInWrite()
        assertEquals("首次进入应从草稿恢复", content, viewModel.state.value.editorDraft?.contentJson)

        // 模拟 Activity 重建 / 进程恢复：同一个容器、新的 ViewModel。
        val recreated = DiaryPageViewModel(container).also { createdViewModels += it }
        recreated.open(todayKey(), startInWrite = true)
        val state = runBlocking {
            withTimeout(10_000) { recreated.state.first { !it.isRead && it.loadToken > 0 } }
        }
        assertEquals("重建后仍应恢复草稿", content, state.editorDraft?.contentJson)

        container.editorDrafts.clear(key)
    }

    @Test
    fun `editing an existing block restores its draft`() {
        seedToday()
        openToday()
        val block = viewModel.state.value.blocks[0]
        val key = "${todayKey()}#${block.id}"
        val content = ContentFlatten.serializeContent(parts("只改了一半"))
        container.editorDrafts.save(
            key,
            EditorDraft(contentJson = content, startTimeUtc = block.startTimeUtc),
        )

        viewModel.enterEditBlock(0)

        assertEquals(content, viewModel.state.value.editorDraft?.contentJson)
        assertEquals("载入的是原文，不是草稿", ContentFlatten.parseContent(block.contentJson), viewModel.state.value.loadParts)
        container.editorDrafts.clear(key)
    }

    @Test
    fun `saving a new block clears its draft`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        container.editorDrafts.save(
            key,
            EditorDraft(
                contentJson = ContentFlatten.serializeContent(parts("临时")),
                startTimeUtc = System.currentTimeMillis(),
            ),
        )

        viewModel.save(
            EditorSavePayload(
                parts = parts("保存后的正文"),
                startTimeUtc = System.currentTimeMillis(),
            ),
        )
        awaitState { state ->
            state.isRead && state.blocks.any {
                ContentFlatten.parseContent(it.contentJson).firstOrNull()?.text == "保存后的正文"
            }
        }

        assertNull("保存成功后草稿必须清掉，否则下次会恢复旧内容", container.editorDrafts.load(key))
    }

    // ------------------------------------------------------------------ flush 草稿（A1）

    private fun draft(text: String, selection: Int = 0) = EditorDraft(
        contentJson = ContentFlatten.serializeContent(parts(text)),
        startTimeUtc = System.currentTimeMillis() - 60_000,
        lineIndex = 0,
        selectionStart = selection,
        selectionEnd = selection,
        endLineIndex = 0,
    )

    /** 等真实 IO 上的去抖落盘满足条件（最多等 [timeoutMs]）。 */
    private fun awaitDraft(
        key: String,
        timeoutMs: Long = 5_000,
        predicate: (EditorDraft?) -> Boolean,
    ): EditorDraft? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val current = container.editorDrafts.load(key)
            if (predicate(current)) return current
            Thread.sleep(20)
        }
        return container.editorDrafts.load(key)
    }

    @Test
    fun `flush inside the debounce window persists the latest draft immediately`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        container.editorDrafts.save(key, draft("上一版已落盘的草稿"))
        val latest = draft("去抖窗口里的最新草稿", selection = 3)

        // 正常输入只进入 250ms 去抖；此刻立刻 flush 必须同步落盘，不能等定时保存。
        viewModel.onEditorDraftChanged(latest)
        viewModel.flushEditorDraft()

        assertEquals(latest, container.editorDrafts.load(key))
    }

    @Test
    fun `a queued debounced save of older content does not overwrite the flushed draft`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        val older = draft("较早的输入")
        val latest = draft("最新草稿")

        viewModel.onEditorDraftChanged(older)
        viewModel.onEditorDraftChanged(latest)
        viewModel.flushEditorDraft()
        assertEquals(latest, container.editorDrafts.load(key))

        // 等过原本排队的 250ms 去抖：它已被 flush 取消，不得把旧草稿盖回来或清掉。
        Thread.sleep(DiaryPageViewModel.DRAFT_SAVE_DEBOUNCE_MS + 200)

        assertEquals(latest, container.editorDrafts.load(key))
    }

    @Test
    fun `typing after a flush keeps the normal 250ms debounce`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        val flushed = draft("flush 落盘的草稿")
        val next = draft("flush 之后继续输入")

        viewModel.onEditorDraftChanged(flushed)
        viewModel.flushEditorDraft()
        assertEquals(flushed, container.editorDrafts.load(key))

        val startedAt = System.nanoTime()
        viewModel.onEditorDraftChanged(next)
        val saved = awaitDraft(key) { it?.contentJson == next.contentJson }
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000

        assertEquals(next, saved)
        assertTrue(
            "正常输入仍应经过 250ms 去抖（实测 ${elapsedMs}ms）",
            elapsedMs >= DiaryPageViewModel.DRAFT_SAVE_DEBOUNCE_MS - 50,
        )
    }

    @Test
    fun `keeping the draft on back saves the latest pending draft synchronously`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        val latest = draft("返回到确认框里的最新草稿")

        // 真实返回路径先 flushDraft() 同步上报最新内容，再 handleBack()；这里模拟上报后的状态。
        viewModel.onEditorDraftChanged(latest)
        viewModel.handleBack(editorHasContent = true)
        assertEquals(DiaryPageAlert.ExitConfirm, viewModel.state.value.alert)

        viewModel.exitKeepDraft()

        assertTrue(viewModel.state.value.isRead)
        assertEquals("保留草稿必须在离开编辑态前同步落盘", latest, container.editorDrafts.load(key))
    }

    @Test
    fun `discarding on back still clears a flushed draft`() {
        openTodayInWrite()
        val key = "${todayKey()}#new"
        val latest = draft("马上要被舍弃的草稿")

        viewModel.onEditorDraftChanged(latest)
        viewModel.flushEditorDraft()
        assertEquals(latest, container.editorDrafts.load(key))

        viewModel.handleBack(editorHasContent = true)
        viewModel.exitDiscardDraft()

        assertTrue(viewModel.state.value.isRead)
        assertNull("放弃草稿的语义不变：已落盘的草稿也要清掉", container.editorDrafts.load(key))
    }

    @Test
    fun `clearing the page view model still saves a pending draft`() {
        val store = ViewModelStore()
        val pageViewModel = ViewModelProvider(
            store,
            DiaryPageViewModel.factory(container),
        )[DiaryPageViewModel::class.java]
        pageViewModel.open(todayKey(), startInWrite = true)
        runBlocking {
            withTimeout(10_000) { pageViewModel.state.first { !it.isRead && it.loadToken > 0 } }
        }
        val key = "${todayKey()}#new"
        val latest = draft("onCleared 兜底保存的草稿")

        pageViewModel.onEditorDraftChanged(latest)
        store.clear()

        assertEquals(latest, container.editorDrafts.load(key))
    }

    // ------------------------------------------------------------------ 待办

    @Test
    fun `toggling a todo writes through and keeps the page in reading mode`() {
        seedToday()
        openToday()
        val block = viewModel.state.value.blocks[1]

        viewModel.toggleTodo(block.id, partIndex = 1, itemIndex = 1)

        val state = awaitState { current ->
            val parts = ContentFlatten.parseContent(current.blocks[1].contentJson)
            parts.getOrNull(1)?.done == listOf(true, true)
        }
        assertTrue(state.isRead)
        assertNull("勾待办不进入编辑态", state.editingIndex)
    }
}
