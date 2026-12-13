package com.cov.justdiary.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.0 设置：11 个业务键的取值校验与隐私相关默认值。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsPrivacyTest {

    private class FakeRaw(
        private val values: Map<String, Any>,
    ) : SettingsRaw {
        override fun int(key: String, fallback: Int): Int = values[key] as? Int ?: fallback
        override fun bool(key: String, fallback: Boolean): Boolean = values[key] as? Boolean ?: fallback
        override fun string(key: String, fallback: String): String = values[key] as? String ?: fallback
    }

    @Test
    fun `share time defaults to true and auto location is ignored`() {
        val settings = AppSettings.from(
            FakeRaw(
                mapOf(
                    SettingsKeys.AUTO_TIME to false,
                    "auto_loc" to true,
                    "share_loc_precision" to "exact",
                ),
            ),
        )
        assertFalse(settings.autoTime)
        assertTrue("share_show_time 缺省为 true", settings.shareShowTime)
        assertEquals("地点默认显示精确位置", LocPrecision.exact, settings.defaultLocPrecision)
    }

    @Test
    fun `share time can be turned off`() {
        val settings = AppSettings.from(FakeRaw(mapOf(SettingsKeys.SHARE_SHOW_TIME to false)))
        assertFalse(settings.shareShowTime)
    }

    @Test
    fun `illegal default precision falls back to exact and street is accepted`() {
        assertEquals(
            LocPrecision.street,
            AppSettings.from(FakeRaw(mapOf(SettingsKeys.DEFAULT_LOC_PRECISION to "street"))).defaultLocPrecision,
        )
        assertEquals(
            LocPrecision.exact,
            AppSettings.from(FakeRaw(mapOf(SettingsKeys.DEFAULT_LOC_PRECISION to "bogus"))).defaultLocPrecision,
        )
        assertEquals(
            LocPrecision.city,
            AppSettings.from(FakeRaw(mapOf(SettingsKeys.DEFAULT_LOC_PRECISION to LocPrecision.city))).defaultLocPrecision,
        )
    }

    @Test
    fun `content format version is no longer a setting`() {
        assertFalse(SettingsKeys::class.java.fields.any { it.name.contains("CONTENT_FORMAT") })
    }
}
