package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiaryOpenHelper
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.service.BackupService
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * B1 的 characterization：备份导入后的搜索索引重建条件。
 *
 * 行为（B1 实现后）：只有 `!hasDataChange && indexUsable` 时跳过 rebuild；其余一律重建。
 * 这里固定可观察边界，并用 `afterRebuildBeforeCommitForTest` 这个 internal 测试探针
 * 记录 rebuild 是否真的被调用（以及是否打印完成日志）：
 *
 *  - 全 SKIP 且索引当前：跳过 rebuild，已有搜索结果、版本与 ready 状态保持不变；
 *  - 索引版本过期/未就绪：即使全 SKIP 也必须重建并立即可搜；
 *  - 有新增或覆盖：仍必须全量重建（用一个未受本次导入影响、但索引字段被改坏的日期探测）；
 *  - 空备份：没有数据变化时统计全 0；索引过期时仍要恢复索引。
 *
 * 这些测试不改变生产代码；实现 B1 跳过条件后仍应全部通过。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryImportSearchIndexContractTest {

    private lateinit var context: Context
    private lateinit var settings: SettingsStore
    private lateinit var repository: DiaryRepository
    private lateinit var backupService: BackupService
    private val temporaryFiles = mutableListOf<File>()

    private val from = "0000-01-01"
    private val to = "9999-12-31"

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        settings = SettingsStore(context)
        repository = DiaryRepository(context, settings)
        backupService = BackupService(context, repository, settings)
    }

    @After
    fun tearDown() {
        temporaryFiles.forEach { if (it.exists()) it.deleteRecursively() }
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        repository.imagesDir.deleteRecursively()
    }

    private suspend fun writeDay(dayKey: String, text: String) {
        val startUtc = LocalDate.parse(dayKey).atTime(12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.addBlock(
            startTimeUtc = startUtc,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = text))),
            dayStartHour = 4,
        )
    }

    private suspend fun exportPackage(): File =
        backupService.exportBackup(includeSettings = false).also { temporaryFiles += it }

    private fun withDatabase(block: (SQLiteDatabase) -> Unit) {
        val helper = JustDiaryOpenHelper(context)
        try {
            block(helper.writableDatabase)
        } finally {
            helper.close()
        }
    }

    /** 模拟索引字段过期/坏掉（版本号另设置），用来证明重建确实把整库索引修好。 */
    private fun makeIndexFieldsStale(vararg dayKeys: String) {
        withDatabase { db ->
            for (dayKey in dayKeys) {
                db.execSQL(
                    "UPDATE edit_block SET search_text = 'stale' " +
                        "WHERE diary_id = (SELECT id FROM diary WHERE day_key = ?);",
                    arrayOf<Any?>(dayKey),
                )
                db.execSQL(
                    "UPDATE diary SET summary = 'stale', search_text = 'stale' WHERE day_key = ?;",
                    arrayOf<Any?>(dayKey),
                )
            }
        }
    }

    private suspend fun search(keyword: String) =
        repository.search(keyword, from, to, offset = 0)

    @Test
    fun `index usability requires a current version and the FTS table when FTS is supported`() {
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION
        withDatabase { db ->
            val ftsUnavailable = DiarySearchIndex(settings, ftsSupported = { false }, isFtsTablePresent = { false })
            val ftsMissingTable = DiarySearchIndex(settings, ftsSupported = { true }, isFtsTablePresent = { false })
            val ftsReady = DiarySearchIndex(settings, ftsSupported = { true }, isFtsTablePresent = { true })
            assertTrue(ftsUnavailable.isIndexUsable(db))
            assertFalse("FTS 支持但表缺失时索引不可用", ftsMissingTable.isIndexUsable(db))
            assertTrue(ftsReady.isIndexUsable(db))

            settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
            assertFalse("版本过期时索引不可用", ftsUnavailable.isIndexUsable(db))
            assertFalse(ftsReady.isIndexUsable(db))
        }
    }

    @Test
    fun `all skipped import keeps existing search results and index state`() = runBlocking {
        repository.prepare()
        writeDay("2026-10-01", "全跳过检索词 第一日")
        writeDay("2026-10-02", "全跳过检索词 第二日")
        val packageFile = exportPackage()
        val before = search("全跳过检索词")
        val beforeDiaries = listOf("2026-10-01", "2026-10-02").map { repository.getDiaryByDay(it)!! }
        val beforeBlocks = beforeDiaries.map { repository.getBlocks(it.id).single() }
        assertEquals(2, before.total)
        assertEquals(setOf("2026-10-01", "2026-10-02"), before.items.map { it.dayKey }.toSet())
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)

        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = {
            fail("全 SKIP 且索引可用时不应调用 rebuildSearchIndexData")
        }
        val stats = try {
            backupService.importBackup(packageFile, ImportMode.SKIP)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals(2, stats.skippedDays)
        assertEquals(0, stats.importedBlocks)
        assertEquals(0, stats.importedImages)
        assertEquals("全 SKIP 不应改变搜索结果", before, search("全跳过检索词"))
        assertEquals(
            "全 SKIP 不应改动 diary 行",
            beforeDiaries,
            listOf("2026-10-01", "2026-10-02").map { repository.getDiaryByDay(it)!! },
        )
        assertEquals(
            "全 SKIP 不应改动 edit_block 行",
            beforeBlocks,
            beforeDiaries.map { repository.getBlocks(it.id).single() },
        )
        assertEquals(2, repository.countDiaries())
        assertTrue("全 SKIP 后索引仍应 ready", repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertFalse(
            "全 SKIP 且索引可用时不应打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
    }

    @Test
    fun `all skipped import rebuilds a stale index so search works immediately`() = runBlocking {
        repository.prepare()
        writeDay("2026-10-03", "过期索引关键词 甲")
        writeDay("2026-10-04", "过期索引关键词 乙")
        val packageFile = exportPackage()
        makeIndexFieldsStale("2026-10-03", "2026-10-04")
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
        assertFalse(repository.searchIndexReady())
        if (!repository.ftsSupported) {
            assertEquals("索引字段已过期，未重建时搜不到", 0, search("过期索引关键词").total)
        }

        var rebuildCalls = 0
        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        val stats = try {
            backupService.importBackup(packageFile, ImportMode.SKIP)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals(2, stats.skippedDays)
        assertEquals("索引未就绪时全 SKIP 必须调用 rebuildSearchIndexData", 1, rebuildCalls)
        assertTrue(
            "索引未就绪时全 SKIP 必须打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
        assertTrue("索引未就绪时全 SKIP 不能跳过重建", repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        val hits = search("过期索引关键词")
        assertEquals(2, hits.total)
        assertEquals(setOf("2026-10-03", "2026-10-04"), hits.items.map { it.dayKey }.toSet())
    }

    @Test
    fun `skip import adding one day rebuilds the whole index and is immediately searchable`() = runBlocking {
        repository.prepare()
        writeDay("2026-10-05", "已存在日关键词 保持")
        writeDay("2026-10-06", "新增日关键词 可搜")
        val packageFile = exportPackage()
        repository.deleteDiaryByDay("2026-10-06")
        makeIndexFieldsStale("2026-10-05")
        assertTrue("版本仍是当前值，仅字段变坏", repository.searchIndexReady())

        var rebuildCalls = 0
        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        val stats = try {
            backupService.importBackup(packageFile, ImportMode.SKIP)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(1, stats.importedDays)
        assertEquals(1, stats.skippedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals("有新增日时即使索引就绪也必须调用 rebuildSearchIndexData", 1, rebuildCalls)
        assertTrue(
            "有新增日时必须打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertEquals("新增日应立即可搜", 1, search("新增日关键词").total)
        assertEquals(
            "新增日导入仍必须全量重建（修复未受影响的陈旧索引）",
            1,
            search("已存在日关键词").total,
        )
    }

    @Test
    fun `overwrite import still rebuilds the whole index and is immediately searchable`() = runBlocking {
        repository.prepare()
        writeDay("2026-10-07", "备份覆盖日新关键词")
        val packageFile = exportPackage()
        // 10-07 本机多一条不同内容；10-08 是本机独有、不在备份里。
        writeDay("2026-10-07", "本机旧内容")
        writeDay("2026-10-08", "未改日旧索引关键词")
        makeIndexFieldsStale("2026-10-08")
        assertTrue(repository.searchIndexReady())

        var rebuildCalls = 0
        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        val stats = try {
            backupService.importBackup(packageFile, ImportMode.OVERWRITE)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.skippedDays)
        assertEquals(1, stats.overwrittenDays)
        assertEquals("有覆盖时即使索引就绪也必须调用 rebuildSearchIndexData", 1, rebuildCalls)
        assertTrue(
            "有覆盖时必须打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertEquals("覆盖后的备份内容应立即可搜", 1, search("备份覆盖日新关键词").total)
        assertEquals("覆盖后旧内容应消失", 0, search("本机旧内容").total)
        assertEquals(
            "覆盖导入仍必须全量重建（修复未受影响的陈旧索引）",
            1,
            search("未改日旧索引关键词").total,
        )
    }

    @Test
    fun `empty backup with a ready index changes nothing and keeps search intact`() = runBlocking {
        repository.prepare()
        val emptyPackage = exportPackage() // 此时没有任何日记
        writeDay("2026-10-09", "空备份后的本机关键词")
        val before = search("空备份后的本机关键词")
        assertEquals(1, before.total)
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)

        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = {
            fail("空备份且索引可用时不应调用 rebuildSearchIndexData")
        }
        val stats = try {
            backupService.importBackup(emptyPackage, ImportMode.SKIP)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.skippedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals(0, stats.importedBlocks)
        assertEquals(0, stats.importedImages)
        assertEquals("空备份不应改变本机数据/搜索结果", before, search("空备份后的本机关键词"))
        assertEquals(1, repository.countDiaries())
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertFalse(
            "空备份且索引可用时不应打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
    }

    @Test
    fun `empty backup with a stale index still rebuilds so search works`() = runBlocking {
        repository.prepare()
        val emptyPackage = exportPackage()
        writeDay("2026-10-10", "空备份过期索引关键词")
        makeIndexFieldsStale("2026-10-10")
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
        assertFalse(repository.searchIndexReady())
        if (!repository.ftsSupported) {
            assertEquals(0, search("空备份过期索引关键词").total)
        }

        var rebuildCalls = 0
        ShadowLog.clear()
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        val stats = try {
            backupService.importBackup(emptyPackage, ImportMode.SKIP)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.skippedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals("空备份 + 索引未就绪时仍必须调用 rebuildSearchIndexData", 1, rebuildCalls)
        assertTrue(
            "空备份 + 索引未就绪时必须打印搜索索引重建完成",
            ShadowLog.getLogs().any { it.msg?.contains("搜索索引重建完成") == true },
        )
        assertTrue("空备份 + 索引未就绪也必须恢复索引", repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertEquals(1, search("空备份过期索引关键词").total)
    }
}
