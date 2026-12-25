package com.cov.justdiary.app

import com.cov.justdiary.data.DiaryRepository
import com.cov.justdiary.service.EditorDraftStore
import com.cov.justdiary.service.Log
import com.cov.justdiary.service.ReminderScheduler
import com.cov.justdiary.service.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AppBootstrap(
    private val settings: SettingsStore,
    private val repository: DiaryRepository,
    private val drafts: EditorDraftStore,
    private val reminderScheduler: ReminderScheduler,
    private val appearance: PlatformAppearance,
) {
    suspend fun bootstrap() {
        settings.cleanupLegacyKeys()
        val current = settings.load()
        appearance.applyLanguage(current.appLanguage)
        // 开库/迁移失败必须向上抛，由 SettingsViewModel 转成启动错误态。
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
}
