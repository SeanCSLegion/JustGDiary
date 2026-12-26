package com.cov.justdiary.data

import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ImagePathUtil
import com.cov.justdiary.service.FtsSegment
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.SettingsStore

/**
 * 搜索索引的生命周期与字段重写。
 *
 * 从 [DiaryRepository] 拆出：数据库与事务由仓库传入，本类不打开或关闭数据库、
 * 不获取写锁；调度与互斥仍由仓库负责。
 */
internal class DiarySearchIndex(
    private val settings: SettingsStore,
    private val ftsSupported: () -> Boolean,
    private val isFtsTablePresent: (SQLiteDatabase) -> Boolean,
) {
    fun searchIndexReady(): Boolean = !settings.load().needsSearchIndexRebuild

    /**
     * 现有索引是否可直接复用：版本当前，且 FTS 可用时索引表存在。
     * 与 [ensureSearchIndex] 原来的早退判据一致；也用于 merge 的无数据变化全 SKIP 跳过。
     */
    internal fun isIndexUsable(db: SQLiteDatabase): Boolean =
        searchIndexReady() && (!ftsSupported() || isFtsTablePresent(db))

    fun ensureSearchIndex(db: SQLiteDatabase) {
        if (isIndexUsable(db)) return
        rebuildSearchIndex(db)
    }

    fun rebuildSearchIndex(db: SQLiteDatabase) {
        val blockCount = rebuildSearchIndexData(db)
        markSearchIndexReady(blockCount)
    }

    /**
     * 重建索引数据，但**不**写 `search_index_version`。
     *
     * 调用方必须等这批数据成功提交后再调 [markSearchIndexReady]（merge 路径尤其要等
     * `endTransaction()` 正常返回）；重建中途失败或事务回滚时版本不能前进。
     * 返回值只用于完成日志里的片段数。
     */
    internal fun rebuildSearchIndexData(db: SQLiteDatabase): Int {
        val blocks = db.rawQuery(JustDiarySchema.SELECT_BLOCKS_FOR_INDEX, null).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "[]")) }
        }

        blocks.chunked(JustDiarySchema.REBUILD_CHUNK).forEach { chunk ->
            db.beginTransactionNonExclusive()
            try {
                for ((id, json) in chunk) {
                    val normalized = ImagePathUtil.normalizeContent(json)
                    val text = ContentFlatten.flattenContent(normalized)
                    db.execSQL(JustDiarySchema.UPDATE_BLOCK_INDEX_TEXT, arrayOf<Any?>(normalized, text, id))
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        db.execSQL(JustDiarySchema.RECOMPUTE_ALL_DIARY_TEXTS)

        if (ftsSupported()) {
            db.execSQL(JustDiarySchema.FTS_DELETE_ALL)
            db.rawQuery(JustDiarySchema.FTS_SOURCE_ROWS, null).use { c ->
                while (c.moveToNext()) upsertFtsEntry(db, c.getLong(0), c.getString(1) ?: "")
            }
        }

        return blocks.size
    }

    /** 在 [rebuildSearchIndexData] 的数据已经成功提交之后，才把索引标记为就绪。 */
    internal fun markSearchIndexReady(blockCount: Int) {
        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION
        Log.db.i("搜索索引重建完成：$blockCount 个片段，fts=${ftsSupported()}")
    }

    fun upsertFtsEntry(db: SQLiteDatabase, diaryId: Long, searchText: String) {
        db.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf(diaryId))
        if (searchText.isNotEmpty()) {
            db.execSQL(JustDiarySchema.FTS_INSERT, arrayOf<Any?>(diaryId, FtsSegment.segment(searchText)))
        }
    }
}
