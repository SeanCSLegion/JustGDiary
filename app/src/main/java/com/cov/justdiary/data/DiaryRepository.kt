package com.cov.justdiary.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiaryOpenHelper
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.model.DiaryRecord
import com.cov.justdiary.model.EditBlock
import com.cov.justdiary.model.ImagePathUtil
import com.cov.justdiary.model.SearchPageResult
import com.cov.justdiary.model.SearchResultItem
import com.cov.justdiary.service.FtsSegment
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.SearchUtil
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext

/**
 * 日记数据访问层（2.0）。
 *
 * 与 1.5.8 的差异：
 * - 地点不再有列，所有读写只碰 `content_json`；
 * - 没有 `diary_flag`（日历直接查 `diary.day_key`）；
 * - 没有旧日界迁移、内容格式迁移、地区回填；
 * - 备份只接受 2.0 schema。
 *
 * 并发模型不变：单线程 IO 调度器 + 写锁，事务用 `BEGIN IMMEDIATE`。
 */
class DiaryRepository(
    context: Context,
    private val settings: SettingsStore,
) {

    private val appContext: Context = context.applicationContext
    private val helper = JustDiaryOpenHelper(appContext)
    private val singleThread: CoroutineContext = Dispatchers.IO.limitedParallelism(1)
    private val writeMutex = Mutex()

    val imagesDir: File get() = File(appContext.filesDir, ImagePathUtil.IMAGE_DIR_NAME)

    /** FTS5 是否可用；不可用时搜索自动退化为 LIKE。 */
    val ftsSupported: Boolean get() = helper.ftsSupported

    // ------------------------------------------------------------------ 生命周期

    /** 打开库、确保 FTS 与搜索索引。 */
    suspend fun prepare() {
        writeMutex.withLock {
            withContext(singleThread) {
                val db = helper.writableDatabase
                imagesDir.mkdirs()
                rebuildIndexIfNeeded(db)
            }
        }
    }

    fun searchIndexReady(): Boolean = !settings.load().needsSearchIndexRebuild

    private fun rebuildIndexIfNeeded(db: SQLiteDatabase) {
        if (searchIndexReady()) {
            if (ftsSupported && helper.isFtsTablePresent(db)) return
            if (!ftsSupported) return
        }
        rebuildSearchIndex(db)
    }

    suspend fun ensureSearchIndex() {
        writeMutex.withLock {
            withContext(singleThread) { rebuildIndexIfNeeded(helper.writableDatabase) }
        }
    }

    // ------------------------------------------------------------------ 读

    suspend fun getDiaryByDay(dayKey: String): DiaryRecord? = withContext(singleThread) {
        helper.writableDatabase.rawQuery(JustDiarySchema.SELECT_DIARY_BY_DAY, arrayOf(dayKey)).use { c ->
            if (c.moveToFirst()) diaryFrom(c) else null
        }
    }

    /** 日历上的"有日记"标记。 */
    suspend fun getDiaryFlagsRange(fromKey: String, toKey: String): List<String> =
        withContext(singleThread) {
            helper.writableDatabase
                .rawQuery(JustDiarySchema.SELECT_DIARY_FLAGS_RANGE, arrayOf(fromKey, toKey)).use { c ->
                    buildList { while (c.moveToNext()) add(c.getString(0)) }
                }
        }

    suspend fun getBlocks(diaryId: Long): List<EditBlock> = withContext(singleThread) {
        helper.writableDatabase
            .rawQuery(JustDiarySchema.SELECT_BLOCKS_BY_DIARY, arrayOf(diaryId.toString())).use { c ->
                buildList { while (c.moveToNext()) add(blockFrom(c)) }
            }
    }

    /** 足迹统计的轻量行：`day_key` + 片段开始时刻 + `content_json`。 */
    suspend fun statsRows(): List<StatsBlockRow> = withContext(singleThread) {
        helper.writableDatabase.rawQuery(JustDiarySchema.STATS_ROWS, null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StatsBlockRow(
                            dayKey = c.getString(c.getColumnIndexOrThrow("day_key")) ?: "",
                            startTimeUtc = c.getLong(c.getColumnIndexOrThrow("start_time_utc")),
                            contentJson = c.getString(c.getColumnIndexOrThrow("content_json")) ?: "[]",
                        ),
                    )
                }
            }
        }
    }

    suspend fun countDiaries(): Int = withContext(singleThread) { count(JustDiarySchema.COUNT_DIARIES) }

    suspend fun countBlocks(): Int = withContext(singleThread) { count(JustDiarySchema.COUNT_BLOCKS) }

    private fun count(sql: String): Int =
        helper.writableDatabase.rawQuery(sql, null).use { c -> if (c.moveToFirst()) c.getLong(0).toInt() else 0 }

    // ------------------------------------------------------------------ 写

    /** 新建片段：必要时建"这一天"，写入内容并重算当天的检索文本。 */
    suspend fun addBlock(
        startTimeUtc: Long,
        contentJson: String,
        dayStartHour: Int,
    ): Long = write { db ->
        val dayKey = DateUtil.dayKeyForUtc(startTimeUtc, dayStartHour)
        db.execSQL(JustDiarySchema.INSERT_DIARY_IF_ABSENT, arrayOf<Any?>(dayKey, startTimeUtc, startTimeUtc))
        val diaryId = diaryIdOf(db, dayKey)
        val blockId = insertBlock(db, diaryId, startTimeUtc, contentJson)
        touchDiary(db, diaryId, startTimeUtc)
        blockId
    }

    /** 往已有日记追加片段（"继续写"）。 */
    suspend fun addBlockToDiary(
        diaryId: Long,
        startTimeUtc: Long,
        contentJson: String,
    ): Long = write { db ->
        val blockId = insertBlock(db, diaryId, startTimeUtc, contentJson)
        touchDiary(db, diaryId, startTimeUtc)
        blockId
    }

    /** 保存片段内容；图片路径与内容格式在此归一。 */
    suspend fun updateBlockContent(blockId: Long, contentJson: String) {
        write<List<String>>(
            block = { db ->
                val (oldJson, diaryId) = db.rawQuery(
                    JustDiarySchema.SELECT_BLOCK_JSON_AND_DIARY,
                    arrayOf(blockId.toString()),
                ).use { c ->
                    if (c.moveToFirst()) (c.getString(0) ?: "[]") to c.getLong(1) else "[]" to 0L
                }

                val now = System.currentTimeMillis()
                val newJson = ImagePathUtil.normalizeContent(contentJson)
                val text = com.cov.justdiary.model.ContentFlatten.flattenContent(newJson)
                db.execSQL(
                    JustDiarySchema.UPDATE_BLOCK_CONTENT_ONLY,
                    arrayOf<Any?>(newJson, text, now, blockId),
                )
                if (diaryId > 0) touchDiary(db, diaryId, now)
                removedImageSrcsBetween(oldJson, newJson)
            },
            afterCommit = { db, removed -> deleteImagesIfUnreferenced(db, imagesDir, removed) },
        )
    }

    /** 批量删除片段；某天删到没有片段时，连 `diary` / FTS 行一起删。 */
    suspend fun deleteBlocks(ids: List<Long>) {
        if (ids.isEmpty()) return
        write<List<String>>(
            block = { db ->
                val placeholders = ids.joinToString(",") { "?" }
                val args = ids.map { it.toString() }.toTypedArray()

                val removedJsons = db.rawQuery(
                    JustDiarySchema.SELECT_BLOCK_JSON_BY_IDS_PREFIX + placeholders + ");",
                    args,
                ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0) ?: "[]") } }

                val diaryIds = db.rawQuery(
                    JustDiarySchema.SELECT_DIARY_IDS_BY_BLOCK_IDS_PREFIX + placeholders + ");",
                    args,
                ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

                db.execSQL(JustDiarySchema.DELETE_BLOCKS_PREFIX + placeholders + ");", args)

                for (diaryId in diaryIds) {
                    val remaining = db.rawQuery(
                        JustDiarySchema.COUNT_BLOCKS_OF_DIARY,
                        arrayOf(diaryId.toString()),
                    ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

                    if (remaining == 0L) {
                        db.execSQL(JustDiarySchema.DELETE_DIARY_BY_ID, arrayOf(diaryId))
                        if (ftsSupported) db.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf(diaryId))
                    } else {
                        touchDiary(db, diaryId, System.currentTimeMillis())
                    }
                }
                removedJsons.flatMap(ImagePathUtil::collectImageSrcs)
            },
            afterCommit = { db, removed -> deleteImagesIfUnreferenced(db, imagesDir, removed) },
        )
    }

    suspend fun deleteDiaryByDay(dayKey: String) {
        val diary = getDiaryByDay(dayKey) ?: return
        deleteBlocks(getBlocks(diary.id).map { it.id })
    }

    // ------------------------------------------------------------------ 索引重建

    suspend fun rebuildSearchIndex() {
        writeMutex.withLock {
            withContext(singleThread) { rebuildSearchIndex(helper.writableDatabase) }
        }
    }

    private fun rebuildSearchIndex(db: SQLiteDatabase) {
        val blocks = db.rawQuery(JustDiarySchema.SELECT_BLOCKS_FOR_INDEX, null).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "[]")) }
        }

        blocks.chunked(JustDiarySchema.REBUILD_CHUNK).forEach { chunk ->
            db.beginTransactionNonExclusive()
            try {
                for ((id, json) in chunk) {
                    val normalized = ImagePathUtil.normalizeContent(json)
                    val text = com.cov.justdiary.model.ContentFlatten.flattenContent(normalized)
                    db.execSQL(JustDiarySchema.UPDATE_BLOCK_INDEX_TEXT, arrayOf<Any?>(normalized, text, id))
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        db.execSQL(JustDiarySchema.RECOMPUTE_ALL_DIARY_TEXTS)

        if (ftsSupported) {
            db.execSQL(JustDiarySchema.FTS_DELETE_ALL)
            db.rawQuery(JustDiarySchema.FTS_SOURCE_ROWS, null).use { c ->
                while (c.moveToNext()) upsertFtsEntry(db, c.getLong(0), c.getString(1) ?: "")
            }
        }

        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION
        Log.db.i("搜索索引重建完成：${blocks.size} 个片段，fts=${ftsSupported}")
    }

    private fun upsertFtsEntry(db: SQLiteDatabase, diaryId: Long, searchText: String) {
        db.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf(diaryId))
        if (searchText.isNotEmpty()) {
            db.execSQL(JustDiarySchema.FTS_INSERT, arrayOf<Any?>(diaryId, FtsSegment.segment(searchText)))
        }
    }

    // ------------------------------------------------------------------ 搜索

    /** 全文搜索一页；2.0 不再有地点条件。 */
    suspend fun search(
        keyword: String,
        fromKey: String,
        toKey: String,
        offset: Int,
    ): SearchPageResult = withContext(singleThread) {
        val db = helper.writableDatabase
        val ftsEnabled = ftsSupported
        val sql = SearchSql.build(keyword, fromKey, toKey, offset, ftsEnabled)
        val terms = SearchUtil.terms(keyword)

        val total = db.rawQuery(SearchSql.countSql(sql.whereSql), sql.countArgs.toTypedArray())
            .use { c -> if (c.moveToFirst()) c.getLong(0).toInt() else 0 }

        var items = db.rawQuery(sql.listSql, sql.listArgs.toTypedArray()).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val id = c.getLong(c.getColumnIndexOrThrow("id"))
                    val dayKey = c.getString(c.getColumnIndexOrThrow("day_key")) ?: ""
                    val summary = c.getString(c.getColumnIndexOrThrow("summary")) ?: ""
                    val updatedUtc = c.getLong(c.getColumnIndexOrThrow("updated_utc"))
                    var snippet = c.getString(c.getColumnIndexOrThrow("snip")) ?: ""

                    if (snippet.isNotEmpty()) snippet = FtsSegment.desegment(snippet)
                    if (snippet.isEmpty() && terms.isNotEmpty()) {
                        snippet = SearchUtil.buildFallbackSnippet(summary, keyword)
                    }
                    add(SearchResultItem(id, dayKey, summary, snippet, updatedUtc))
                }
            }
        }

        val hasMore = items.size > JustDiarySchema.SEARCH_LIMIT
        if (hasMore) items = items.take(JustDiarySchema.SEARCH_LIMIT)
        SearchPageResult(items, hasMore, total)
    }

    // ------------------------------------------------------------------ 图片文件

    suspend fun cleanupOrphanImages(protectedSrcs: Set<String> = emptySet()): Int =
        withContext(singleThread) {
            cleanupOrphanImageFiles(helper.writableDatabase, imagesDir, protectedSrcs)
        }

    fun resolveImagePath(src: String): File = imageFileOf(imagesDir, src)

    /** 写入 `content_json` 时统一走这里，保证图片路径与格式归一。 */
    fun normalizeContent(raw: String): String = ImagePathUtil.normalizeContent(raw)

    // ------------------------------------------------------------------ 备份支持

    suspend fun snapshotDatabaseTo(target: File) = withContext(singleThread) {
        target.parentFile?.mkdirs()
        if (target.exists() && !target.delete()) {
            throw BackupException.Database("无法删除旧的快照文件：${target.absolutePath}")
        }
        helper.writableDatabase.execSQL(JustDiarySchema.vacuumInto(target.absolutePath))
    }

    suspend fun rawBlocksForBackup(): List<Pair<Long, String>> = withContext(singleThread) {
        helper.writableDatabase.rawQuery(JustDiarySchema.SELECT_BLOCKS_FOR_INDEX, null).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "[]")) }
        }
    }

    /**
     * 把 2.0 备份库整天合并进主库。粒度是**整天**：跳过或整天替换。
     */
    suspend fun mergeBackupDatabase(
        backupDbPath: String,
        mode: ImportMode,
        copyImage: (String) -> String,
    ): BackupStats {
        val stats = writeMutex.withLock {
            withContext(singleThread) {
                val mainDb = helper.writableDatabase
                val backupDb = SQLiteDatabase.openDatabase(backupDbPath, null, SQLiteDatabase.OPEN_READONLY)
                try {
                    requireBackupSchema(backupDb)
                    validateBackupImageSources(backupDb)

                    var importedDays = 0
                    var skippedDays = 0
                    var overwrittenDays = 0
                    var importedBlocks = 0
                    val removedImageSrcs = mutableListOf<String>()

                    mainDb.beginTransactionNonExclusive()
                    try {
                        backupDb.rawQuery(JustDiarySchema.SELECT_BACKUP_DIARIES, null).use { diaryCursor ->
                            while (diaryCursor.moveToNext()) {
                                val dayKey = diaryCursor.stringOrNull("day_key") ?: ""
                                val existingId = mainDb.rawQuery(
                                    JustDiarySchema.SELECT_DIARY_ID_BY_DAY_FOR_MERGE,
                                    arrayOf(dayKey),
                                ).use { c -> if (c.moveToFirst()) c.getLong(0) else null }

                                if (mode == ImportMode.SKIP && existingId != null) {
                                    skippedDays += 1
                                    continue
                                }

                                val backupCreated = diaryCursor.longOrNull("created_utc")
                                val backupUpdated = diaryCursor.longOrNull("updated_utc")
                                val blocks = readBackupBlocks(backupDb, diaryCursor.longOrNull("id") ?: 0L)

                                if (existingId != null) {
                                    removedImageSrcs += imageSrcsOfDiary(mainDb, existingId)
                                    mainDb.execSQL(JustDiarySchema.DELETE_BLOCKS_OF_DIARY, arrayOf<Any?>(existingId))
                                    mainDb.execSQL(JustDiarySchema.DELETE_DIARY_BY_ID, arrayOf<Any?>(existingId))
                                    if (ftsSupported) {
                                        mainDb.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf<Any?>(existingId))
                                    }
                                    overwrittenDays += 1
                                } else {
                                    importedDays += 1
                                }

                                val now = System.currentTimeMillis()
                                mainDb.execSQL(
                                    JustDiarySchema.INSERT_DIARY,
                                    arrayOf<Any?>(dayKey, backupCreated ?: now, backupUpdated ?: now),
                                )
                                val newDiaryId = lastInsertRowId(mainDb)

                                val dayText = StringBuilder()
                                for (block in blocks) {
                                    val normalized = ImagePathUtil.normalizeContent(block.contentJson)
                                    val rewritten = com.cov.justdiary.model.ContentFlatten.parseContent(normalized).map { part ->
                                        part.src?.let { part.copy(src = copyImage(it)) } ?: part
                                    }
                                    val newJson = com.cov.justdiary.model.ContentFlatten.serializeContent(rewritten)
                                    val text = com.cov.justdiary.model.ContentFlatten.flattenContent(newJson)
                                    mainDb.execSQL(
                                        JustDiarySchema.INSERT_BLOCK,
                                        arrayOf<Any?>(
                                            newDiaryId,
                                            block.startTimeUtc,
                                            newJson,
                                            text,
                                            block.createdUtc,
                                            block.updatedUtc,
                                        ),
                                    )
                                    importedBlocks += 1
                                    dayText.append(text).append(' ')
                                }

                                val trimmed = dayText.toString().trim()
                                if (trimmed.isNotEmpty()) {
                                    mainDb.execSQL(
                                        JustDiarySchema.UPDATE_DIARY_TEXTS,
                                        arrayOf<Any?>(trimmed.take(40), trimmed, newDiaryId),
                                    )
                                }
                                if (ftsSupported) {
                                    mainDb.rawQuery(
                                        JustDiarySchema.SELECT_DIARY_SUMMARY_FOR_FTS,
                                        arrayOf(newDiaryId.toString()),
                                    ).use { c ->
                                        if (c.moveToFirst()) upsertFtsEntry(mainDb, c.getLong(0), c.getString(1) ?: "")
                                    }
                                }
                            }
                        }

                        rebuildSearchIndex(mainDb)
                        mainDb.setTransactionSuccessful()
                    } finally {
                        mainDb.endTransaction()
                    }

                    deleteImagesIfUnreferenced(mainDb, imagesDir, removedImageSrcs)

                    BackupStats(
                        importedDays = importedDays,
                        skippedDays = skippedDays,
                        overwrittenDays = overwrittenDays,
                        importedBlocks = importedBlocks,
                    )
                } finally {
                    backupDb.close()
                }
            }
        }
        return stats
    }

    private fun lastInsertRowId(db: SQLiteDatabase): Long =
        db.rawQuery("SELECT last_insert_rowid();", null).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    // ------------------------------------------------------------------ 内部工具

    private fun diaryIdOf(db: SQLiteDatabase, dayKey: String): Long =
        db.rawQuery(JustDiarySchema.SELECT_DIARY_ID_BY_DAY, arrayOf(dayKey)).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        }

    private fun insertBlock(
        db: SQLiteDatabase,
        diaryId: Long,
        startTimeUtc: Long,
        contentJson: String,
    ): Long {
        val normalized = ImagePathUtil.normalizeContent(contentJson)
        db.execSQL(
            JustDiarySchema.INSERT_BLOCK,
            arrayOf<Any?>(
                diaryId,
                startTimeUtc,
                normalized,
                com.cov.justdiary.model.ContentFlatten.flattenContent(normalized),
                startTimeUtc,
                startTimeUtc,
            ),
        )
        return db.rawQuery("SELECT last_insert_rowid();", null).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        }
    }

    /** 重算某一天的 `summary` / `search_text` 并刷新 FTS 行。 */
    private fun touchDiary(db: SQLiteDatabase, diaryId: Long, updatedUtc: Long) {
        db.execSQL(JustDiarySchema.TOUCH_DIARY, arrayOf(diaryId, diaryId, updatedUtc, diaryId))
        if (ftsSupported) {
            db.rawQuery(JustDiarySchema.SELECT_DIARY_SUMMARY_FOR_FTS, arrayOf(diaryId.toString())).use { c ->
                if (c.moveToFirst()) upsertFtsEntry(db, c.getLong(0), c.getString(1) ?: "")
            }
        }
    }

    /**
     * 串行化写路径 + 单个事务。[afterCommit] 在事务提交后执行（删除图片文件等
     * 不能回滚的副作用）。
     */
    private suspend fun <T> write(
        afterCommit: (SQLiteDatabase, T) -> Unit = { _, _ -> },
        block: (SQLiteDatabase) -> T,
    ): T {
        val result = writeMutex.withLock {
            withContext(singleThread) {
                val db = helper.writableDatabase
                db.beginTransactionNonExclusive()
                val value = try {
                    block(db).also { db.setTransactionSuccessful() }
                } finally {
                    db.endTransaction()
                }
                afterCommit(db, value)
                value
            }
        }
        return result
    }

    private fun diaryFrom(c: Cursor): DiaryRecord = DiaryRecord(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        dayKey = c.getString(c.getColumnIndexOrThrow("day_key")) ?: "",
        summary = c.getString(c.getColumnIndexOrThrow("summary")) ?: "",
        searchText = c.getString(c.getColumnIndexOrThrow("search_text")) ?: "",
        createdUtc = c.getLong(c.getColumnIndexOrThrow("created_utc")),
        updatedUtc = c.getLong(c.getColumnIndexOrThrow("updated_utc")),
    )

    private fun blockFrom(c: Cursor): EditBlock = EditBlock(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        diaryId = c.getLong(c.getColumnIndexOrThrow("diary_id")),
        startTimeUtc = c.getLong(c.getColumnIndexOrThrow("start_time_utc")),
        contentJson = c.getString(c.getColumnIndexOrThrow("content_json")) ?: "[]",
        searchText = c.getString(c.getColumnIndexOrThrow("search_text")) ?: "",
        createdUtc = c.getLong(c.getColumnIndexOrThrow("created_utc")),
        updatedUtc = c.getLong(c.getColumnIndexOrThrow("updated_utc")),
    )
}
