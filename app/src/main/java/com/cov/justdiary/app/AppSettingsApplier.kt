package com.cov.justdiary.app

import android.content.Context
import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.model.AppSettings
import com.cov.justdiary.service.EditorDraftStore
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.ReminderScheduler
import com.cov.justdiary.service.SettingsEffects
import com.cov.justdiary.service.SettingsStore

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
    private val appearance = PlatformAppearance()
    private val bootstrapper = AppBootstrap(settings, repository, drafts, reminderScheduler, appearance)
    private val effectExecutor = SettingsEffectExecutor(settings, reminderScheduler, appearance)
    private val appInfo = AppInfo(appContext)

    /** 进程启动序列：语言 → 开库 → 索引 → 清理孤儿图片 → 提醒。 */
    suspend fun bootstrap() {
        bootstrapper.bootstrap()
    }

    /** 进程启动时把 AppCompat 的 DayNight 对齐到用户主题（Activity 尚未创建，不会重建）。 */
    fun applyInitialNightMode() {
        appearance.applyNightMode(settings.load().themeMode)
    }

    /** 回到前台：时区/日期可能变了，幂等重排提醒。 */
    suspend fun onForeground() {
        runCatching { reminderScheduler.rearm() }
            .onFailure { Log.app.w("回前台重排提醒失败：${it.message}") }
    }

    /** 保存设置并执行相应副作用。 */
    suspend fun commit(old: AppSettings, new: AppSettings) {
        effectExecutor.commit(old, new)
    }

    /**
     * 导入备份后应用设置：不做换日重算（2.0 日界固定），不做任何定位副作用；
     * 语言放在最后应用，因为它会重建 Activity。
     */
    suspend fun applyImported(old: AppSettings, new: AppSettings) {
        effectExecutor.applyImported(old, new)
    }

    /** 版本号（设置页"关于"卡片）。 */
    fun appVersion(): String = appInfo.appVersion()
}
