package com.cov.justdiary.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Hero 品牌标签只显示 major.minor；非法输入宁可省略也不显示乱码。 */
class SettingsHeroTest {

    @Test
    fun `version badge keeps major and minor`() {
        assertEquals("3.1", settingsVersionBadge("3.1.0"))
        assertEquals("3.1", settingsVersionBadge("3.1"))
        assertEquals("4.0", settingsVersionBadge("4.0.0-rc1"))
    }

    @Test
    fun `version badge falls back to major only or nothing`() {
        assertEquals("3", settingsVersionBadge("3"))
        assertEquals("3", settingsVersionBadge("3.x"))
        assertEquals("3.1", settingsVersionBadge("3..1.0"))
        assertNull(settingsVersionBadge(""))
        assertNull(settingsVersionBadge("v3.1.0"))
        assertNull(settingsVersionBadge("dev"))
    }
}
