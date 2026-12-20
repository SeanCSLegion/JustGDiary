package com.cov.justdiary.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cov.justdiary.app.AppContainer
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.EditBlock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * / 首页拆出的两个纯状态问题。
 *
 * - “今天”使用本地自然日，凌晨仍属于当前自然日；
 * - 快速连点两天时，旧查询晚回来不能覆盖新选择。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeViewModelTest {

    private lateinit var context: Context
    private lateinit var container: AppContainer
    private val zone = ZoneId.systemDefault()
    private val viewModels = mutableListOf<ViewModel>()

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        container = AppContainer(context)
        container.settings.save(AppSettings(dayStartHour = 4))
    }

    @After
    fun tearDown() {
        // HomeViewModel 的 AppForeground.tick 收集是页面级长任务；测试不结束它，
        // 后续测试里的 TestDispatcher 会收到已结束作用域的恢复并报 UncaughtExceptionsBeforeTest。
        runBlocking {
            viewModels.forEach { vm ->
                vm.viewModelScope.coroutineContext[Job]?.cancelAndJoin()
            }
        }
        viewModels.clear()
        Dispatchers.resetMain()
        context.deleteDatabase(JustDiarySchema.DB_NAME)
    }

    private fun at(hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, 11, 13, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `today follows local midnight regardless of the legacy hour`() = runBlocking {
        var now = at(hour = 1)
        val viewModel = HomeViewModel(container, now = { now }).also { viewModels += it }

        assertEquals("01:00 已进入自然日 11-13", "2026-11-13", viewModel.state.value.selectedKey)

        now = at(hour = 12)
        viewModel.refreshToday()

        assertEquals("中午已经进入 11-13", "2026-11-13", viewModel.state.value.selectedKey)
    }

    @Test
    fun `a late load cannot overwrite a newer selection`() = runBlocking {
        val loadA = CompletableDeferred<List<EditBlock>?>()
        val loadB = CompletableDeferred<List<EditBlock>?>()
        val viewModel = HomeViewModel(
            container,
            now = { at(hour = 12) },
            injectedDayLoader = { key ->
                when (key) {
                    "A" -> loadA.await()
                    "B" -> loadB.await()
                    else -> null
                }
            },
        ).also { viewModels += it }

        viewModel.select("A")
        viewModel.select("B")
        loadB.complete(emptyList())
        withTimeout(5_000) {
            while (viewModel.state.value.dayBlocks == null) yield()
        }
        // A 晚回来：它属于上一代请求，不能把 B 的片段写回去。
        loadA.complete(listOf(block(id = 99)))
        yield()

        assertEquals("B", viewModel.state.value.selectedKey)
        assertTrue("B 是空的一天，不能被 A 的内容覆盖", viewModel.state.value.dayBlocks!!.isEmpty())
    }

    @Test
    fun `a day without a diary resolves to an empty list instead of null`() = runBlocking {
        val viewModel = HomeViewModel(container, now = { at(hour = 12) }).also { viewModels += it }

        withTimeout(5_000) {
            while (viewModel.state.value.dayBlocks == null) yield()
        }
        // 库是空的：首页选中的今天没有日记，必须给出“已确认空”的空列表。
        assertTrue("没有日记的日期不能停在 null（界面会永远转圈）", viewModel.state.value.dayBlocks!!.isEmpty())

        viewModel.select("2026-11-01")
        withTimeout(5_000) {
            while (viewModel.state.value.dayBlocks == null) yield()
        }
        assertEquals("2026-11-01", viewModel.state.value.selectedKey)
        assertTrue("切到另一个空白天也必须是空列表", viewModel.state.value.dayBlocks!!.isEmpty())
    }

    private fun block(id: Long): EditBlock = EditBlock(
        id = id,
        diaryId = 1,
        startTimeUtc = 0,
        contentJson = "[]",
        searchText = "",
        createdUtc = 0,
        updatedUtc = 0,
    )
}
