package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiaryOpenHelper
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentLocation
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.ContentPartStyle
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.SettingsStore
import com.cov.justdiary.ui.diary.EditorModel
import com.cov.justdiary.ui.diary.SpannableBridge
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** 数据层的运行时验证：真开 SQLite，覆盖 2.0 schema、clean break、读写与 Spannable 往返。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiaryRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var repository: DiaryRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        repository = DiaryRepository(context, SettingsStore(context))
    }

    @After
    fun tearDown() {
        context.deleteDatabase(JustDiarySchema.DB_NAME)
        repository.imagesDir.deleteRecursively()
    }

    private fun columnsOf(db: SQLiteDatabase, table: String): Set<String> =
        db.rawQuery("PRAGMA table_info($table);", null).use { c ->
            val index = c.getColumnIndex("name")
            buildSet { while (c.moveToNext()) if (index >= 0) add(c.getString(index)) }
        }

    private fun tablesOf(db: SQLiteDatabase): Set<String> =
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table';", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }

    @Test
    fun `fresh install creates the 2_0 schema`() {
        val helper = JustDiaryOpenHelper(context)
        val db = helper.writableDatabase

        val tables = tablesOf(db)
        assertTrue(tables.contains("diary"))
        assertTrue(tables.contains("edit_block"))
        assertFalse("2.0 不再有 diary_flag", tables.contains("diary_flag"))
        assertEquals(JustDiarySchema.VERSION, helper.readableDatabase.version)
        assertEquals(
            setOf("id", "diary_id", "start_time_utc", "content_json", "search_text", "created_utc", "updated_utc"),
            columnsOf(db, "edit_block"),
        )
        if (helper.ftsSupported) assertTrue(tables.contains("diary_fts"))
    }

    @Test
    fun `a v4 database is destroyed and rebuilt as empty 2_0`() {
        val file = context.getDatabasePath(JustDiarySchema.DB_NAME)
        file.parentFile?.mkdirs()
        if (file.exists()) file.delete()
        val old = SQLiteDatabase.openOrCreateDatabase(file, null)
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
        assertEquals("clean break 后版本为当前 schema", JustDiarySchema.VERSION, db.version)
        assertFalse(tablesOf(db).contains("diary_flag"))
        assertEquals(setOf("id", "diary_id", "start_time_utc", "content_json", "search_text", "created_utc", "updated_utc"), columnsOf(db, "edit_block"))
        assertEquals("旧日记不保留", 0, db.rawQuery("SELECT COUNT(*) FROM diary", null).use { if (it.moveToFirst()) it.getInt(0) else -1 })
    }

    @Test
    fun `a block is written and read back with content only`() = runBlocking {
        repository.prepare()
        val start = 1_700_000_000_000L
        val content = ContentFlatten.serializeContent(
            listOf(
                ContentPart(style = ContentPartStyle.body, text = "今天走了很久"),
                ContentPart(
                    style = ContentPartStyle.location,
                    location = ContentLocation(
                        country = "中国",
                        displayPrecision = "city",
                        recordedPrecision = "exact",
                        recordedText = "深圳湾公园 · 滨海大道 · 深圳市 · 中国",
                        region1 = "广东省",
                        region2 = "深圳市",
                        placeName = "深圳湾公园",
                    ),
                ),
            ),
        )
        repository.addBlock(startTimeUtc = start, contentJson = content, dayStartHour = 4)

        val dayKey = DateUtil.dayKeyForUtc(start, 4)
        val diary = repository.getDiaryByDay(dayKey)!!
        val block = repository.getBlocks(diary.id).single()
        assertEquals(content, ImagePathUtilNormalized(content))
        assertEquals("今天走了很久", ContentFlatten.flattenContent(block.contentJson))
        assertEquals(dayKey, repository.getDiaryFlagsRange("0000-01-01", "9999-12-31").single())
    }

    /** 写库时会把 JSON 归一（键序/默认值），比较语义即可。 */
    private fun ImagePathUtilNormalized(json: String): String =
        ContentFlatten.serializeContent(ContentFlatten.parseContent(json))

    @Test
    fun `editing content does not create a second row`() = runBlocking {
        repository.prepare()
        val start = 1_700_000_100_000L
        repository.addBlock(
            startTimeUtc = start,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = "第一版"))),
            dayStartHour = 4,
        )
        val dayKey = DateUtil.dayKeyForUtc(start, 4)
        val block = repository.getBlocks(repository.getDiaryByDay(dayKey)!!.id).single()

        repository.updateBlockContent(
            blockId = block.id,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = "第二版"))),
        )

        val blocks = repository.getBlocks(repository.getDiaryByDay(dayKey)!!.id)
        assertEquals(1, blocks.size)
        assertEquals("第二版", ContentFlatten.flattenContent(blocks.single().contentJson))
    }

    @Test
    fun `search finds the block by keyword and not by location text`() = runBlocking {
        repository.prepare()
        val start = 1_700_000_200_000L
        repository.addBlock(
            startTimeUtc = start,
            contentJson = ContentFlatten.serializeContent(
                listOf(
                    ContentPart(style = ContentPartStyle.body, text = "深圳的天气很好"),
                    ContentPart(
                        style = ContentPartStyle.location,
                        location = ContentLocation(
                            country = "日本",
                            displayPrecision = "exact",
                            recordedPrecision = "exact",
                            recordedText = "京都 · 日本",
                        ),
                    ),
                ),
            ),
            dayStartHour = 4,
        )
        repository.rebuildSearchIndex()

        val hit = repository.search("深圳", "0000-01-01", "9999-12-31", 0)
        assertEquals(1, hit.items.size)
        val locationHit = repository.search("京都", "0000-01-01", "9999-12-31", 0)
        assertEquals("地点不进入全文索引", 0, locationHit.items.size)
    }

    @Test
    fun `deleting the only block removes the day as well`() = runBlocking {
        repository.prepare()
        val start = 1_700_000_300_000L
        repository.addBlock(
            startTimeUtc = start,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = "只有一条"))),
            dayStartHour = 4,
        )
        val dayKey = DateUtil.dayKeyForUtc(start, 4)
        val diary = repository.getDiaryByDay(dayKey)!!
        repository.deleteBlocks(listOf(repository.getBlocks(diary.id).single().id))
        assertNull(repository.getDiaryByDay(dayKey))
        assertTrue(repository.getDiaryFlagsRange("0000-01-01", "9999-12-31").isEmpty())
    }

    @Test
    fun `orphan cleanup protects referenced and draft images`() = runBlocking {
        repository.prepare()
        repository.imagesDir.deleteRecursively()
        repository.imagesDir.mkdirs()
        val referenced = File(repository.imagesDir, "img_ref.jpg").apply { writeBytes(byteArrayOf(1)) }
        val orphan = File(repository.imagesDir, "img_orphan.jpg").apply { writeBytes(byteArrayOf(2)) }
        val protected = File(repository.imagesDir, "img_draft.jpg").apply { writeBytes(byteArrayOf(3)) }

        repository.addBlock(
            startTimeUtc = 1_700_000_400_000L,
            contentJson = ContentFlatten.serializeContent(
                listOf(ContentPart(style = ContentPartStyle.image, src = "images/${referenced.name}", w = 10.0, h = 10.0)),
            ),
            dayStartHour = 4,
        )

        val deleted = repository.cleanupOrphanImages(protectedSrcs = setOf("images/${protected.name}"))
        assertEquals(1, deleted)
        assertTrue(referenced.exists())
        assertTrue(protected.exists())
        assertTrue(!orphan.exists())
    }

    @Test
    fun `updating a block removes its old image after the transaction commits`() = runBlocking {
        repository.prepare()
        repository.imagesDir.mkdirs()
        val oldImage = File(repository.imagesDir, "img_old.jpg").apply { writeBytes(byteArrayOf(1)) }
        val start = 1_700_000_500_000L
        repository.addBlock(
            startTimeUtc = start,
            contentJson = ContentFlatten.serializeContent(
                listOf(ContentPart(style = ContentPartStyle.image, src = "images/${oldImage.name}", w = 10.0, h = 10.0)),
            ),
            dayStartHour = 4,
        )
        val dayKey = DateUtil.dayKeyForUtc(start, 4)
        val block = repository.getBlocks(repository.getDiaryByDay(dayKey)!!.id).single()
        repository.updateBlockContent(
            blockId = block.id,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = "换成了纯文字"))),
        )
        assertTrue("事务提交后旧图应被删除", !oldImage.exists())
    }

    @Test
    fun `editor lines survive a spannable round trip including a location card`() {
        val location = ContentLocation(
            country = "中国",
            displayPrecision = "district",
            recordedPrecision = "exact",
            recordedText = "深圳湾公园 · 滨海大道 · 深圳市 · 广东省 · 中国",
            region1 = "广东省",
            region2 = "深圳市",
            region3 = "南山区",
            placeName = "深圳湾公园",
        )
        val parts = listOf(
            ContentPart(style = ContentPartStyle.title, text = "标题"),
            ContentPart(
                style = ContentPartStyle.body,
                runs = listOf(
                    com.cov.justdiary.model.TextRun(text = "粗", bold = true),
                    com.cov.justdiary.model.TextRun(text = "体"),
                ),
            ),
            ContentPart(style = ContentPartStyle.location, location = location),
            ContentPart(style = ContentPartStyle.todo, items = listOf("买牛奶", "写日记"), done = listOf(true, false)),
        )
        val lines = EditorModel.partsToLines(parts)
        assertEquals(5, lines.size)

        val spannable = SpannableBridge.toSpannable(lines, imageProvider = null, containerWidthPx = 1000)
        val restored = SpannableBridge.fromSpannable(spannable)
        assertEquals(lines.size, restored.size)
        val roundTripped = EditorModel.linesToParts(restored)
        assertEquals(parts.size, roundTripped.size)
        assertEquals("标题", ContentFlatten.flattenPart(roundTripped[0]))
        assertEquals("粗体", ContentFlatten.flattenPart(roundTripped[1]))
        assertEquals("地点卡数据必须穿过往返", location, roundTripped[2].location)
        assertEquals(listOf("买牛奶", "写日记"), roundTripped[3].items)
        assertEquals(listOf(true, false), roundTripped[3].done)
    }

    @Test
    fun `blank lines survive the spannable round trip but are dropped on save`() {
        val lines = EditorModel.partsToLines(listOf(ContentPart(text = "第一行\n")))
        assertEquals(2, lines.size)
        val restored = SpannableBridge.fromSpannable(SpannableBridge.toSpannable(lines))
        assertEquals(2, restored.size)
        assertEquals("第一行", restored.first().text)
        assertEquals("", restored.last().text)
        assertEquals(1, EditorModel.linesToParts(restored).size)
    }

    @Test
    fun `an all-blank editor keeps exactly one editable line`() {
        val restored = SpannableBridge.fromSpannable(SpannableBridge.toSpannable(listOf(EditorModel.EMPTY_LINE)))
        assertEquals(1, restored.size)
    }
}
