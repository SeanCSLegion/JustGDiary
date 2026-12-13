package com.cov.justdiary.service

import android.content.Context
import android.content.SharedPreferences
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.model.SettingsKeys
import com.cov.justdiary.model.SettingsRaw
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 设置存储。对应 iOS `SettingsStore`（`UserDefaults(suiteName: "group.com.cov.justdiary")`）。
 *
 * Android 没有 App Group，同包名同进程直接用一个私有 `SharedPreferences` 即可
 * （见方案 §4.7「App Group 无 Android 对应」）。**key 名与 iOS 完全一致**。
 *
 * 2.0 的业务设置（11 个）走 [load]/[save]；索引版本是内部状态，有独立读写入口，
 * 不参与 [save] 的整体覆盖。1.x 的 `auto_loc` / `share_loc_precision` 等键在启动时清理。
 */
class SettingsStore(context: Context) : SettingsRaw {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cache: AppSettings? = null

    /**
     * 设置版本号：每次 [save] / [invalidate] 自增。
     *
     * 对应 iOS 的 `bumpUiTick()`。UI 层订阅它来刷新**已经活着的**标签页 ——
     * 否则在设置页改完开关，回到首页看到的还是旧值（首页 ViewModel 不会重建）。
     */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    /** 读取全部设置（带内存缓存）。 */
    fun load(): AppSettings {
        cache?.let { return it }
        val loaded = AppSettings.from(this)
        cache = loaded
        return loaded
    }

    /** 写回 11 个业务设置项（不影响内部状态 key）。 */
    fun save(settings: AppSettings) {
        prefs.edit()
            .putInt(SettingsKeys.DAY_START_HOUR, 0)
            .putBoolean(SettingsKeys.AUTO_TIME, settings.autoTime)
            .putBoolean(SettingsKeys.ALLOW_HISTORY_EDIT, settings.allowHistoryEdit)
            .putString(SettingsKeys.THEME_MODE, settings.themeMode)
            .putString(SettingsKeys.APP_LANGUAGE, settings.appLanguage)
            .putString(SettingsKeys.WEEK_START, settings.weekStart)
            .putBoolean(SettingsKeys.REMIND_ENABLED, settings.remindEnabled)
            .putInt(SettingsKeys.REMIND_HOUR, settings.remindHour)
            .putInt(SettingsKeys.REMIND_MINUTE, settings.remindMinute)
            .putString(SettingsKeys.DEFAULT_LOC_PRECISION, settings.defaultLocPrecision)
            .putBoolean(SettingsKeys.SHARE_SHOW_TIME, settings.shareShowTime)
            // Android 专有：动态取色
            .putBoolean(SettingsKeys.DYNAMIC_COLOR, settings.dynamicColor)
            .apply()
        cache = settings.copy(dayStartHour = 0)
        _version.value++
    }

    fun invalidate() {
        cache = null
        _version.value++
    }

    /**
     * 清掉 1.x 留下的设置键。2.0 不兼容旧设置；这些键已没有读取点，
     * 留在文件里只会让"为什么改了不生效"难以排查。
     */
    fun cleanupLegacyKeys() {
        prefs.edit()
            .remove("auto_loc")
            .remove("share_loc_precision")
            .remove("content_format_version")
            .remove("region_geocode_skip_v2")
            .apply()
    }

    /** FTS 索引格式版本；与 [AppSettings.SEARCH_INDEX_VERSION_REQUIRED] 比较。 */
    var searchIndexVersion: Int
        get() = prefs.getInt(SettingsKeys.SEARCH_INDEX_VERSION, 0)
        set(value) {
            prefs.edit().putInt(SettingsKeys.SEARCH_INDEX_VERSION, value).apply()
            invalidate()
        }

    /** 是否拒绝过定位权限；设置页据此区分「未申请」与「已拒绝」。 */
    var locationPermissionDenied: Boolean
        get() = prefs.getBoolean(SettingsKeys.LOCATION_PERMISSION_DENIED, false)
        set(value) {
            prefs.edit().putBoolean(SettingsKeys.LOCATION_PERMISSION_DENIED, value).apply()
        }

    // ------------------------------------------------------------------ SettingsRaw

    override fun int(key: String, fallback: Int): Int = prefs.getInt(key, fallback)

    override fun bool(key: String, fallback: Boolean): Boolean = prefs.getBoolean(key, fallback)

    override fun string(key: String, fallback: String): String =
        prefs.getString(key, fallback) ?: fallback

    companion object {
        const val PREFS_NAME: String = "just_diary_settings"
    }
}
