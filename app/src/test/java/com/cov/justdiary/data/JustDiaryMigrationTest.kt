package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.cov.justdiary.data.db.JustDiaryOpenHelper
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.service.FtsSegment
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** 2.x 的逐版本事务迁移：保留数据 / 媒体引用 / FTS，失败整体回滚；1.x clean break 不回来。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JustDiaryMigrationTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val dbFile: File get() = context.getDatabasePath(JustDiarySchema.DB_NAME)

    private val contentJson =
        "{\"parts\":[{\"style\":\"body\",\"text\":\"深圳的天气很好\"}," +
            "{\"style\":\"location\",\"location\":{\"country\":\"中国\",\"displayPrecision\":\"city\"," +
            "\"recordedPrecision\":\"exact\",\"recordedText\":\"深圳湾公园 · 深圳市 · 广东省 · 中国\"}}," +
            "{\"style\":\"image\",\"src\":\"images/photo.jpg\",\"w\":1200.0,\"h\":900.0}],\"v\":3}"

    @After
    fun tearDown() {
        context.deleteDatabase(JustDiarySchema.DB_NAME)
    }

    /** 按 v5 的原始 DDL 造库：没有 v6 的联合索引，user_version 仍是 5。 */
    private fun createV5Database() {
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        dbFile.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        db.execSQL(JustDiarySchema.CREATE_DIARY)
        db.execSQL(JustDiarySchema.CREATE_EDIT_BLOCK)
        JustDiarySchema.CREATE_INDICES
            .filterNot { it.contains("idx_block_diary_start") }
            .forEach(db::execSQL)
        val ftsCreated = runCatching { db.execSQL(JustDiarySchema.CREATE_FTS) }.isSuccess
        db.execSQL(
            "INSERT INTO diary(id, day_key, summary, search_text, created_utc, updated_utc) " +
                "VALUES(1, '2026-12-01', '深圳的天气很好', '深圳的天气很好', 1000, 1000);",
        )
        db.execSQL(
            "INSERT INTO edit_block(id, diary_id, start_time_utc, content_json, search_text, created_utc, updated_utc) " +
                "VALUES(7, 1, 2000, ?, '深圳的天气很好', 1000, 1000);",
            arrayOf(contentJson),
        )
        if (ftsCreated) {
            // 故意放一条过期索引，迁移后必须由 diary.search_text 全量重建。
            db.execSQL("INSERT INTO diary_fts(diary_id, text) VALUES(1, 'stale only');")
        }
        db.version = 5
        db.close()
    }

    private fun columnNames(db: SQLiteDatabase, table: String): Set<String> =
        db.rawQuery("PRAGMA table_info($table);", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(1)) }
        }

    private fun objects(db: SQLiteDatabase): Set<String> =
        db.rawQuery("SELECT name FROM sqlite_master WHERE type IN ('table','index');", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }

    @Test
    fun `v5 to v6 preserves diary location image references and rebuilds FTS`() {
        createV5Database()
        val helper = JustDiaryOpenHelper(context)
        val db = helper.writableDatabase

        assertEquals(JustDiarySchema.VERSION, db.version)
        assertTrue(objects(db).contains("idx_block_diary_start"))
        db.rawQuery("SELECT day_key, summary, search_text FROM diary WHERE id = 1", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("2026-12-01", c.getString(0))
            assertEquals("深圳的天气很好", c.getString(1))
            assertEquals("深圳的天气很好", c.getString(2))
        }
        db.rawQuery("SELECT content_json FROM edit_block WHERE id = 7", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(contentJson, c.getString(0))
            assertTrue("图片引用仍在", c.getString(0).contains("images/photo.jpg"))
            assertTrue("地点卡仍在", c.getString(0).contains("\"style\":\"location\""))
        }
        assertEquals(1, db.rawQuery("SELECT COUNT(*) FROM diary", null).use { it.moveToFirst(); it.getInt(0) })
        assertEquals(1, db.rawQuery("SELECT COUNT(*) FROM edit_block", null).use { it.moveToFirst(); it.getInt(0) })

        // Robolectric 自带 SQLite 未编入 FTS5 时走 LIKE 降级；有 FTS5 的 Android 设备上
        // 这一段会验证过期索引被清掉、按 FtsSegment 重建后能命中。
        if (helper.ftsSupported) {
            // 旧索引被清掉，且按 FtsSegment 的分词重建后能命中。
            val stale = db.rawQuery(
                "SELECT diary_id FROM diary_fts WHERE diary_fts MATCH 'stale'", null,
            ).use { it.moveToFirst() }
            assertFalse("过期的 FTS 行必须被重建掉", stale)
            val phrase = "\"${FtsSegment.segment("深圳")}\""
            val hit = db.rawQuery(
                "SELECT diary_id FROM diary_fts WHERE diary_fts MATCH ?", arrayOf(phrase),
            ).use { if (it.moveToFirst()) it.getLong(0) else -1L }
            assertEquals(1L, hit)
        }
        helper.close()
    }

    @Test
    fun `a missing migration step rolls back the earlier step and leaves v5 data untouched`() {
        createV5Database()
        val failing = JustDiaryOpenHelper(context, targetVersion = JustDiarySchema.VERSION + 1)
        try {
            failing.writableDatabase
            fail("缺少下一版本迁移步骤时必须明确失败")
        } catch (expected: SQLiteException) {
            assertTrue(expected.message.orEmpty().contains("缺少"))
        }
        failing.close()

        val raw = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        assertEquals("失败后 user_version 仍是 5", 5, raw.version)
        assertFalse("已执行的 v6 索引也必须回滚", objects(raw).contains("idx_block_diary_start"))
        assertEquals(
            1,
            raw.rawQuery("SELECT COUNT(*) FROM diary", null).use { it.moveToFirst(); it.getInt(0) },
        )
        raw.rawQuery("SELECT content_json FROM edit_block WHERE id = 7", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(contentJson, c.getString(0))
        }
        raw.close()
    }

    @Test
    fun `a failure inside a migration step rolls back its partial schema change`() {
        createV5Database()
        val failing = JustDiaryOpenHelper(
            context = context,
            targetVersion = JustDiarySchema.VERSION,
            migrationSteps = mapOf(
                5 to { db ->
                    db.execSQL("ALTER TABLE diary ADD COLUMN half_migrated TEXT")
                    db.execSQL("CREATE TABLE half_migrated_table (id INTEGER);")
                    throw SQLiteException("simulated migration failure")
                },
            ),
        )
        try {
            failing.writableDatabase
            fail("步骤中途抛异常时必须失败")
        } catch (expected: SQLiteException) {
            assertTrue(expected.message.orEmpty().contains("simulated migration failure"))
        }
        failing.close()

        val raw = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        assertEquals(5, raw.version)
        assertFalse(columnNames(raw, "diary").contains("half_migrated"))
        assertFalse(objects(raw).contains("half_migrated_table"))
        assertEquals(contentJson, raw.rawQuery(
            "SELECT content_json FROM edit_block WHERE id = 7", null,
        ).use { it.moveToFirst(); it.getString(0) })
        raw.close()
    }

    @Test
    fun `the v4 one time clean break still discards 1x data after schema v6`() {
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        dbFile.parentFile?.mkdirs()
        val old = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        old.execSQL(
            "CREATE TABLE diary (id INTEGER PRIMARY KEY AUTOINCREMENT, day_key TEXT NOT NULL UNIQUE, " +
                "summary TEXT NOT NULL DEFAULT '', search_text TEXT NOT NULL DEFAULT '', " +
                "created_utc INTEGER NOT NULL, updated_utc INTEGER NOT NULL);",
        )
        old.execSQL(
            "CREATE TABLE edit_block (id INTEGER PRIMARY KEY AUTOINCREMENT, diary_id INTEGER NOT NULL, " +
                "start_time_utc INTEGER NOT NULL, loc_text TEXT NOT NULL DEFAULT '', " +
                "content_json TEXT NOT NULL DEFAULT '[]', created_utc INTEGER NOT NULL, updated_utc INTEGER NOT NULL);",
        )
        old.execSQL("CREATE TABLE diary_flag (day_key TEXT PRIMARY KEY);")
        old.execSQL("INSERT INTO diary(day_key, created_utc, updated_utc) VALUES('2020-01-01', 1, 1);")
        old.version = 4
        old.close()

        val helper = JustDiaryOpenHelper(context)
        val db = helper.writableDatabase
        assertEquals(JustDiarySchema.VERSION, db.version)
        assertFalse(objects(db).contains("diary_flag"))
        assertEquals(0, db.rawQuery("SELECT COUNT(*) FROM diary", null).use { it.moveToFirst(); it.getInt(0) })
        helper.close()
    }
}
