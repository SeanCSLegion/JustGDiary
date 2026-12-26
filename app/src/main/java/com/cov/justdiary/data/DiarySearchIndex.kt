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

    fun ensureSearchIndex(db: SQLiteDatabase) {
        if (searchIndexReady()) {
            if (ftsSupported() && isFtsTablePresent(db)) return
            if (!ftsSupported()) return
        }
        rebuildSearchIndex(db)
    }

    fun rebuildSearchIndex(db: SQLiteDatabase) {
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

        settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION
        Log.db.i("搜索索引重建完成：${blocks.size} 个片段，fts=${ftsSupported()}")
    }

    fun upsertFtsEntry(db: SQLiteDatabase, diaryId: Long, searchText: String) {
        db.execSQL(JustDiarySchema.FTS_DELETE_BY_DIARY, arrayOf(diaryId))
        if (searchText.isNotEmpty()) {
            db.execSQL(JustDiarySchema.FTS_INSERT, arrayOf<Any?>(diaryId, FtsSegment.segment(searchText)))
        }
    }
}
