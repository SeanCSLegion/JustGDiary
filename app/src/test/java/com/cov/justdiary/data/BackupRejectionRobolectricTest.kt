package com.cov.justdiary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.service.BackupService
import com.cov.justdiary.service.SettingsStore
import com.cov.justdiary.service.ZipArchive
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** 2.0 明确拒绝 1.x 备份：manifest 旧版本与旧 user_version 都不能半导入。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRejectionRobolectricTest {

    private lateinit var context: Context
    private lateinit var settings: SettingsStore
    private lateinit var repository: DiaryRepository
    private lateinit var backupService: BackupService
    private val json = Json { ignoreUnknownKeys = true }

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
        context.cacheDir.listFiles()?.filter { it.name.endsWith(".jdiary") }?.forEach { it.delete() }
    }

    @Test
    fun `a format version 1 package is rejected with an explicit message`(): Unit = runBlocking {
        repository.prepare()
        writeDay("2026-03-01", "本机内容")
        val file = packageWith(
            manifest(version = 1),
            legacyDatabaseBytes(userVersion = 4),
        )
        try {
            backupService.importBackup(file, ImportMode.OVERWRITE)
            fail("1.x 备份必须被拒绝")
        } catch (error: BackupException.InvalidVersion) {
            assertTrue("要说明是 1.x 备份：${error.message}", error.message.orEmpty().contains("1.x"))
        } finally {
            file.delete()
        }
        assertNotNull("失败导入不应影响本机数据", repository.getDiaryByDay("2026-03-01"))
    }

    @Test
    fun `a version 2 manifest pointing at a v4 database is rejected before writing`(): Unit = runBlocking {
        repository.prepare()
        writeDay("2026-03-01", "本机内容")
        val file = packageWith(
            manifest(version = 2),
            legacyDatabaseBytes(userVersion = 4),
        )
        try {
            backupService.importBackup(file, ImportMode.SKIP)
            fail("旧数据库必须被拒绝")
        } catch (error: BackupException.InvalidVersion) {
            assertTrue("旧库版本应被指出：${error.message}", error.message.orEmpty().contains("4"))
        } finally {
            file.delete()
        }
        assertEquals("本机 3 月 1 日不能被改掉", "本机内容", firstSearchText("2026-03-01"))
        assertEquals("不能被半导入", 1, repository.getDiaryFlagsRange("0000-01-01", "9999-12-31").size)
    }

    private fun manifest(version: Int) = BackupManifest(
        formatVersion = version,
        appVersion = if (version == 1) "1.5.8" else "2.0.1",
        exportedAt = 0,
        includeSettings = false,
        diaryCount = 1,
        blockCount = 1,
        imageCount = 0,
        images = emptyList(),
        settingsJson = "",
    )

    private fun packageWith(manifest: BackupManifest, dbBytes: ByteArray): File {
        val file = File(context.cacheDir, "reject-${System.nanoTime()}.jdiary")
        ZipArchive.create(
            file,
            listOf(
                ZipArchive.Source.Bytes("manifest.json", json.encodeToString(manifest).toByteArray()),
                ZipArchive.Source.Bytes("db/just_diary.db", dbBytes),
            ),
        )
        return file
    }

    private fun legacyDatabaseBytes(userVersion: Int): ByteArray {
        val file = File(context.cacheDir, "legacy-${System.nanoTime()}.db")
        if (file.exists()) file.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        db.execSQL(
            "CREATE TABLE diary (id INTEGER PRIMARY KEY AUTOINCREMENT, day_key TEXT NOT NULL UNIQUE, " +
                "summary TEXT NOT NULL DEFAULT '', search_text TEXT NOT NULL DEFAULT '', " +
                "created_utc INTEGER NOT NULL, updated_utc INTEGER NOT NULL);",
        )
        db.execSQL(
            "CREATE TABLE edit_block (id INTEGER PRIMARY KEY AUTOINCREMENT, diary_id INTEGER NOT NULL, " +
                "start_time_utc INTEGER NOT NULL, loc_text TEXT NOT NULL DEFAULT '', latitude REAL NOT NULL DEFAULT 0, " +
                "longitude REAL NOT NULL DEFAULT 0, content_json TEXT NOT NULL DEFAULT '[]', " +
                "search_text TEXT NOT NULL DEFAULT '', loc_precision TEXT NOT NULL DEFAULT 'none', " +
                "loc_quality TEXT NOT NULL DEFAULT 'none', country TEXT NOT NULL DEFAULT '', " +
                "country_code TEXT NOT NULL DEFAULT '', region1 TEXT NOT NULL DEFAULT '', " +
                "region2 TEXT NOT NULL DEFAULT '', region3 TEXT NOT NULL DEFAULT '', " +
                "created_utc INTEGER NOT NULL, updated_utc INTEGER NOT NULL);",
        )
        db.execSQL("CREATE TABLE diary_flag (day_key TEXT PRIMARY KEY);")
        db.execSQL("INSERT INTO diary(day_key, created_utc, updated_utc) VALUES('2020-01-01', 1, 1);")
        db.version = userVersion
        db.close()
        val bytes = file.readBytes()
        file.delete()
        return bytes
    }

    private suspend fun writeDay(dayKey: String, text: String) {
        val startUtc = DateUtil.parseDayKey(dayKey)!!.atTime(12, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.addBlock(
            startTimeUtc = startUtc,
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = text))),
            dayStartHour = 4,
        )
    }

    private suspend fun firstSearchText(dayKey: String): String {
        val diary = repository.getDiaryByDay(dayKey) ?: return ""
        return repository.getBlocks(diary.id).firstOrNull()?.searchText.orEmpty()
    }
}
