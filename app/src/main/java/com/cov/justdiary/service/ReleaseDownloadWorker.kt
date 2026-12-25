package com.cov.justdiary.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters

/** Long-running, uniquely enqueued release download that survives UI and Activity recreation. */
class ReleaseDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val release = runCatching { ReleaseWorkData.releaseFrom(inputData) }
            .getOrElse { return Result.failure(ReleaseWorkData.workDataOfError(it)) }
        ReleaseDownloadNotification.ensureChannel(applicationContext)
        setForeground(ReleaseDownloadNotification.notificationInfo(applicationContext, 0, 0, source = release.source))
        var activeSource: UpdateSource? = release.source
        return runCatching {
            val downloaded = GitHubReleaseUpdater(applicationContext).downloadAndVerify(
                release = release,
                onProgress = { downloaded, total ->
                    val percent = if (total > 0) (downloaded * 100 / total).toInt().coerceIn(0, 100) else 0
                    setProgress(ReleaseWorkData.progressData(activeSource, downloaded, total))
                    setForeground(ReleaseDownloadNotification.notificationInfo(applicationContext, percent, downloaded, total, activeSource))
                },
                onSource = { source ->
                    activeSource = source
                    setProgress(ReleaseWorkData.progressData(source, 0, 0))
                    setForeground(ReleaseDownloadNotification.notificationInfo(applicationContext, 0, 0, source = source))
                },
            )
            Result.success(
                ReleaseWorkData.successData(release.copy(source = downloaded.source), downloaded.file),
            )
        }.getOrElse { error -> Result.failure(ReleaseWorkData.workDataOfError(error)) }
    }

    companion object {
        const val UNIQUE_WORK = "release-apk-download"
        const val CHANNEL_ID = ReleaseDownloadNotification.CHANNEL_ID
        const val NOTIFICATION_ID = ReleaseDownloadNotification.NOTIFICATION_ID
        const val KEY_TAG = ReleaseWorkData.KEY_TAG
        const val KEY_VERSION = ReleaseWorkData.KEY_VERSION
        const val KEY_VERSION_CODE = ReleaseWorkData.KEY_VERSION_CODE
        const val KEY_SOURCE = ReleaseWorkData.KEY_SOURCE
        const val KEY_NOTES = ReleaseWorkData.KEY_NOTES
        const val KEY_URL = ReleaseWorkData.KEY_URL
        const val KEY_URLS = ReleaseWorkData.KEY_URLS
        const val KEY_SIZE = ReleaseWorkData.KEY_SIZE
        const val KEY_SHA256 = ReleaseWorkData.KEY_SHA256
        const val KEY_FILE = ReleaseWorkData.KEY_FILE
        const val KEY_ERROR = ReleaseWorkData.KEY_ERROR
        const val KEY_DOWNLOADED = ReleaseWorkData.KEY_DOWNLOADED

        fun input(release: GitHubReleaseUpdater.Release): Data = ReleaseWorkData.input(release)

        fun releaseFrom(data: Data): GitHubReleaseUpdater.Release = ReleaseWorkData.releaseFrom(data)
    }
}
