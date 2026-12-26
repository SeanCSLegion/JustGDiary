package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiaryOpenHelper
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.service.BackupService
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * S2 搜索索引拆分的 characterization 测试：固定当前可观察行为，不改生产代码。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiarySearchIndexContractTest {

    private lateinit var context: Context
    private lateinit var settings: SettingsStore
    private lateinit var repository: DiaryRepository
    private lateinit var backupService: BackupService

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        settings = SettingsStore(context)
        repository = DiaryRepository(context, settings)
        backupService = BackupService(context, repository, settings)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        repository.imagesDir.deleteRecursively()
    }

    private fun contentFor(text: String): String =
        ContentFlatten.serializeContent(listOf(ContentPart(text = text)))

    private fun noon(date: LocalDate): Long =
        date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun withDatabase(block: (SQLiteDatabase) -> Unit) {
        val helper = JustDiaryOpenHelper(context)
        try {
            block(helper.writableDatabase)
        } finally {
            helper.close()
        }
    }

    @Test
    fun `searchIndexReady reads the persisted index version synchronously`() {
        assertFalse(repository.searchIndexReady())

        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION
        assertTrue(repository.searchIndexReady())

        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
        assertFalse(repository.searchIndexReady())
    }

    @Test
    fun `ensureSearchIndex rebuilds stale index fields and writes the index version`() = runBlocking {
        repository.prepare()
        val date = LocalDate.of(2026, 3, 5)
        repository.addBlock(noon(date), contentFor("重建后可搜索"), dayStartHour = 0)
        val diary = repository.getDiaryByDay(date.toString())!!
        val block = repository.getBlocks(diary.id).single()
        withDatabase { db ->
            db.execSQL(
                "UPDATE edit_block SET search_text = ? WHERE id = ?",
                arrayOf<Any?>("stale", block.id),
            )
            db.execSQL(
                "UPDATE diary SET summary = ?, search_text = ? WHERE id = ?",
                arrayOf<Any?>("stale", "stale", diary.id),
            )
        }
        settings.searchIndexVersion = 0

        repository.ensureSearchIndex()

        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        val rebuiltDiary = repository.getDiaryByDay(date.toString())!!
        assertEquals("重建后可搜索", rebuiltDiary.searchText)
        assertEquals("重建后可搜索", rebuiltDiary.summary)
        assertEquals("重建后可搜索", repository.getBlocks(diary.id).single().searchText)
        val hits = repository.search("重建", "0000-01-01", "9999-12-31", 0)
        assertEquals(1, hits.total)
        assertEquals(listOf(date.toString()), hits.items.map { it.dayKey })
    }

    @Test
    fun `ensureSearchIndex does not rebuild while the index version is current`() = runBlocking {
        repository.prepare()
        val date = LocalDate.of(2026, 3, 6)
        repository.addBlock(noon(date), contentFor("保持陈旧"), dayStartHour = 0)
        val diary = repository.getDiaryByDay(date.toString())!!
        withDatabase { db ->
            db.execSQL(
                "UPDATE edit_block SET search_text = ? WHERE diary_id = ?",
                arrayOf<Any?>("stale", diary.id),
            )
        }
        assertTrue(repository.searchIndexReady())

        repository.ensureSearchIndex()

        assertEquals("stale", repository.getBlocks(diary.id).single().searchText)
    }

    @Test
    fun `rebuildSearchIndex rewrites block and diary fields and records the index version`() = runBlocking {
        repository.prepare()
        val date = LocalDate.of(2026, 4, 6)
        val dayKey = date.toString()
        val rawContent = ContentFlatten.serializeContent(
            listOf(
                ContentPart(text = "重建索引正文"),
                ContentPart(style = ContentPartStyle.image, src = "photo.jpg"),
            ),
        )
        val expectedContent = repository.normalizeContent(rawContent)
        withDatabase { db ->
            db.execSQL(
                "INSERT INTO diary(id, day_key, summary, search_text, created_utc, updated_utc) " +
                    "VALUES(7, ?, ?, ?, 1, 1)",
                arrayOf<Any?>(dayKey, "旧摘要", "旧搜索"),
            )
            db.execSQL(
                "INSERT INTO edit_block(id, diary_id, start_time_utc, content_json, search_text, created_utc, updated_utc) " +
                    "VALUES(70, 7, ?, ?, ?, 1, 1)",
                arrayOf<Any?>(noon(date), rawContent, "旧索引"),
            )
        }
        settings.searchIndexVersion = 0

        repository.rebuildSearchIndex()

        val diary = repository.getDiaryByDay(dayKey)!!
        val block = repository.getBlocks(diary.id).single()
        assertEquals(expectedContent, block.contentJson)
        assertTrue("重建应归一图片 src", block.contentJson.contains("images/photo.jpg"))
        assertEquals("重建索引正文", block.searchText)
        assertEquals("重建索引正文", diary.searchText)
        assertEquals("重建索引正文", diary.summary)
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertTrue(repository.searchIndexReady())
        assertEquals(1, repository.search("重建索引", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `search totals diaries and applies offset pagination`() = runBlocking {
        repository.prepare()
        val firstDate = LocalDate.of(2026, 5, 1)
        val secondDate = LocalDate.of(2026, 5, 2)
        repository.addBlock(noon(firstDate), contentFor("咖啡 第一条"), dayStartHour = 0)
        repository.addBlock(noon(firstDate), contentFor("咖啡 同一天第二条"), dayStartHour = 0)
        repository.addBlock(noon(secondDate), contentFor("咖啡 第二天"), dayStartHour = 0)

        val firstPage = repository.search("咖啡", "0000-01-01", "9999-12-31", offset = 0)
        assertEquals(2, firstPage.total)
        assertEquals(
            listOf(secondDate.toString(), firstDate.toString()),
            firstPage.items.map { it.dayKey },
        )
        assertFalse(firstPage.hasMore)

        val secondPage = repository.search("咖啡", "0000-01-01", "9999-12-31", offset = 1)
        assertEquals(2, secondPage.total)
        assertEquals(listOf(firstDate.toString()), secondPage.items.map { it.dayKey })
        assertFalse(secondPage.hasMore)

        val beyond = repository.search("咖啡", "0000-01-01", "9999-12-31", offset = 2)
        assertEquals(2, beyond.total)
        assertTrue(beyond.items.isEmpty())
        assertFalse(beyond.hasMore)

        val negative = repository.search("咖啡", "0000-01-01", "9999-12-31", offset = -5)
        assertEquals(firstPage.items.map { it.dayKey }, negative.items.map { it.dayKey })
    }

    @Test
    fun `merge path rebuilds the index and records its version without reacquiring the write lock`() =
        runBlocking {
            repository.prepare()
            val date = LocalDate.of(2026, 7, 1)
            repository.addBlock(noon(date), contentFor("合并索引关键词"), dayStartHour = 0)
            val packageFile = backupService.exportBackup(includeSettings = false)
            try {
                repository.deleteDiaryByDay(date.toString())
                settings.searchIndexVersion = 0
                assertFalse(repository.searchIndexReady())

                withTimeout(10_000) {
                    backupService.importBackup(packageFile, ImportMode.OVERWRITE)
                }

                assertTrue(repository.searchIndexReady())
                assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
                val hits = repository.search("合并索引关键词", "0000-01-01", "9999-12-31", 0)
                assertEquals(1, hits.total)
                assertEquals(date.toString(), hits.items.single().dayKey)
            } finally {
                packageFile.delete()
            }
        }

    @Test
    fun `search stops at the page limit and reports hasMore from the extra row`() = runBlocking {
        repository.prepare()
        val start = LocalDate.of(2025, 1, 1)
        val days = (0 until (JustDiarySchema.SEARCH_LIMIT + 1)).map { start.plusDays(it.toLong()) }
        withDatabase { db ->
            db.beginTransactionNonExclusive()
            try {
                days.forEachIndexed { index, date ->
                    db.execSQL(
                        JustDiarySchema.INSERT_DIARY,
                        arrayOf<Any?>(date.toString(), 1L, 1L),
                    )
                    val diaryId = db.rawQuery("SELECT last_insert_rowid();", null).use { c ->
                        if (c.moveToFirst()) c.getLong(0) else 0L
                    }
                    db.execSQL(
                        JustDiarySchema.INSERT_BLOCK,
                        arrayOf<Any?>(
                            diaryId,
                            noon(date),
                            contentFor("分页关键词 第${index}天"),
                            "",
                            1L,
                            1L,
                        ),
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        repository.rebuildSearchIndex()

        val firstPage = repository.search("分页关键词", "0000-01-01", "9999-12-31", offset = 0)
        assertEquals(JustDiarySchema.SEARCH_LIMIT + 1, firstPage.total)
        assertEquals(JustDiarySchema.SEARCH_LIMIT, firstPage.items.size)
        assertTrue(firstPage.hasMore)
        assertEquals(days.last().toString(), firstPage.items.first().dayKey)
        assertEquals(days[1].toString(), firstPage.items.last().dayKey)

        val secondPage = repository.search(
            "分页关键词",
            "0000-01-01",
            "9999-12-31",
            offset = JustDiarySchema.SEARCH_LIMIT,
        )
        assertEquals(JustDiarySchema.SEARCH_LIMIT + 1, secondPage.total)
        assertEquals(listOf(days.first().toString()), secondPage.items.map { it.dayKey })
        assertFalse(secondPage.hasMore)
    }

    @Test
    fun `rebuildSearchIndex rethrows cancellation while waiting for the write lock`() = runBlocking {
        repository.prepare()
        val date = LocalDate.of(2026, 8, 1)
        repository.addBlock(
            noon(date),
            ContentFlatten.serializeContent(
                listOf(
                    ContentPart(text = "取消测试"),
                    ContentPart(style = ContentPartStyle.image, src = "images/cancel.jpg"),
                ),
            ),
            dayStartHour = 0,
        )
        val backupFile = File(context.cacheDir, "s2-cancel-backup.db")
        repository.snapshotDatabaseTo(backupFile)

        val copyEntered = CompletableDeferred<Unit>()
        val releaseCopy = CompletableDeferred<Unit>()
        val mergeJob = launch(Dispatchers.IO) {
            repository.mergeBackupDatabase(backupFile.absolutePath, ImportMode.OVERWRITE) { src ->
                copyEntered.complete(Unit)
                runBlocking { releaseCopy.await() }
                src
            }
        }
        try {
            withTimeout(5_000) { copyEntered.await() }

            var cancellation: CancellationException? = null
            val rebuildJob = launch {
                try {
                    repository.rebuildSearchIndex()
                } catch (error: CancellationException) {
                    cancellation = error
                    throw error
                }
            }
            delay(100)
            rebuildJob.cancel()
            releaseCopy.complete(Unit)
            mergeJob.join()
            rebuildJob.join()

            assertTrue("rebuildSearchIndex 必须重新抛出取消", cancellation is CancellationException)
        } finally {
            releaseCopy.complete(Unit)
            mergeJob.join()
            backupFile.delete()
        }
    }

    @Test
    fun `search falls back to LIKE when FTS is unavailable`() = runBlocking {
        assumeFalse("该环境支持 FTS5，不适用 LIKE 降级断言", repository.ftsSupported)
        repository.prepare()
        val date = LocalDate.of(2026, 6, 1)
        repository.addBlock(noon(date), contentFor("今天深圳的天气很好"), dayStartHour = 0)

        val result = repository.search("深圳", "0000-01-01", "9999-12-31", 0)

        assertEquals(1, result.total)
        assertEquals(1, result.items.size)
        assertFalse(result.hasMore)
        assertEquals(date.toString(), result.items.single().dayKey)
        assertTrue(
            "LIKE 降级摘要应高亮命中：${result.items.single().snippet}",
            result.items.single().snippet.contains("<hl>深圳</hl>"),
        )
    }
}
