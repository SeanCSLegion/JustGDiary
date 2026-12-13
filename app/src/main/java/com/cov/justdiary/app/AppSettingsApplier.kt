package com.cov.justdiary.app

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.model.AppLanguage
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.EditorDraftStore
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.ReminderScheduler
import com.cov.justdiary.service.SettingsEffect
import com.cov.justdiary.service.SettingsEffects
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 把 [AppSettings] 的变化落到平台上。
 *
 * 2.0 起没有"自动地点"开关，设置层不再申请定位权限或回填地区；权限只在用户主动
 * 插入地点 / 点设置页权限行时处理。因此 [commit] 只是保存设置 + 执行
 * [SettingsEffects] 里的主题 / 语言 / 提醒副作用。
 */
class AppSettingsApplier(
    private val context: Context,
    private val settings: SettingsStore,
    private val repository: DiaryRepository,
    private val reminderScheduler: ReminderScheduler,
    private val drafts: EditorDraftStore,
) {

    private val appContext: Context = context.applicationContext

    /** 进程启动序列：语言 → 开库 → 索引 → 清理孤儿图片 → 提醒。 */
    suspend fun bootstrap() {
        settings.cleanupLegacyKeys()
        val current = settings.load()
        applyLanguage(current.appLanguage)
        // P1-16：开库/迁移失败必须向上抛，由 SettingsViewModel 转成启动错误态。
        repository.prepare()
        runCatching { repository.ensureSearchIndex() }
            .onFailure { Log.app.e("搜索索引准备失败：${it.message}") }
        runCatching {
            val protected = withContext(Dispatchers.IO) { drafts.referencedImageSources() }
            repository.cleanupOrphanImages(protected)
        }.onSuccess { deleted ->
            if (deleted > 0) Log.db.i("启动清理孤儿图片：$deleted 张")
        }.onFailure { Log.db.w("清理孤儿图片失败：${it.message}") }
        reminderScheduler.ensureChannel()
        runCatching { reminderScheduler.rearm() }
            .onFailure { Log.app.e("提醒排期失败：${it.message}") }
    }

    /** 进程启动时把 AppCompat 的 DayNight 对齐到用户主题（Activity 尚未创建，不会重建）。 */
    fun applyInitialNightMode() {
        applyNightMode(settings.load().themeMode)
    }

    /** 回到前台：时区/日期可能变了，幂等重排提醒。 */
    suspend fun onForeground() {
        runCatching { reminderScheduler.rearm() }
            .onFailure { Log.app.w("回前台重排提醒失败：${it.message}") }
    }

    /** 保存设置并执行相应副作用。 */
    suspend fun commit(old: AppSettings, new: AppSettings) {
        settings.save(new)
        for (effect in SettingsEffects.effectsOf(old, new)) {
            when (effect) {
                // 主题由 Compose 直接驱动，不再调 AppCompatDelegate（避免 Activity 重建）。
                SettingsEffect.ApplyNightMode -> Unit
                SettingsEffect.SwitchLanguage -> {
                    // 语言切换会重建 Activity；重建前对齐 DayNight，避免起始窗口闪一帧。
                    applyNightMode(new.themeMode)
                    applyLanguage(new.appLanguage)
                }
                SettingsEffect.RearmReminder -> runCatching { reminderScheduler.rearm() }
                    .onFailure { Log.app.w("重排提醒失败：${it.message}") }
                SettingsEffect.RefreshUi -> Unit
            }
        }
        settings.invalidate()
    }

    /**
     * 导入备份后应用设置：不做换日重算（2.0 日界固定），不做任何定位副作用；
     * 语言放在最后应用，因为它会重建 Activity。
     */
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
            applyNightMode(new.themeMode)
            applyLanguage(new.appLanguage)
        }
        settings.invalidate()
    }

    private fun applyNightMode(themeMode: String) {
        val mode = when (SettingsEffects.nightModeFor(themeMode)) {
            SettingsEffects.NightMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
            SettingsEffects.NightMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
            SettingsEffects.NightMode.FollowSystem -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    private fun applyLanguage(appLanguage: String) {
        val tag = AppLanguage.localeTag(appLanguage)
        val locales = if (tag == null) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /** 版本号（设置页"关于"卡片）。 */
    fun appVersion(): String = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
}
