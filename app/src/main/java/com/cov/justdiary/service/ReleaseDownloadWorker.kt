package com.cov.justdiary.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.cov.justdiary.R
import com.cov.justdiary.app.MainActivity
import com.cov.justdiary.app.LaunchIntent

/** Long-running, uniquely enqueued release download that survives UI and Activity recreation. */
class ReleaseDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val release = runCatching { ReleaseWorkData.releaseFrom(inputData) }
            .getOrElse { return Result.failure(ReleaseWorkData.workDataOfError(it)) }
        ensureChannel()
        setForeground(notificationInfo(0, 0, source = release.source))
        var activeSource: UpdateSource? = release.source
        return runCatching {
            val downloaded = GitHubReleaseUpdater(applicationContext).downloadAndVerify(
                release = release,
                onProgress = { downloaded, total ->
                    val percent = if (total > 0) (downloaded * 100 / total).toInt().coerceIn(0, 100) else 0
                    setProgress(ReleaseWorkData.progressData(activeSource, downloaded, total))
                    setForeground(notificationInfo(percent, downloaded, total, activeSource))
                },
                onSource = { source ->
                    activeSource = source
                    setProgress(ReleaseWorkData.progressData(source, 0, 0))
                    setForeground(notificationInfo(0, 0, source = source))
                },
            )
            Result.success(
                ReleaseWorkData.successData(release.copy(source = downloaded.source), downloaded.file),
            )
        }.getOrElse { error -> Result.failure(ReleaseWorkData.workDataOfError(error)) }
    }

    private fun ensureChannel() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, applicationContext.getString(R.string.update_channel_name), NotificationManager.IMPORTANCE_LOW))
    }

    private fun notificationInfo(
        percent: Int,
        downloaded: Long,
        total: Long = 0L,
        source: UpdateSource? = null,
    ): ForegroundInfo {
        val progressText = if (total > 0) "$percent% · ${formatBytes(downloaded)} / ${formatBytes(total)}" else applicationContext.getString(R.string.update_downloading)
        val text = if (source != null) {
            "${applicationContext.getString(R.string.update_source_line, sourceLabel(source))} · $progressText"
        } else {
            progressText
        }
        val open = PendingIntent.getActivity(applicationContext, NOTIFICATION_ID, Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LaunchIntent.EXTRA_OPEN_SETTINGS, true)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.update_downloading))
            .setContentText(text)
            .setContentIntent(open)
            .setProgress(100, percent, total <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        // WorkManager posts this foreground notification. Without POST_NOTIFICATIONS it remains
        // available in system task management while in-app WorkInfo progress continues to update.
        // targetSdk 34+ 必须显式带上前台服务类型：两参构造传的是 TYPE_NONE，
        // Android 14+ 会抛 InvalidForegroundServiceTypeException 并杀掉进程。
        return ForegroundInfo(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun sourceLabel(source: UpdateSource): String = applicationContext.getString(
        when (source) {
            UpdateSource.MIRROR -> R.string.update_source_mirror
            UpdateSource.GITHUB -> R.string.update_source_github
        },
    )

    private fun formatBytes(value: Long): String = if (value < 1024) "$value B" else "%.1f MB".format(value / 1024.0 / 1024.0)

    companion object {
        const val UNIQUE_WORK = "release-apk-download"
        const val CHANNEL_ID = "release_downloads"
        const val NOTIFICATION_ID = 7301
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
