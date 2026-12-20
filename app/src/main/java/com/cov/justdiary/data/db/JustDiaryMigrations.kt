package com.cov.justdiary.data.db

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.cov.justdiary.service.FtsSegment
import com.cov.justdiary.service.Log

/** 一次 2.x schema 的逐版本迁移步骤（入参的旧版本 → 旧版本 + 1）。 */
internal typealias JustDiaryMigrationStep = (SQLiteDatabase) -> Unit

/**
 * 2.x 的显式、逐版本、事务化数据库迁移。
 *
 * 1.x → 2.0 那一次 clean break 不在 [STEPS] 里：由 `JustDiaryOpenHelper.onUpgrade` 在
 * `oldVersion < [FIRST_2X_VERSION]` 时明确执行删除重建。从这里开始，任何 2.x 的
 * schema 升级都必须提供连续的 `version → version + 1` 步骤；缺一步就明确抛错并回滚，
 * 绝不能再拿"旧版本"当理由删除仍有效的 2.x 日记。
 */
internal object JustDiaryMigrations {

    const val FIRST_2X_VERSION: Int = 5

    /**
     * 从 5 到 6：补上按 `(diary_id, start_time_utc)` 的联合索引，覆盖片段按天有序读取；
     * 数据列与 content_json 格式不变，已有日记 / 图片引用 / 地点卡全部保留。
     * FTS 重建由 [migrate] 在所有步骤之后统一完成。
     */
    private val migrate5To6: JustDiaryMigrationStep = { db ->
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_block_diary_start " +
                "ON edit_block(diary_id, start_time_utc);",
        )
    }

    /** 当前必须连续的 2.x 迁移链。新增 schema 时在这里追加下一步。 */
    val STEPS: Map<Int, JustDiaryMigrationStep> = mapOf(
        5 to migrate5To6,
    )

    /**
     * 把 [oldVersion] 的 2.x 数据库迁移到 [newVersion]。
     *
     * 所有步骤放在同一个事务里：任何一步抛异常（或缺少下一步）都会整体回滚，不会留下
     * 半套 schema 或半截数据。迁移完成后重建 `diary_fts`；设备 SQLite 没有 FTS5 时
     * 保留 LIKE 降级（旧 FTS 表会在迁移中被清掉）。
     */
    fun migrate(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
        steps: Map<Int, JustDiaryMigrationStep> = STEPS,
    ) {
        if (newVersion <= oldVersion) return
        if (oldVersion < FIRST_2X_VERSION) {
            throw SQLiteException("1.x 数据库必须先走显式 clean break：oldVersion=$oldVersion")
        }
        db.beginTransaction()
        try {
            var version = oldVersion
            while (version < newVersion) {
                val step = steps[version]
                    ?: throw SQLiteException("缺少 2.x 数据库迁移步骤：$version → ${version + 1}")
                step(db)
                version += 1
            }
            rebuildFts(db)
            db.version = newVersion
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * 用 `diary.search_text` 全量重建 FTS（索引格式与 `DiaryRepository` 写入时同一套
     * [FtsSegment] 分词）。FTS5 不可用时清掉表并返回 false，由调用方设置 LIKE 降级标志。
     */
    fun rebuildFts(db: SQLiteDatabase): Boolean {
        db.execSQL("DROP TABLE IF EXISTS ${JustDiarySchema.TABLE_DIARY_FTS};")
        val created = try {
            db.execSQL(JustDiarySchema.CREATE_FTS)
            true
        } catch (error: Throwable) {
            Log.db.w("FTS5 不可用，迁移后搜索降级为 LIKE：${error.message}")
            false
        }
        if (!created) return false
        db.rawQuery(JustDiarySchema.FTS_SOURCE_ROWS, null).use { cursor ->
            while (cursor.moveToNext()) {
                val diaryId = cursor.getLong(0)
                val text = cursor.getString(1) ?: ""
                db.execSQL(JustDiarySchema.FTS_INSERT, arrayOf<Any?>(diaryId, FtsSegment.segment(text)))
            }
        }
        return true
    }
}
