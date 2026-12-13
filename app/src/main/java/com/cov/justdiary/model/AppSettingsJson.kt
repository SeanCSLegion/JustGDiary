package com.cov.justdiary.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `settingsJson` 的传输形态 —— **只含 11 个业务设置项**，key 为 snake_case。
 *
 * 这是备份格式 2 的契约：2.0 备份总是写全键、导入也只接受 2.0 备份，因此不再需要
 * 1.x 的"缺键回退"逻辑。`search_index_version` / `dynamic_color` 不是偏好，
 * 刻意不在其中。
 */
@Serializable
data class AppSettingsJson(
    @SerialName("day_start_hour") val dayStartHour: Int = AppSettings.DEFAULT_DAY_START_HOUR,
    @SerialName("auto_time") val autoTime: Boolean = true,
    @SerialName("allow_history_edit") val allowHistoryEdit: Boolean = false,
    @SerialName("theme_mode") val themeMode: String = AppSettings.THEME_SYSTEM,
    @SerialName("app_language") val appLanguage: String = AppSettings.LANGUAGE_SYSTEM,
    @SerialName("week_start") val weekStart: String = AppSettings.WEEK_START_MONDAY,
    @SerialName("remind_enabled") val remindEnabled: Boolean = true,
    @SerialName("remind_hour") val remindHour: Int = AppSettings.DEFAULT_REMIND_HOUR,
    @SerialName("remind_minute") val remindMinute: Int = AppSettings.DEFAULT_REMIND_MINUTE,
    @SerialName("default_loc_precision") val defaultLocPrecision: String = LocPrecision.exact,
    @SerialName("share_show_time") val shareShowTime: Boolean = true,
) {
    /** 转成内存中的设置；非法取值会回退，数据版本类字段保持当前值不动。 */
    fun toSettings(current: AppSettings = AppSettings()): AppSettings = current.copy(
        dayStartHour = 0,
        autoTime = autoTime,
        allowHistoryEdit = allowHistoryEdit,
        themeMode = themeMode.takeIf { it in AppSettings.THEME_MODES } ?: AppSettings.THEME_SYSTEM,
        appLanguage = appLanguage.takeIf { it in AppSettings.LANGUAGES } ?: AppSettings.LANGUAGE_SYSTEM,
        weekStart = weekStart.takeIf { it in AppSettings.WEEK_STARTS } ?: AppSettings.WEEK_START_MONDAY,
        remindEnabled = remindEnabled,
        remindHour = remindHour.coerceIn(0, 23),
        remindMinute = remindMinute.coerceIn(0, 59),
        defaultLocPrecision = if (defaultLocPrecision in AppSettings.DEFAULT_LOC_PRECISIONS) {
            defaultLocPrecision
        } else {
            LocPrecision.exact
        },
        shareShowTime = shareShowTime,
    )

    companion object {
        const val KEY_DAY_START_HOUR = "day_start_hour"
        const val KEY_AUTO_TIME = "auto_time"
        const val KEY_ALLOW_HISTORY_EDIT = "allow_history_edit"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_APP_LANGUAGE = "app_language"
        const val KEY_WEEK_START = "week_start"
        const val KEY_REMIND_ENABLED = "remind_enabled"
        const val KEY_REMIND_HOUR = "remind_hour"
        const val KEY_REMIND_MINUTE = "remind_minute"
        const val KEY_DEFAULT_LOC_PRECISION = "default_loc_precision"
        const val KEY_SHARE_SHOW_TIME = "share_show_time"

        /** `settingsJson` 里全部业务键（2.0 固定 11 个）。 */
        val BUSINESS_KEYS: Set<String> = setOf(
            KEY_DAY_START_HOUR,
            KEY_AUTO_TIME,
            KEY_ALLOW_HISTORY_EDIT,
            KEY_THEME_MODE,
            KEY_APP_LANGUAGE,
            KEY_WEEK_START,
            KEY_REMIND_ENABLED,
            KEY_REMIND_HOUR,
            KEY_REMIND_MINUTE,
            KEY_DEFAULT_LOC_PRECISION,
            KEY_SHARE_SHOW_TIME,
        )

        fun from(settings: AppSettings): AppSettingsJson = AppSettingsJson(
            dayStartHour = 0,
            autoTime = settings.autoTime,
            allowHistoryEdit = settings.allowHistoryEdit,
            themeMode = settings.themeMode,
            appLanguage = settings.appLanguage,
            weekStart = settings.weekStart,
            remindEnabled = settings.remindEnabled,
            remindHour = settings.remindHour,
            remindMinute = settings.remindMinute,
            defaultLocPrecision = settings.defaultLocPrecision,
            shareShowTime = settings.shareShowTime,
        )
    }
}
