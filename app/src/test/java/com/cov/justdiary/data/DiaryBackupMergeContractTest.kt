package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
 * S1 备份合并器拆分前的 characterization 测试：只固定可观察行为，不改生产代码。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryBackupMergeContractTest {

    private lateinit var context: Context
    private lateinit var settings: SettingsStore
    private lateinit var repository: DiaryRepository
    private val temporaryFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        settings = SettingsStore(context)
        repository = DiaryRepository(context, settings)
    }

    @After
    fun tearDown() {
        temporaryFiles.forEach { if (it.exists()) it.deleteRecursively() }
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        repository.imagesDir.deleteRecursively()
    }

    private data class BackupBlock(
        val contentJson: String,
        val startTimeUtc: Long = 1_700_000_000_000L,
        val createdUtc: Long = 11L,
        val updatedUtc: Long = 22L,
    )

    private data class BackupDiary(
        val dayKey: String,
        val blocks: List<BackupBlock>,
        val createdUtc: Long = 101L,
        val updatedUtc: Long = 202L,
    )

    private fun textContent(text: String): String =
        ContentFlatten.serializeContent(listOf(ContentPart(text = text)))

    private fun imageContent(text: String, src: String): String =
        ContentFlatten.serializeContent(
            listOf(
                ContentPart(text = text),
                ContentPart(style = ContentPartStyle.image, src = src),
            ),
        )

    private fun lastInsertRowId(db: SQLiteDatabase): Long =
        db.rawQuery("SELECT last_insert_rowid();", null).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        }

    private fun temporaryFile(prefix: String): File =
        File(context.cacheDir, "$prefix-${System.nanoTime()}.db").also { temporaryFiles += it }

    private fun backupDatabase(
        diaries: List<BackupDiary>,
        includeDiaryTimestamps: Boolean = true,
    ): File {
        val file = temporaryFile("s1-merge-backup")
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            if (includeDiaryTimestamps) {
                db.execSQL(JustDiarySchema.CREATE_DIARY)
            } else {
                db.execSQL(
                    "CREATE TABLE diary (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "day_key TEXT NOT NULL UNIQUE, " +
                        "summary TEXT NOT NULL DEFAULT '', " +
                        "search_text TEXT NOT NULL DEFAULT '');",
                )
            }
            db.execSQL(JustDiarySchema.CREATE_EDIT_BLOCK)
            for (diary in diaries) {
                if (includeDiaryTimestamps) {
                    db.execSQL(
                        "INSERT INTO diary(day_key, created_utc, updated_utc) VALUES (?, ?, ?);",
                        arrayOf<Any?>(diary.dayKey, diary.createdUtc, diary.updatedUtc),
                    )
                } else {
                    db.execSQL("INSERT INTO diary(day_key) VALUES (?);", arrayOf<Any?>(diary.dayKey))
                }
                val diaryId = lastInsertRowId(db)
                for (block in diary.blocks) {
                    db.execSQL(
                        JustDiarySchema.INSERT_BLOCK,
                        arrayOf<Any?>(
                            diaryId,
                            block.startTimeUtc,
                            block.contentJson,
                            "",
                            block.createdUtc,
                            block.updatedUtc,
                        ),
                    )
                }
            }
            db.version = JustDiarySchema.VERSION
        } finally {
            db.close()
        }
        return file
    }

    private fun noon(date: LocalDate): Long =
        date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private suspend fun addMainDay(dayKey: String, text: String, imageName: String? = null) {
        val parts = buildList {
            add(ContentPart(text = text))
            if (imageName != null) {
                add(ContentPart(style = ContentPartStyle.image, src = "images/$imageName"))
            }
        }
        repository.addBlock(
            startTimeUtc = noon(LocalDate.parse(dayKey)),
            contentJson = ContentFlatten.serializeContent(parts),
            dayStartHour = 4,
        )
    }

    private fun writeImage(name: String): File =
        File(repository.imagesDir, name).also {
            it.parentFile?.mkdirs()
            it.writeBytes(byteArrayOf(1, 2, 3, 4))
        }

    private fun readMainBlocksWithSeparateConnection(): List<String> {
        val path = context.getDatabasePath(JustDiarySchema.DB_NAME).absolutePath
        return SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT content_json FROM edit_block;", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getString(0) ?: "") }
            }
        }
    }

    @Test
    fun `skip mode leaves existing diary rows untouched and imports only missing days`() = runBlocking {
        repository.prepare()
        addMainDay("2026-01-02", "本机保留")
        val existingDiary = repository.getDiaryByDay("2026-01-02")!!
        val existingBlock = repository.getBlocks(existingDiary.id).single()
        val backup = backupDatabase(
            listOf(
                BackupDiary("2026-01-01", listOf(BackupBlock(textContent("备份新日")))),
                BackupDiary("2026-01-02", listOf(BackupBlock(textContent("备份覆盖日")))),
            ),
        )

        val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { it }

        assertEquals(1, stats.importedDays)
        assertEquals(1, stats.skippedDays)
        assertEquals(0, stats.overwrittenDays)
        assertEquals(1, stats.importedBlocks)
        assertEquals(0, stats.importedImages)

        val kept = repository.getDiaryByDay("2026-01-02")!!
        assertEquals(existingDiary.id, kept.id)
        assertEquals(existingDiary.createdUtc, kept.createdUtc)
        assertEquals(existingDiary.updatedUtc, kept.updatedUtc)
        assertEquals(existingBlock.id, repository.getBlocks(kept.id).single().id)
        assertTrue(repository.getBlocks(kept.id).single().contentJson.contains("本机保留"))
        val imported = repository.getDiaryByDay("2026-01-01")!!
        assertTrue(repository.getBlocks(imported.id).single().contentJson.contains("备份新日"))
        assertEquals(1, repository.search("备份新日", "0000-01-01", "9999-12-31", 0).total)
        assertEquals(0, repository.search("备份覆盖日", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `overwrite deletes old blocks and diary and uses backup day key and timestamps`() = runBlocking {
        repository.prepare()
        addMainDay("2026-02-03", "旧内容")
        val oldDiary = repository.getDiaryByDay("2026-02-03")!!
        val oldBlock = repository.getBlocks(oldDiary.id).single()
        val backupCreated = 1_700_000_111_000L
        val backupUpdated = 1_700_000_222_000L
        val blockCreated = 1_700_000_333_000L
        val blockUpdated = 1_700_000_444_000L
        val backup = backupDatabase(
            listOf(
                BackupDiary(
                    dayKey = "2026-02-03",
                    blocks = listOf(
                        BackupBlock(
                            contentJson = textContent("备份替换后的内容"),
                            startTimeUtc = 123L,
                            createdUtc = blockCreated,
                            updatedUtc = blockUpdated,
                        ),
                    ),
                    createdUtc = backupCreated,
                    updatedUtc = backupUpdated,
                ),
            ),
        )

        val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { it }

        assertEquals(0, stats.importedDays)
        assertEquals(0, stats.skippedDays)
        assertEquals(1, stats.overwrittenDays)
        assertEquals(1, stats.importedBlocks)
        assertEquals(0, stats.importedImages)
        val replaced = repository.getDiaryByDay("2026-02-03")!!
        assertNotEquals(oldDiary.id, replaced.id)
        assertEquals("2026-02-03", replaced.dayKey)
        assertEquals(backupCreated, replaced.createdUtc)
        assertEquals(backupUpdated, replaced.updatedUtc)
        assertTrue("旧 diary 的块应已删除", repository.getBlocks(oldDiary.id).isEmpty())
        val replacement = repository.getBlocks(replaced.id).single()
        assertNotEquals(oldBlock.id, replacement.id)
        assertEquals(123L, replacement.startTimeUtc)
        assertEquals(blockCreated, replacement.createdUtc)
        assertEquals(blockUpdated, replacement.updatedUtc)
        assertTrue(replacement.contentJson.contains("备份替换后的内容"))
        assertEquals(0, repository.search("旧内容", "0000-01-01", "9999-12-31", 0).total)
        assertEquals(1, repository.search("备份替换后的内容", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `merge falls back to the current time when backup diary timestamps are missing`() = runBlocking {
        repository.prepare()
        val backup = backupDatabase(
            listOf(
                BackupDiary(
                    "2026-02-04",
                    listOf(BackupBlock(textContent("没有时间列的备份"))),
                ),
            ),
            includeDiaryTimestamps = false,
        )
        val before = System.currentTimeMillis()

        repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { it }

        val after = System.currentTimeMillis()
        val diary = repository.getDiaryByDay("2026-02-04")!!
        assertTrue("created 应在合并当前时间窗内：${diary.createdUtc}", diary.createdUtc in before..after)
        assertTrue("updated 应在合并当前时间窗内：${diary.updatedUtc}", diary.updatedUtc in before..after)
    }

    @Test
    fun `merge keeps its transaction open while copyImage runs and deletes old images only after commit`() =
        runBlocking {
            repository.prepare()
            val dayKey = "2026-03-01"
            val oldImage = writeImage("old_merge.jpg")
            addMainDay(dayKey, "旧事务内容", imageName = oldImage.name)
            val oldDiary = repository.getDiaryByDay(dayKey)!!
            val oldBlock = repository.getBlocks(oldDiary.id).single()
            settings.searchIndexVersion = 0
            val newImage = writeImage("new_merge.jpg")
            val backup = backupDatabase(
                listOf(
                    BackupDiary(
                        dayKey,
                        listOf(BackupBlock(imageContent("新事务内容", "images/${newImage.name}"))),
                    ),
                ),
            )
            val copied = mutableListOf<String>()
            val copyEntered = CompletableDeferred<Unit>()
            val releaseCopy = CompletableDeferred<Unit>()
            val mergeJob = launch(Dispatchers.IO) {
                repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { src ->
                    copied += src
                    copyEntered.complete(Unit)
                    runBlocking { releaseCopy.await() }
                    src
                }
            }
            try {
                withTimeout(5_000) { copyEntered.await() }

                assertEquals(listOf("images/${newImage.name}"), copied)
                assertTrue("afterCommit 删除前旧图必须仍在", oldImage.exists())
                assertTrue(newImage.exists())
                val visibleWhilePaused = readMainBlocksWithSeparateConnection()
                assertTrue(
                    "未提交事务对独立连接不可见：$visibleWhilePaused",
                    visibleWhilePaused.any { it.contains("旧事务内容") },
                )
                assertFalse(
                    "合并未提交前不应读到新内容",
                    visibleWhilePaused.any { it.contains("新事务内容") },
                )
                assertFalse(repository.searchIndexReady())
            } finally {
                releaseCopy.complete(Unit)
                mergeJob.join()
            }

            assertTrue(repository.searchIndexReady())
            assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
            assertFalse("提交后旧图应被清理", oldImage.exists())
            assertTrue(newImage.exists())
            val diary = repository.getDiaryByDay(dayKey)!!
            assertTrue(repository.getBlocks(oldDiary.id).isEmpty())
            assertTrue(repository.getBlocks(diary.id).single().contentJson.contains("新事务内容"))
            assertEquals(1, repository.search("新事务内容", "0000-01-01", "9999-12-31", 0).total)
            assertEquals(0, repository.search("旧事务内容", "0000-01-01", "9999-12-31", 0).total)
        }

    @Test
    fun `a failed overwrite rolls back old data and keeps old image files`() = runBlocking {
        repository.prepare()
        val dayKey = "2026-03-02"
        val oldImage = writeImage("old_rollback.jpg")
        addMainDay(dayKey, "旧回滚内容", imageName = oldImage.name)
        val oldDiary = repository.getDiaryByDay(dayKey)!!
        val oldBlock = repository.getBlocks(oldDiary.id).single()
        val backup = backupDatabase(
            listOf(
                BackupDiary(
                    dayKey,
                    listOf(BackupBlock(imageContent("新回滚内容", "images/new_rollback.jpg"))),
                ),
            ),
        )

        val error = runCatching {
            repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) {
                throw IllegalStateException("copyImage failed")
            }
        }.exceptionOrNull()

        assertTrue("copyImage 的异常应继续抛出：$error", error is IllegalStateException)
        val restored = repository.getDiaryByDay(dayKey)!!
        assertEquals(oldDiary.id, restored.id)
        assertEquals(oldDiary.createdUtc, restored.createdUtc)
        assertEquals(oldDiary.updatedUtc, restored.updatedUtc)
        val restoredBlock = repository.getBlocks(restored.id).single()
        assertEquals(oldBlock.id, restoredBlock.id)
        assertEquals(oldBlock.contentJson, restoredBlock.contentJson)
        assertTrue("失败回滚不能删除旧图", oldImage.exists())
        assertFalse(File(repository.imagesDir, "new_rollback.jpg").exists())
        assertEquals(1, repository.search("旧回滚内容", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `merge copies images only for imported days and leaves importedImages to BackupService`() =
        runBlocking {
            repository.prepare()
            addMainDay("2026-04-02", "本机保留")
            val backup = backupDatabase(
                listOf(
                    BackupDiary("2026-04-01", listOf(BackupBlock(imageContent("备份新日", "images/a.jpg")))),
                    BackupDiary("2026-04-02", listOf(BackupBlock(imageContent("备份覆盖日", "images/b.jpg")))),
                ),
            )
            val copied = mutableListOf<String>()

            val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { src ->
                copied += src
                src
            }

            assertEquals(listOf("images/a.jpg"), copied)
            assertEquals(1, stats.importedDays)
            assertEquals(1, stats.skippedDays)
            assertEquals(0, stats.overwrittenDays)
            assertEquals(1, stats.importedBlocks)
            assertEquals(0, stats.importedImages)
        }

    @Test
    fun `invalid backup schema throws InvalidManifest before writing rows or copying images`() = runBlocking {
        repository.prepare()
        addMainDay("2026-05-01", "本机完好")
        val oldDiary = repository.getDiaryByDay("2026-05-01")!!
        val oldBlock = repository.getBlocks(oldDiary.id).single()
        val backup = backupDatabase(
            listOf(
                BackupDiary(
                    "2026-05-01",
                    listOf(BackupBlock(imageContent("新内容", "images/new.jpg"))),
                ),
            ),
        )
        SQLiteDatabase.openDatabase(backup.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("ALTER TABLE edit_block ADD COLUMN legacy TEXT;")
        }

        val copied = mutableListOf<String>()
        val error = runCatching {
            repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { src ->
                copied += src
                src
            }
        }.exceptionOrNull()

        assertTrue("应抛 InvalidManifest，实际 $error", error is BackupException.InvalidManifest)
        assertTrue(error!!.message.orEmpty().contains("edit_block"))
        assertTrue("schema 校验失败前不得调用 copyImage", copied.isEmpty())
        val diary = repository.getDiaryByDay("2026-05-01")!!
        assertEquals(oldDiary.id, diary.id)
        assertEquals(oldBlock.id, repository.getBlocks(diary.id).single().id)
        assertEquals(oldBlock.contentJson, repository.getBlocks(diary.id).single().contentJson)
    }

    @Test
    fun `snapshotDatabaseTo replaces an existing target with a valid snapshot`() = runBlocking {
        repository.prepare()
        addMainDay("2026-06-01", "快照里的内容")
        val target = temporaryFile("s1-snapshot")
        target.writeBytes("old-not-a-database".toByteArray())

        repository.snapshotDatabaseTo(target)

        assertTrue(target.exists())
        val (version, diaryCount, contents) =
            SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val version = db.version
                val diaryCount = db.rawQuery("SELECT COUNT(*) FROM diary;", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else -1
                }
                val contents = db.rawQuery("SELECT content_json FROM edit_block;", null).use { c ->
                    buildList { while (c.moveToNext()) add(c.getString(0) ?: "") }
                }
                Triple(version, diaryCount, contents)
            }
        assertEquals(JustDiarySchema.VERSION, version)
        assertEquals(1, diaryCount)
        assertTrue(contents.single().contains("快照里的内容"))
    }

    @Test
    fun `snapshotDatabaseTo maps failure to delete an old target to BackupException Database`() = runBlocking {
        val target = File(context.cacheDir, "s1-snapshot-blocked-${System.nanoTime()}").also {
            temporaryFiles += it
            it.mkdirs()
        }
        val blocker = File(target, "keep.txt").apply { writeText("still here") }

        val error = runCatching { repository.snapshotDatabaseTo(target) }.exceptionOrNull()

        assertTrue("实际异常：$error", error is BackupException.Database)
        assertTrue(error!!.message.orEmpty().contains("无法删除旧的快照文件"))
        assertTrue(blocker.exists())
    }

    @Test
    fun `merge keeps its write boundary until it finishes`() = runBlocking {
        repository.prepare()
        val backup = backupDatabase(
            listOf(
                BackupDiary(
                    "2026-07-01",
                    listOf(BackupBlock(imageContent("合并内容", "images/merge.jpg"))),
                ),
            ),
        )
        val copyEntered = CompletableDeferred<Unit>()
        val releaseCopy = CompletableDeferred<Unit>()
        val mergeJob = launch(Dispatchers.IO) {
            repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { src ->
                copyEntered.complete(Unit)
                runBlocking { releaseCopy.await() }
                src
            }
        }
        var writeJob: Job? = null
        try {
            withTimeout(5_000) { copyEntered.await() }
            val writeStarted = CompletableDeferred<Unit>()
            var writeDone = false
            writeJob = launch(start = CoroutineStart.UNDISPATCHED) {
                writeStarted.complete(Unit)
                repository.addBlock(
                    startTimeUtc = noon(LocalDate.parse("2026-07-02")),
                    contentJson = textContent("并发写入"),
                    dayStartHour = 4,
                )
                writeDone = true
            }
            assertTrue(writeStarted.isCompleted)
            assertFalse("merge 进行中，其他写必须等待", writeDone)

            releaseCopy.complete(Unit)
            mergeJob.join()
            writeJob.join()
            assertTrue(writeDone)
            assertNotNull(repository.getDiaryByDay("2026-07-01"))
            assertNotNull(repository.getDiaryByDay("2026-07-02"))
        } finally {
            releaseCopy.complete(Unit)
            mergeJob.join()
            writeJob?.join()
        }
    }

    // ------------------------------------------------------------------ 索引版本只能随提交前进

    @Test
    fun `merge marks the index ready only after the transaction commits`() = runBlocking {
        repository.prepare()
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
        assertFalse(repository.searchIndexReady())
        val backup = backupDatabase(
            listOf(BackupDiary("2026-08-01", listOf(BackupBlock(textContent("提交后才 ready"))))),
        )
        var readyBeforeCommit: Boolean? = null
        repository.afterRebuildBeforeCommitForTest = { readyBeforeCommit = repository.searchIndexReady() }
        try {
            val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { it }
            assertEquals(1, stats.importedDays)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }
        assertEquals("index version 不能在事务提交前写入", false, readyBeforeCommit)
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertEquals(1, repository.search("提交后才 ready", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `a rollback after rebuilding the index does not advance its version and retry recovers`() = runBlocking {
        repository.prepare()
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION - 1
        assertFalse(repository.searchIndexReady())
        val backup = backupDatabase(
            listOf(BackupDiary("2026-08-02", listOf(BackupBlock(textContent("回滚后重试恢复"))))),
        )
        var hookRan = false
        var readyInHook: Boolean? = null
        repository.afterRebuildBeforeCommitForTest = {
            hookRan = true
            readyInHook = repository.searchIndexReady()
            throw IllegalStateException("injected failure after index rebuild")
        }
        try {
            val error = runCatching {
                repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { it }
            }.exceptionOrNull()
            assertTrue("应注入到重建之后的回滚，实际 exception=$error", error is IllegalStateException)
            assertEquals("injected failure after index rebuild", error?.message)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }

        assertTrue("注入点必须在 index 重建之后", hookRan)
        assertEquals("回滚路径不能在提交前改 ready", false, readyInHook)
        assertFalse("事务回滚后 searchIndexReady 不能为 true", repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION - 1, settings.searchIndexVersion)
        assertNull("回滚后新日不能留在库里", repository.getDiaryByDay("2026-08-02"))

        // 下一次重试正常提交：重建索引并恢复 ready，立即可搜。
        val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { it }
        assertEquals(1, stats.importedDays)
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
        assertEquals(1, repository.search("回滚后重试恢复", "0000-01-01", "9999-12-31", 0).total)
    }

    @Test
    fun `an imported day without blocks still triggers a rebuild when the index is usable`() = runBlocking {
        repository.prepare()
        assertTrue(repository.searchIndexReady())
        val backup = backupDatabase(listOf(BackupDiary("2026-08-03", emptyList())))

        var rebuildCalls = 0
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        try {
            val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.SKIP) { it }
            assertEquals(1, stats.importedDays)
            assertEquals(0, stats.importedBlocks)
            assertEquals("importedDays > 0 仍属数据变更，不能跳过 rebuild", 1, rebuildCalls)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }
        assertTrue(repository.getDiaryByDay("2026-08-03") != null)
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
    }

    @Test
    fun `overwriting a day with an empty backup day still triggers a rebuild when the index is usable`() = runBlocking {
        repository.prepare()
        addMainDay("2026-08-04", "将被空日覆盖")
        assertTrue(repository.searchIndexReady())
        val backup = backupDatabase(listOf(BackupDiary("2026-08-04", emptyList())))

        var rebuildCalls = 0
        repository.afterRebuildBeforeCommitForTest = { rebuildCalls++ }
        try {
            val stats = repository.mergeBackupDatabase(backup.absolutePath, ImportMode.OVERWRITE) { it }
            assertEquals(1, stats.overwrittenDays)
            assertEquals(0, stats.importedBlocks)
            assertEquals("overwrittenDays > 0 仍属数据变更，不能跳过 rebuild", 1, rebuildCalls)
        } finally {
            repository.afterRebuildBeforeCommitForTest = null
        }
        assertEquals(0, repository.getBlocks(repository.getDiaryByDay("2026-08-04")!!.id).size)
        assertEquals(0, repository.search("将被空日覆盖", "0000-01-01", "9999-12-31", 0).total)
        assertTrue(repository.searchIndexReady())
        assertEquals(JustDiarySchema.SEARCH_INDEX_VERSION, settings.searchIndexVersion)
    }
}
