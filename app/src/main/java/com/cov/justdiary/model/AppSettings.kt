package com.cov.justdiary.model

import com.cov.justdiary.service.Log
import java.util.Locale

/**
 * 设置项的存储 key 与取值域。
 *
 * 2.0 的设置是 11 个业务键（见 [AppSettingsJson]）+ Android 专有的动态取色。
 * 自动地点、分享地点精度已经从产品里移除，对应 key 不再读取或写入。
 */
object SettingsKeys {
    const val DAY_START_HOUR = "day_start_hour"
    const val AUTO_TIME = "auto_time"
    const val ALLOW_HISTORY_EDIT = "allow_history_edit"
    const val THEME_MODE = "theme_mode"
    const val APP_LANGUAGE = "app_language"
    const val WEEK_START = "week_start"
    const val REMIND_ENABLED = "remind_enabled"
    const val REMIND_HOUR = "remind_hour"
    const val REMIND_MINUTE = "remind_minute"

    /** 地点卡的默认显示精度（用户上一次在卡片菜单里选的档）。 */
    const val DEFAULT_LOC_PRECISION = "default_loc_precision"

    /** 2.0 新增：分享长图是否显示时间（独立于「自动记录时间」）。 */
    const val SHARE_SHOW_TIME = "share_show_time"

    /**
     * **Android 专有**（iOS 没有对应项）：是否跟随壁纸取色（Material You）。
     * 刻意**不进入** `settingsJson`，因此不影响跨端设置互导。
     */
    const val DYNAMIC_COLOR = "dynamic_color"

    /** 数据版本/内部状态，不属于偏好。 */
    const val SEARCH_INDEX_VERSION = "search_index_version"

    /** 用户是否拒绝过定位权限（仅用于设置页显示「已拒绝」；不属于备份设置）。 */
    const val LOCATION_PERMISSION_DENIED = "location_permission_denied"
}

/** 读取原始设置的抽象，便于在不依赖 Android 的前提下测试取值校验。 */
interface SettingsRaw {
    fun int(key: String, fallback: Int): Int
    fun bool(key: String, fallback: Boolean): Boolean
    fun string(key: String, fallback: String): String
}

/**
 * 全部设置项的取值快照。
 *
 * iOS 侧 `SettingsStore.load()` 会逐 key 读取并**校验非法值后回退默认值**；
 * 这里把校验放在纯函数 [from]，`SettingsStore` 只负责读写。
 */
data class AppSettings(
    /** 仅为读取旧备份和既有调用点保留；日记日固定在本地零点。 */
    val dayStartHour: Int = 0,
    /** 自动记录时间（只影响是否显示时间）。 */
    val autoTime: Boolean = true,
    val allowHistoryEdit: Boolean = false,
    val themeMode: String = THEME_SYSTEM,
    val appLanguage: String = LANGUAGE_SYSTEM,
    val weekStart: String = WEEK_START_MONDAY,
    val remindEnabled: Boolean = true,
    val remindHour: Int = DEFAULT_REMIND_HOUR,
    val remindMinute: Int = DEFAULT_REMIND_MINUTE,
    /**
     * 地点卡的默认显示精度（精确位置 / 街道 / 区县 / 城市 / 省份）。
     *
     * 只影响新插入卡片的初始显示；记录精度由权限决定，且卡片可表达的档位会再夹一次。
     */
    val defaultLocPrecision: String = LocPrecision.exact,
    /** 分享长图是否显示起始时间与每条记录的时间；只影响分享图。 */
    val shareShowTime: Boolean = true,
    /** Android 专有：动态取色（Material You），默认开启。 */
    val dynamicColor: Boolean = true,
    /** FTS 索引格式版本；与 [SEARCH_INDEX_VERSION_REQUIRED] 比较决定是否重建。 */
    val searchIndexVersion: Int = 0,
) {
    companion object {
        const val DEFAULT_DAY_START_HOUR = 0
        const val DEFAULT_REMIND_HOUR = 21
        const val DEFAULT_REMIND_MINUTE = 0

        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        const val THEME_SYSTEM = "system"

        const val LANGUAGE_SYSTEM = "system"
        const val LANGUAGE_ZH = "zh"
        const val LANGUAGE_EN = "en"

        const val WEEK_START_MONDAY = "monday"
        const val WEEK_START_SUNDAY = "sunday"

        /** 索引格式版本；2.0 重新解析地点段后需要重建一次。 */
        const val SEARCH_INDEX_VERSION_REQUIRED = 4

        val THEME_MODES: Set<String> = setOf(THEME_LIGHT, THEME_DARK, THEME_SYSTEM)
        val LANGUAGES: Set<String> = setOf(LANGUAGE_SYSTEM, LANGUAGE_ZH, LANGUAGE_EN)
        val WEEK_STARTS: Set<String> = setOf(WEEK_START_MONDAY, WEEK_START_SUNDAY)

        /** 地点卡默认显示精度的值域（卡片菜单里可选的档位都可以被记住）。 */
        val DEFAULT_LOC_PRECISIONS: Set<String> =
            setOf(LocPrecision.exact, LocPrecision.street, LocPrecision.district, LocPrecision.city, LocPrecision.province)

        /** 逐 key 读取并校验；非法值记录一条警告后回退默认值。 */
        fun from(raw: SettingsRaw): AppSettings {
            val defaults = AppSettings()
            return AppSettings(
                dayStartHour = 0,
                autoTime = raw.bool(SettingsKeys.AUTO_TIME, defaults.autoTime),
                allowHistoryEdit = raw.bool(SettingsKeys.ALLOW_HISTORY_EDIT, defaults.allowHistoryEdit),
                themeMode = raw.string(SettingsKeys.THEME_MODE, defaults.themeMode)
                    .validated(THEME_MODES, defaults.themeMode, SettingsKeys.THEME_MODE),
                appLanguage = raw.string(SettingsKeys.APP_LANGUAGE, defaults.appLanguage)
                    .validated(LANGUAGES, defaults.appLanguage, SettingsKeys.APP_LANGUAGE),
                weekStart = raw.string(SettingsKeys.WEEK_START, defaults.weekStart)
                    .validated(WEEK_STARTS, defaults.weekStart, SettingsKeys.WEEK_START),
                remindEnabled = raw.bool(SettingsKeys.REMIND_ENABLED, defaults.remindEnabled),
                remindHour = raw.int(SettingsKeys.REMIND_HOUR, defaults.remindHour).coerceIn(0, 23),
                remindMinute = raw.int(SettingsKeys.REMIND_MINUTE, defaults.remindMinute).coerceIn(0, 59),
                defaultLocPrecision = raw.string(SettingsKeys.DEFAULT_LOC_PRECISION, defaults.defaultLocPrecision)
                    .validated(DEFAULT_LOC_PRECISIONS, defaults.defaultLocPrecision, SettingsKeys.DEFAULT_LOC_PRECISION),
                shareShowTime = raw.bool(SettingsKeys.SHARE_SHOW_TIME, defaults.shareShowTime),
                dynamicColor = raw.bool(SettingsKeys.DYNAMIC_COLOR, defaults.dynamicColor),
                searchIndexVersion = raw.int(SettingsKeys.SEARCH_INDEX_VERSION, 0),
            )
        }

        private fun String.validated(allowed: Set<String>, fallback: String, key: String): String {
            if (this in allowed) return this
            Log.app.w("设置项 $key 的值非法（$this），回退默认值 $fallback")
            return fallback
        }
    }

    /** 是否需要重建 FTS 索引（与 iOS `isSearchIndexReady` 反向）。 */
    val needsSearchIndexRebuild: Boolean
        get() = searchIndexVersion < SEARCH_INDEX_VERSION_REQUIRED
}

/** 应用内语言 → Android 资源 locale 的映射。 */
object AppLanguage {
    /** 返回 null 表示"跟随系统"。 */
    fun localeTag(appLanguage: String): String? = when (appLanguage) {
        AppSettings.LANGUAGE_ZH -> "zh-CN"
        AppSettings.LANGUAGE_EN -> "en"
        else -> null
    }

    /** 归一当前生效的语言，用于格式化与文案回退。 */
    fun resolve(appLanguage: String, systemTag: String): String = when (appLanguage) {
        AppSettings.LANGUAGE_ZH -> "zh-CN"
        AppSettings.LANGUAGE_EN -> "en"
        else -> if (systemTag.lowercase(Locale.ROOT).startsWith("zh")) "zh-CN" else "en"
    }
}
