package com.cov.justdiary.data

import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.AppSettingsJson
import com.cov.justdiary.model.LocPrecision
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 备份清单与设置 JSON 的 2.0 契约测试。
 *
 * `formatVersion = 2`；`settingsJson` 固定 11 个业务键。1.x 的键集合不再接受。
 */
class BackupModelsTest {

    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
        ignoreUnknownKeys = true
    }

    private val manifest = """
        {"formatVersion":2,"appVersion":"2.0.1","exportedAt":1760000000000,"includeSettings":true,
         "diaryCount":16,"blockCount":17,"imageCount":2,
         "images":[{"src":"images/img_1.jpg","file":"images/img_1.jpg"},
                   {"src":"images/a.jpg","file":"images/a_1.jpg"}],
         "settingsJson":"{\"day_start_hour\":0,\"auto_time\":true,\"allow_history_edit\":false,\"theme_mode\":\"dark\",\"app_language\":\"zh\",\"week_start\":\"sunday\",\"remind_enabled\":false,\"remind_hour\":8,\"remind_minute\":30,\"default_loc_precision\":\"city\",\"share_show_time\":false}"}
    """.trimIndent()

    @Test
    fun `manifest parses`() {
        val parsed = json.decodeFromString(BackupManifest.serializer(), manifest)

        assertEquals(2, parsed.formatVersion)
        assertEquals("2.0.1", parsed.appVersion)
        assertEquals(1_760_000_000_000L, parsed.exportedAt)
        assertTrue(parsed.includeSettings)
        assertEquals(16, parsed.diaryCount)
        assertEquals(17, parsed.blockCount)
        assertEquals(2, parsed.imageCount)
        assertEquals(2, parsed.images.size)
        assertEquals("images/a.jpg", parsed.images[1].src)
        assertEquals("images/a_1.jpg", parsed.images[1].file)
        assertTrue(parsed.settingsJson.isNotEmpty())
    }

    @Test
    fun `manifest round trips through kotlin`() {
        val original = json.decodeFromString(BackupManifest.serializer(), manifest)
        val encoded = json.encodeToString(BackupManifest.serializer(), original)
        assertEquals(original, json.decodeFromString(BackupManifest.serializer(), encoded))
    }

    @Test
    fun `manifest encodes exactly the expected field names`() {
        val encoded = json.encodeToString(
            BackupManifest.serializer(),
            BackupManifest(
                formatVersion = 2,
                appVersion = "2.0.1",
                exportedAt = 1,
                includeSettings = false,
                diaryCount = 1,
                blockCount = 1,
                imageCount = 0,
                images = emptyList(),
                settingsJson = "",
            ),
        )
        val keys = (json.parseToJsonElement(encoded) as JsonObject).keys
        assertEquals(
            setOf(
                "formatVersion", "appVersion", "exportedAt", "includeSettings",
                "diaryCount", "blockCount", "imageCount", "images", "settingsJson",
                "encryptedMirrorCredentials",
            ),
            keys,
        )
    }

    @Test
    fun `old manifests without encrypted mirror credentials still parse`() {
        val parsed = json.decodeFromString(BackupManifest.serializer(), manifest)

        assertEquals("", parsed.encryptedMirrorCredentials)
    }

    @Test
    fun `settings json carries exactly the eleven business keys`() {
        val settings = AppSettings(
            autoTime = false,
            allowHistoryEdit = true,
            themeMode = AppSettings.THEME_DARK,
            appLanguage = AppSettings.LANGUAGE_ZH,
            weekStart = AppSettings.WEEK_START_SUNDAY,
            remindEnabled = false,
            remindHour = 8,
            remindMinute = 30,
            defaultLocPrecision = LocPrecision.city,
            shareShowTime = false,
            searchIndexVersion = 4,
        )

        val encoded = json.encodeToString(AppSettingsJson.serializer(), AppSettingsJson.from(settings))
        val keys = (json.parseToJsonElement(encoded) as JsonObject).keys

        assertEquals(
            setOf(
                "day_start_hour", "auto_time", "allow_history_edit",
                "theme_mode", "app_language", "week_start",
                "remind_enabled", "remind_hour", "remind_minute",
                "default_loc_precision", "share_show_time",
            ),
            keys,
        )
        assertEquals(11, keys.size)
        assertFalse(encoded.contains("search_index_version"))
        assertFalse(encoded.contains("auto_loc"))
        assertFalse(encoded.contains("share_loc_precision"))
    }

    @Test
    fun `settings json round trips and preserves data versions`() {
        val current = AppSettings(searchIndexVersion = 4)
        val fromBackup = json.decodeFromString(
            AppSettingsJson.serializer(),
            """{"day_start_hour":7,"auto_time":false,"allow_history_edit":true,
                "theme_mode":"dark","app_language":"en","week_start":"sunday",
                "remind_enabled":false,"remind_hour":6,"remind_minute":15,
                "default_loc_precision":"province","share_show_time":false}""",
        )

        val restored = fromBackup.toSettings(current)
        assertEquals(0, restored.dayStartHour)
        assertFalse(restored.autoTime)
        assertTrue(restored.allowHistoryEdit)
        assertEquals(AppSettings.THEME_DARK, restored.themeMode)
        assertEquals(AppSettings.LANGUAGE_EN, restored.appLanguage)
        assertEquals(AppSettings.WEEK_START_SUNDAY, restored.weekStart)
        assertFalse(restored.remindEnabled)
        assertEquals(6, restored.remindHour)
        assertEquals(15, restored.remindMinute)
        assertEquals(LocPrecision.province, restored.defaultLocPrecision)
        assertFalse(restored.shareShowTime)
        assertEquals(4, restored.searchIndexVersion)
    }

    @Test
    fun `invalid settings values fall back to defaults`() {
        val fallback = json.decodeFromString(
            AppSettingsJson.serializer(),
            """{"theme_mode":"neon","app_language":"fr","week_start":"friday",
                "remind_hour":99,"remind_minute":-3,"default_loc_precision":"bogus"}""",
        ).toSettings(AppSettings())

        assertEquals(AppSettings.THEME_SYSTEM, fallback.themeMode)
        assertEquals(AppSettings.LANGUAGE_SYSTEM, fallback.appLanguage)
        assertEquals(AppSettings.WEEK_START_MONDAY, fallback.weekStart)
        assertEquals(23, fallback.remindHour)
        assertEquals(0, fallback.remindMinute)
        assertEquals("坏值归一成 exact", LocPrecision.exact, fallback.defaultLocPrecision)
    }

    @Test
    fun `missing share time keeps the default true`() {
        val parsed = json.decodeFromString(
            AppSettingsJson.serializer(),
            """{"auto_time":false}""",
        )
        assertTrue(parsed.toSettings().shareShowTime)
    }

    @Test
    fun `unknown settings keys are ignored`() {
        val parsed = json.decodeFromString(
            AppSettingsJson.serializer(),
            """{"day_start_hour":4,"future_key":"whatever"}""",
        )
        assertEquals(4, parsed.dayStartHour)
    }

    @Test
    fun `import mode maps the wire values`() {
        assertEquals(ImportMode.SKIP, ImportMode.fromWire("skip"))
        assertEquals(ImportMode.OVERWRITE, ImportMode.fromWire("overwrite"))
        assertEquals(ImportMode.OVERWRITE, ImportMode.fromWire(""))
    }

    @Test
    fun `format version is 2`() {
        assertEquals(2, BackupManifest.FORMAT_VERSION)
        assertNotNull(BackupStats())
        assertEquals(0, BackupStats().importedDays)
    }

    @Test
    fun `legacy backup version is rejected with an explicit message`() {
        val error = BackupException.InvalidVersion(1)
        assertTrue(error.message.orEmpty().contains("1.x"))
        assertTrue(error.message.orEmpty().contains("不支持"))
    }
}
