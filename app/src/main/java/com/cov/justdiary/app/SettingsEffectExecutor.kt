package com.cov.justdiary.app

import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.ReminderScheduler
import com.cov.justdiary.service.SettingsEffect
import com.cov.justdiary.service.SettingsEffects
import com.cov.justdiary.service.SettingsStore

internal class SettingsEffectExecutor(
    private val settings: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val appearance: PlatformAppearance,
) {
    suspend fun commit(old: AppSettings, new: AppSettings) {
        settings.save(new)
        for (effect in SettingsEffects.effectsOf(old, new)) {
            when (effect) {
                // 主题由 Compose 直接驱动，不再调 AppCompatDelegate（避免 Activity 重建）。
                SettingsEffect.ApplyNightMode -> Unit
                SettingsEffect.SwitchLanguage -> {
                    // 语言切换会重建 Activity；重建前对齐 DayNight，避免起始窗口闪一帧。
                    appearance.applyNightMode(new.themeMode)
                    appearance.applyLanguage(new.appLanguage)
                }
                SettingsEffect.RearmReminder -> runCatching { reminderScheduler.rearm() }
                    .onFailure { Log.app.w("重排提醒失败：${it.message}") }
                SettingsEffect.RefreshUi -> Unit
            }
        }
        settings.invalidate()
    }

    suspend fun applyImported(old: AppSettings, new: AppSettings) {
        settings.save(new)
        if (old.appLanguage != new.appLanguage ||
            old.remindEnabled != new.remindEnabled ||
            old.remindHour != new.remindHour ||
            old.remindMinute != new.remindMinute
        ) {
            runCatching { reminderScheduler.rearm() }
                .onFailure { Log.app.w("导入后重排提醒失败：${it.message}") }
        }
        if (old.appLanguage != new.appLanguage) {
            appearance.applyNightMode(new.themeMode)
            appearance.applyLanguage(new.appLanguage)
        }
        settings.invalidate()
    }
}
