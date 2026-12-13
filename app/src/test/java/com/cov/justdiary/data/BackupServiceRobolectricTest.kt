package com.cov.justdiary.data

import android.content.Context
import com.cov.justdiary.data.db.JustDiarySchema
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.ContentFlatten
import com.cov.justdiary.model.ContentPart
import com.cov.justdiary.model.DateUtil
import com.cov.justdiary.model.LocPrecision
import com.cov.justdiary.model.LocQuality
import com.cov.justdiary.model.LocRegion
import com.cov.justdiary.service.BackupService
import com.cov.justdiary.service.SettingsStore
import com.cov.justdiary.service.ZipArchive
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/**
 * 备份包的**运行时**端到端验证（Robolectric）。
 *
 * `tools/verify_backup_interop.sh` 已经用 iOS 真实的 `ZipArchive.swift` 读 Android 写出的包，
 * 但它读的是**单测构造的样例包**；这里补的是"真的走一遍导出 → 真的走一遍导入"：
 *
 * 1. 导出的包结构（`manifest.json` / `db/just_diary.db` / `images/<name>`）与 manifest 字段；
 * 2. `manifest.settingsJson` 只含 10 个业务设置项（**不含** `search_index_version` /
 *    `content_format_version`，它们是数据版本而不是偏好，恢复备份不能重置）；
 * 3. 导入的 `SKIP` 模式：已存在的日期整天跳过，统计里 `skippedDays` 计上；
 * 4. 导入的 `OVERWRITE` 模式：已存在的日期被整天替换（内容与片段数都变）；
 * 5. 图片随包往返，且被引用的图片会出现在包里。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupServiceRobolectricTest {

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
    }

    // ------------------------------------------------------------------ 导出

    @Test
    fun `export writes the cross-end layout and a settings payload with the business keys only`(): Unit = runBlocking {
        repository.prepare()
        writeDay("2026-09-14", "今天去了海边")
        settings.save(
            settings.load().copy(
                dayStartHour = 5,
                themeMode = AppSettings.THEME_DARK,
                appLanguage = AppSettings.LANGUAGE_EN,
            ),
        )
        // 数据版本 key 不应出现在 settingsJson 里
        settings.searchIndexVersion = 7
        settings.contentFormatVersion = 99

        val file = backupService.exportBackup(includeSettings = true)
        assertTrue("导出的包应当存在", file.exists() && file.length() > 0)

        ZipArchive.open(file).use { zip ->
            assertTrue("manifest.json", zip.contains("manifest.json"))
            assertTrue("db/just_diary.db", zip.contains("db/just_diary.db"))

            val manifest = json.decodeFromString(
                BackupManifest.serializer(),
                String(zip.readBytes("manifest.json")!!),
            )
            assertEquals(BackupManifest.FORMAT_VERSION, manifest.formatVersion)
            assertEquals(1, manifest.diaryCount)
            assertEquals(1, manifest.blockCount)
            assertTrue(manifest.includeSettings)

            val settingsJson = json.parseToJsonElement(manifest.settingsJson)
            val keys = (settingsJson as kotlinx.serialization.json.JsonObject).keys
            assertEquals("settingsJson 只含 12 个业务设置项", 12, keys.size)
            assertFalse("search_index_version 不是偏好", keys.contains("search_index_version"))
            assertFalse("content_format_version 不是偏好", keys.contains("content_format_version"))
            assertTrue(keys.contains("day_start_hour"))
        }
        file.delete()
    }

    @Test
    fun `images referenced by a block are packed and restored`(): Unit = runBlocking {
        repository.prepare()
        repository.imagesDir.mkdirs()
        val imageFile = File(repository.imagesDir, "img_1700000000000.jpg")
        imageFile.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02, 0x03))

        val startUtc = 1_700_000_000_000L
        repository.addBlock(
            startTimeUtc = startUtc,
            locText = "",
            latitude = 0.0,
            longitude = 0.0,
            locPrecision = LocPrecision.none,
            region = LocRegion("", "", "", "", "", LocQuality.none),
            contentJson = ContentFlatten.serializeContent(
                listOf(
                    ContentPart(text = "配图"),
                    ContentPart(
                        style = com.cov.justdiary.model.ContentPartStyle.image,
                        src = "images/img_1700000000000.jpg",
                        w = 100.0,
                        h = 80.0,
                    ),
                ),
            ),
            dayStartHour = 4,
        )

        val file = backupService.exportBackup(includeSettings = false)
        ZipArchive.open(file).use { zip ->
            assertTrue(
                "被引用的图片必须在包里",
                zip.contains("images/img_1700000000000.jpg"),
            )
        }

        // 换一台"设备"：清空库与图片目录后导入
        val dayKey = DateUtil.dayKeyForUtc(startUtc, 4)
        repository.deleteDiaryByDay(dayKey)
        repository.imagesDir.deleteRecursively()

        val stats = backupService.importBackup(file, ImportMode.SKIP)
        assertEquals(1, stats.importedDays)
        assertEquals(1, stats.importedImages)

        // 导入侧会**改名落盘**（`imp_<stamp>_<n>.<ext>`）并重写 content_json 里的 src：
        // 直接覆盖同名文件会让"两个片段共用一张图"的备份互相踩到（iOS 侧踩过这个坑）。
        val imported = repository.imagesDir.listFiles().orEmpty()
        assertEquals("导入后应当恰好落盘一张图", 1, imported.size)
        val name = imported.first().name
        assertTrue("导入的图片按 imp_ 前缀改名：$name", name.startsWith("imp_"))
        assertTrue("扩展名保留", name.endsWith(".jpg"))
        assertArrayEquals(
            "图片内容必须逐字节一致",
            byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02, 0x03),
            imported.first().readBytes(),
        )
        val restoredBlock = repository.getBlocks(repository.getDiaryByDay(dayKey)!!.id).first()
        assertTrue(
            "content_json 里的 src 应当指向改名后的文件",
            restoredBlock.contentJson.contains("images/$name"),
        )
        file.delete()
    }

    // ------------------------------------------------------------------ 导入

    @Test
    fun `skip mode keeps the existing day and overwrite replaces it`(): Unit = runBlocking {
        // 先造一份"备份"：这一天只有一条片段
        repository.prepare()
        writeDay("2026-09-14", "备份里的内容")
        val packageFile = backupService.exportBackup(includeSettings = false)

        // 本机这一天已有别的内容
        repository.deleteDiaryByDay("2026-09-14")
        writeDay("2026-09-14", "本机的内容")
        val localBlockId = repository.getBlocks(repository.getDiaryByDay("2026-09-14")!!.id).first().id

        // SKIP：整天跳过
        val skipped = backupService.importBackup(packageFile, ImportMode.SKIP)
        assertEquals(0, skipped.importedDays)
        assertEquals(1, skipped.skippedDays)
        assertEquals(0, skipped.overwrittenDays)
        assertEquals("本机的内容", firstSearchText("2026-09-14"))
        assertNotNull("本机的片段没有被替换", repository.getBlocks(repository.getDiaryByDay("2026-09-14")!!.id).firstOrNull { it.id == localBlockId })

        // OVERWRITE：整天替换
        val overwritten = backupService.importBackup(packageFile, ImportMode.OVERWRITE)
        assertEquals(0, overwritten.importedDays)
        assertEquals(0, overwritten.skippedDays)
        assertEquals(1, overwritten.overwrittenDays)
        assertEquals("备份里的内容", firstSearchText("2026-09-14"))
        packageFile.delete()
    }

    @Test
    fun `import returns restored settings for the caller to apply`(): Unit = runBlocking {
        repository.prepare()
        writeDay("2026-09-14", "带设置导出")
        settings.save(
            settings.load().copy(dayStartHour = 6, themeMode = AppSettings.THEME_DARK),
        )
        val packageFile = backupService.exportBackup(includeSettings = true)

        // 恢复到默认设置，再导入
        settings.save(AppSettings())
        assertEquals(0, settings.load().dayStartHour)

        val stats = backupService.importBackup(packageFile, ImportMode.OVERWRITE)
        assertTrue("备份里带了设置，应当一并恢复", stats.settingsRestored)
        assertEquals("旧备份日界忽略，服务层返回零点规则", 0, stats.restoredSettings?.dayStartHour)
        assertEquals(AppSettings.THEME_DARK, stats.restoredSettings?.themeMode)
        // P0-3：服务层不直接写设置 —— 换日时刻需要先问用户，外观副作用由 ViewModel/Applier 执行。
        assertEquals("服务层不应直接改本机设置", 0, settings.load().dayStartHour)
        packageFile.delete()
    }

    @Test
    fun `a backup without settings does not touch the local settings`(): Unit = runBlocking {
        repository.prepare()
        writeDay("2026-09-14", "仅数据导出")
        settings.save(settings.load().copy(dayStartHour = 6))
        val packageFile = backupService.exportBackup(includeSettings = false)

        settings.save(AppSettings())

        val stats = backupService.importBackup(packageFile, ImportMode.OVERWRITE)
        assertFalse(stats.settingsRestored)
        assertEquals("没有带设置就不该改本地设置", 0, settings.load().dayStartHour)
        packageFile.delete()
    }

    // --------------------------------------------------- 生成器造出的测试包（tools/make_test_backup.py）

    /**
     * 用 `tools/make_test_backup.py` 造出的真实备份包走一遍导入。
     *
     * 这一条覆盖的是"手上有数据才能测到"的那些路径，也是**导入导出本身的回归**：
     * 包里的 88 天 / 143 片段含**编辑模式支持的全部段落样式**（title / heading / body /
     * quote / list / todo / image）、行内样式（bold / italic / strike / underline）、
     * 居中段落，以及 6 张真图。任何一处解码失败都会在这里露出来。
     *
     * 重新生成：`python3 tools/make_test_backup.py`，
     * 然后把产物复制到 `app/src/test/resources/testdata/`。
     */
    @Test
    fun `imports the generated showcase package with every style intact`(): Unit = runBlocking {
        repository.prepare()
        val pkg = File("src/test/resources/testdata/JustDiary_test.jdiary")
        assertTrue("测试包应当存在（先跑 tools/make_test_backup.py）", pkg.exists())

        val stats = backupService.importBackup(pkg, ImportMode.SKIP)
        assertTrue("应当导入多天，实际 ${stats.importedDays}", stats.importedDays >= 80)
        assertTrue("应当导入多个片段，实际 ${stats.importedBlocks}", stats.importedBlocks >= 140)
        assertEquals("6 张图都应当被复制进来", 6, stats.importedImages)

        // 段落样式：逐种确认解出来还在
        val styles = mutableSetOf<String>()
        val runFlags = mutableSetOf<String>()
        var centered = 0
        var imageRefs = 0
        var todoWithDone = 0

        // 足迹行 = 已定位的片段（顺带确认有地点的数据确实进来了）
        val footprintDays = repository.allFootprintRows().map { it.dayKey }.toSet()
        assertTrue("应当有带地点的天", footprintDays.isNotEmpty())

        footprintDays.forEach { dayKey ->
            val diary = repository.getDiaryByDay(dayKey) ?: return@forEach
            repository.getBlocks(diary.id).forEach { block ->
                ContentFlatten.parseContent(block.contentJson).forEach { part ->
                    styles += part.style
                    if (part.align == "center") centered++
                    if (part.style == "image") {
                        imageRefs++
                        // 导入会把图片改名成 imp_*，并归一成 images/ 前缀
                        assertTrue(
                            "图片 src 应当被重写成 images/imp_*，实际 ${part.src}",
                            part.src?.startsWith("images/imp_") == true,
                        )
                    }
                    if (part.style == "todo" && part.done?.any { it } == true) todoWithDone++
                    part.runs?.forEach { run ->
                        if (run.bold == true) runFlags += "bold"
                        if (run.italic == true) runFlags += "italic"
                        if (run.strike == true) runFlags += "strike"
                        if (run.underline == true) runFlags += "underline"
                    }
                }
            }
        }

        assertEquals(
            "七种段落样式都要在",
            setOf("title", "heading", "body", "quote", "list", "todo", "image"),
            styles,
        )
        assertEquals("四种行内样式都要在", setOf("bold", "italic", "strike", "underline"), runFlags)
        assertTrue("应当有居中段落", centered > 0)
        assertTrue("应当有图片引用", imageRefs > 0)
        assertTrue("应当有待办（且有已完成的项）", todoWithDone > 0)

        // 图片真的落盘了
        val saved = repository.imagesDir.listFiles()?.filter { it.name.startsWith("imp_") }.orEmpty()
        assertEquals("6 张图应当真的写到 imagesDir", 6, saved.size)

        // 再导一次（SKIP）：应当整天跳过，不重复
        val again = backupService.importBackup(pkg, ImportMode.SKIP)
        assertEquals("SKIP 模式第二次导入应当全部跳过", 0, again.importedDays)
        assertTrue("跳过数应当等于天数", again.skippedDays >= 80)
    }

    @Test
    fun `generated package days are searchable after import`(): Unit = runBlocking {
        repository.prepare()
        val pkg = File("src/test/resources/testdata/JustDiary_test.jdiary")
        backupService.importBackup(pkg, ImportMode.SKIP)

        // 包里每天都有一句"今天走了很久…"之类的正文；用一个稳定出现的词去查
        val hits = repository.search("咖啡", "", "9999-12-31", com.cov.justdiary.model.LocFilter(), 0)
        assertTrue("导入的内容应当能被搜到", hits.items.isNotEmpty())
    }

    /**
     * P1-15：导入不是原子操作的反例 —— 第 2 天的图片 entry 损坏时，
     * 第 1 天不能留在库里，已经落盘的图片也要被清掉。
     */
    @Test
    fun `a failure on the second day rolls back the whole import and its images`(): Unit = runBlocking {
        repository.prepare()
        repository.imagesDir.mkdirs()
        val firstImage = "img_1700000000100.jpg"
        val secondImage = "img_1700000000200.jpg"
        File(repository.imagesDir, firstImage).writeBytes(byteArrayOf(1, 2, 3, 4))
        File(repository.imagesDir, secondImage).writeBytes(byteArrayOf(5, 6, 7, 8))
        writeDayWithImage("2026-09-14", "第一天", firstImage)
        writeDayWithImage("2026-09-15", "第二天", secondImage)

        val packageFile = backupService.exportBackup(includeSettings = false)
        // 模拟另一台设备：清空本机数据与图片
        repository.deleteDiaryByDay("2026-09-14")
        repository.deleteDiaryByDay("2026-09-15")
        repository.imagesDir.deleteRecursively()

        corruptZipEntry(packageFile, "images/$secondImage")

        val failure = runCatching { backupService.importBackup(packageFile, ImportMode.SKIP) }
        assertTrue("第 2 天损坏时整个导入应当失败", failure.isFailure)
        assertNull("第 1 天不能留在库里（整天事务已回滚）", repository.getDiaryByDay("2026-09-14"))
        assertNull("第 2 天也不能留下半套", repository.getDiaryByDay("2026-09-15"))
        assertTrue(
            "失败后 images/ 里不能留下已解出的那一张：${repository.imagesDir.listFiles()?.map { it.name }}",
            repository.imagesDir.listFiles().isNullOrEmpty(),
        )
        packageFile.delete()
    }

    private suspend fun writeDayWithImage(dayKey: String, text: String, imageName: String) {
        val startUtc = DateUtil.parseDayKey(dayKey)!!.atTime(12, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.addBlock(
            startTimeUtc = startUtc,
            locText = "",
            latitude = 0.0,
            longitude = 0.0,
            locPrecision = LocPrecision.none,
            region = LocRegion("", "", "", "", "", LocQuality.none),
            contentJson = ContentFlatten.serializeContent(
                listOf(
                    ContentPart(text = text),
                    ContentPart(
                        style = com.cov.justdiary.model.ContentPartStyle.image,
                        src = "images/$imageName",
                        w = 10.0,
                        h = 10.0,
                    ),
                ),
            ),
            dayStartHour = 4,
        )
    }

    /** 只破坏一个条目在 zip 里的压缩数据，中央目录的 CRC 保持原值 → 解压时校验失败。 */
    private fun corruptZipEntry(zip: File, entryName: String) {
        val bytes = zip.readBytes()
        val name = entryName.toByteArray(Charsets.UTF_8)
        var from = 0
        while (true) {
            val namePos = indexOf(bytes, name, from)
            require(namePos >= 0) { "找不到 zip entry：$entryName" }
            val header = namePos - 30
            if (header >= 0 && readIntLE(bytes, header) == 0x04034b50) {
                val nameLen = readShortLE(bytes, header + 26)
                val extraLen = readShortLE(bytes, header + 28)
                val dataStart = header + 30 + nameLen + extraLen
                // 用 data descriptor 时本地头的压缩长度是 0，别依赖它；直接改数据段第 2 个字节。
                // 中央目录里的 CRC 仍是旧值 → 解压时会失败。
                val at = dataStart + 1
                require(at < bytes.size) { "entry 数据段越界：$entryName" }
                bytes[at] = (bytes[at].toInt() xor 0xFF).toByte()
                zip.writeBytes(bytes)
                return
            }
            from = namePos + 1
        }
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray, from: Int): Int {
        outer@ for (i in from..haystack.size - needle.size) {
            for (j in needle.indices) if (haystack[i + j] != needle[j]) continue@outer
            return i
        }
        return -1
    }

    private fun readIntLE(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF) or
            ((bytes[at + 1].toInt() and 0xFF) shl 8) or
            ((bytes[at + 2].toInt() and 0xFF) shl 16) or
            ((bytes[at + 3].toInt() and 0xFF) shl 24)

    private fun readShortLE(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)

    // ------------------------------------------------------------------ 辅助


    private suspend fun writeDay(dayKey: String, text: String) {
        // 用 dayStartHour=4 反推一个落在这天的时刻（中午 12:00，避免跨日边界）
        val startUtc = DateUtil.parseDayKey(dayKey)!!.atTime(12, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.addBlock(
            startTimeUtc = startUtc,
            locText = "",
            latitude = 0.0,
            longitude = 0.0,
            locPrecision = LocPrecision.none,
            region = LocRegion("", "", "", "", "", LocQuality.none),
            contentJson = ContentFlatten.serializeContent(listOf(ContentPart(text = text))),
            dayStartHour = 4,
        )
    }

    private suspend fun firstSearchText(dayKey: String): String {
        val diary = repository.getDiaryByDay(dayKey) ?: return ""
        val block = repository.getBlocks(diary.id).firstOrNull() ?: return ""
        return block.searchText
    }
}
