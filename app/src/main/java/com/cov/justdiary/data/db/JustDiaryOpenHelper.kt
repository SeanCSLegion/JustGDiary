package com.cov.justdiary.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import com.cov.justdiary.service.Log

/**
 * 2.0 的库打开与破坏式升级。
 *
 * 1.5.8（`user_version = 4`）的库在 2.0 里**不做迁移**：地点列已经失去来源，
 * `diary_flag` 也被 `diary.day_key` 取代。打开旧库时直接 `DROP TABLE` 后按 2.0
 * schema 重建，并记录一条警告日志。正常情况下用户会先卸载 1.x；保留这条路径是为了
 * 避免开发机 / 覆盖安装时崩溃。
 *
 * 降级（2.0 库被 1.x 打开）直接抛 [SQLiteException]：旧版会按旧 schema 读写，
 * 静默继续只会写坏数据。
 */
class JustDiaryOpenHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    JustDiarySchema.DB_NAME,
    null,
    JustDiarySchema.VERSION,
) {

    @Volatile
    var ftsSupported: Boolean = false
        private set

    init {
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(false)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createV5(db)
        ensureFtsTable(db)
        Log.db.i("2.0 schema created at user_version=${JustDiarySchema.VERSION} (fts5=$ftsSupported)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion >= JustDiarySchema.VERSION) return
        Log.db.w("2.0 clean break：旧库（user_version=$oldVersion）已清空并重建，旧日记不会保留")
        db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_DIARY_FTS};")
        db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_EDIT_BLOCK};")
        db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_DIARY};")
        db.execSQL("DROP TABLE IF EXISTS diary_flag;")
        createV5(db)
        ensureFtsTable(db)
        Log.db.i("2.0 schema rebuilt at user_version=${JustDiarySchema.VERSION} (fts5=$ftsSupported)")
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException(
            "数据库版本 $oldVersion 高于当前应用支持的 ${JustDiarySchema.VERSION}；" +
                "2.0 不兼容 1.x，请安装 2.0 或清除应用数据",
        )
    }

    override fun onOpen(db: SQLiteDatabase) {
        if (!db.isReadOnly) ensureFtsTable(db)
    }

    private fun createV5(db: SQLiteDatabase) {
        db.execSQL(JustDiarySchema.CREATE_DIARY)
        db.execSQL(JustDiarySchema.CREATE_EDIT_BLOCK)
        JustDiarySchema.CREATE_INDICES.forEach(db::execSQL)
    }

    /**
     * 确保 FTS5 虚拟表存在。建表失败（该设备 SQLite 未编入 FTS5）时把 [ftsSupported]
     * 置 false，搜索退化为 LIKE。
     */
    private fun ensureFtsTable(db: SQLiteDatabase) {
        ftsSupported = try {
            db.execSQL(JustDiarySchema.CREATE_FTS)
            true
        } catch (error: Throwable) {
            Log.db.w("FTS5 不可用，搜索将退化为 LIKE：${error.message}")
            false
        }
    }

    fun isFtsTablePresent(db: SQLiteDatabase): Boolean =
        db.rawQuery(JustDiarySchema.FTS_TABLE_EXISTS, null).use { it.moveToFirst() }
}
