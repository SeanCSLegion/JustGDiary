package com.cov.justdiary.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import com.cov.justdiary.service.Log

/**
 * 2.0 的库打开与升级。
 *
 * 1.5.8（`user_version = 4`）的库在 2.0 里**不做迁移**：地点列已经失去来源，
 * `diary_flag` 也被 `diary.day_key` 取代。打开旧库时直接 `DROP TABLE` 后按当前
 * schema 重建，并记录一条警告日志。这是唯一的一次性 clean break。
 *
 * 2.x 之后的版本只能走 [JustDiaryMigrations] 的逐版本、事务化迁移：保留日记、
 * 地点卡与图片引用，迁移失败整体回滚。没有任何迁移步骤时明确失败，而不是删除数据。
 *
 * 降级（2.0 库被 1.x 打开）直接抛 [SQLiteException]：旧版会按旧 schema 读写，
 * 静默继续只会写坏数据。
 */
class JustDiaryOpenHelper internal constructor(
    context: Context,
    private val targetVersion: Int = JustDiarySchema.VERSION,
    /** 测试可传会失败的步骤，验证整个迁移事务回滚；生产用完整的 [JustDiaryMigrations.STEPS]。 */
    private val migrationSteps: Map<Int, JustDiaryMigrationStep> = JustDiaryMigrations.STEPS,
) : SQLiteOpenHelper(
    context.applicationContext,
    JustDiarySchema.DB_NAME,
    null,
    targetVersion,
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
        createSchema(db)
        ensureFtsTable(db)
        Log.db.i("2.0 schema created at user_version=${JustDiarySchema.VERSION} (fts5=$ftsSupported)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion >= newVersion) return
        if (oldVersion < JustDiaryMigrations.FIRST_2X_VERSION) {
            // 1.x → 2.0 的既定 clean break：只允许在这里删表重建，旧数据不迁移。
            Log.db.w("2.0 clean break：1.x 旧库（user_version=$oldVersion）已清空并重建，旧日记不会保留")
            db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_DIARY_FTS};")
            db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_EDIT_BLOCK};")
            db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_DIARY};")
            db.execSQL("DROP TABLE IF EXISTS diary_flag;")
            createSchema(db)
            ensureFtsTable(db)
            Log.db.i("2.0 schema rebuilt at user_version=${JustDiarySchema.VERSION} (fts5=$ftsSupported)")
            return
        }
        // 2.x 内的升级：逐版本事务迁移，保留日记、地点卡与图片引用。
        Log.db.i("2.x schema migration $oldVersion → $newVersion")
        JustDiaryMigrations.migrate(db, oldVersion, newVersion, migrationSteps)
        ensureFtsTable(db)
        Log.db.i("2.x schema migrated to user_version=$newVersion (fts5=$ftsSupported)")
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException(
            "数据库版本 $oldVersion 高于当前应用支持的 $targetVersion；" +
                "不支持降级，请安装更高版本或恢复匹配的备份",
        )
    }

    override fun onOpen(db: SQLiteDatabase) {
        if (!db.isReadOnly) ensureFtsTable(db)
    }

    private fun createSchema(db: SQLiteDatabase) {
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
