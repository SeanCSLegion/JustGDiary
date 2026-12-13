package com.cov.justdiary.service

import android.content.Context
import com.cov.justdiary.data.FootprintLayout
import com.cov.justdiary.data.FootprintLayoutDefaults
import kotlinx.serialization.json.Json

/**
 * 足迹卡片布局的本地存储。
 *
 * 这是**设备布局**，不是跨端偏好：放在独立的 SharedPreferences 里，
 * 不进入 `settingsJson`、不随 `.jdiary` 备份迁移。
 */
class FootprintLayoutStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    /** 读取并 sanitize；坏 JSON / 旧版本都回退默认布局。 */
    @Synchronized
    fun load(): FootprintLayout {
        val raw = prefs.getString(KEY_LAYOUT, null) ?: return FootprintLayoutDefaults.DEFAULT
        val parsed = runCatching { json.decodeFromString(FootprintLayout.serializer(), raw) }
            .onFailure { Log.app.w("足迹布局解析失败，回退默认：${it.message}") }
            .getOrNull()
        return FootprintLayoutDefaults.sanitize(parsed)
    }

    @Synchronized
    fun save(layout: FootprintLayout) {
        val normalized = FootprintLayoutDefaults.sanitize(layout)
        runCatching {
            prefs.edit()
                .putString(KEY_LAYOUT, json.encodeToString(FootprintLayout.serializer(), normalized))
                .apply()
        }.onFailure { Log.app.w("保存足迹布局失败：${it.message}") }
    }

    companion object {
        const val PREFS_NAME = "footprint_layout"
        const val KEY_LAYOUT = "layout_v1"
    }
}
