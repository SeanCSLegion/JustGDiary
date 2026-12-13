package com.cov.justdiary.service

import com.cov.justdiary.model.AppSettings

/**
 * 设置项的副作用清单（纯函数）。
 *
 * 2.0 删除了自动地点与分享地点精度，因此不再有「申请定位权限 / 回填地区」这类副作用：
 * 权限只在用户点「插入地点」或设置页的权限行时申请。分享时间变化需要刷新界面，
 * 让下一次分享读取新值。
 */
enum class SettingsEffect {
    /** 应用深浅色（执行层目前是 no-op，主题由 Compose 驱动）。 */
    ApplyNightMode,

    /** 切换应用内语言（会重建 Activity）。 */
    SwitchLanguage,

    /** 重排每日提醒。 */
    RearmReminder,

    /** 刷新界面（主题/动态取色/周起始/分享时间等变化）。 */
    RefreshUi,
}

object SettingsEffects {

    fun effectsOf(old: AppSettings, new: AppSettings): List<SettingsEffect> {
        val effects = mutableListOf<SettingsEffect>()
        if (old.themeMode != new.themeMode) {
            effects.add(SettingsEffect.ApplyNightMode)
        }
        if (old.appLanguage != new.appLanguage) {
            effects.add(SettingsEffect.SwitchLanguage)
            effects.add(SettingsEffect.RearmReminder)
        }
        val reminderChanged = old.remindEnabled != new.remindEnabled ||
            old.remindHour != new.remindHour ||
            old.remindMinute != new.remindMinute
        if (reminderChanged) {
            effects.add(SettingsEffect.RearmReminder)
        }
        if (affectsUi(old, new)) {
            effects.add(SettingsEffect.RefreshUi)
        }
        return effects
    }

    /** 是否需要"刷新界面"。 */
    fun affectsUi(old: AppSettings, new: AppSettings): Boolean =
        old.themeMode != new.themeMode ||
            old.dynamicColor != new.dynamicColor ||
            old.weekStart != new.weekStart ||
            old.appLanguage != new.appLanguage ||
            old.allowHistoryEdit != new.allowHistoryEdit ||
            old.shareShowTime != new.shareShowTime

    /** 语言 → 系统 locale 标签（`system` 返回 null 表示跟随系统）。 */
    fun localeTagFor(appLanguage: String): String? = com.cov.justdiary.model.AppLanguage.localeTag(appLanguage)

    /** 深浅色 → `AppCompatDelegate` 的模式常量（由调用方传入实际常量，这里只做分类）。 */
    fun nightModeFor(themeMode: String): NightMode = when (themeMode) {
        AppSettings.THEME_LIGHT -> NightMode.Light
        AppSettings.THEME_DARK -> NightMode.Dark
        else -> NightMode.FollowSystem
    }

    enum class NightMode { Light, Dark, FollowSystem }
}
