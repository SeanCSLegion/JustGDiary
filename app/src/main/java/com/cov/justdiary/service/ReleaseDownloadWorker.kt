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
import java.io.File

/** Long-running, uniquely enqueued release download that survives UI and Activity recreation. */
class ReleaseDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val release = runCatching { releaseFrom(inputData) }
            .getOrElse { return Result.failure(workDataOfError(it)) }
        ensureChannel()
        setForeground(notificationInfo(0, 0, source = release.source))
        var activeSource: UpdateSource? = release.source
        return runCatching {
            val downloaded = GitHubReleaseUpdater(applicationContext).downloadAndVerify(
                release = release,
                onProgress = { downloaded, total ->
                    val percent = if (total > 0) (downloaded * 100 / total).toInt().coerceIn(0, 100) else 0
                    setProgress(progressData(activeSource, downloaded, total))
                    setForeground(notificationInfo(percent, downloaded, total, activeSource))
                },
                onSource = { source ->
                    activeSource = source
                    setProgress(progressData(source, 0, 0))
                    setForeground(notificationInfo(0, 0, source = source))
                },
            )
            Result.success(
                baseData(release.copy(source = downloaded.source))
                    .putString(KEY_FILE, downloaded.file.absolutePath)
                    .build(),
            )
        }.getOrElse { error -> Result.failure(workDataOfError(error)) }
    }

    private fun ensureChannel() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, applicationContext.getString(R.string.update_channel_name), NotificationManager.IMPORTANCE_LOW))
    }

    private fun progressData(source: UpdateSource?, downloaded: Long, total: Long): Data {
        val builder = Data.Builder().putLong(KEY_DOWNLOADED, downloaded).putLong(KEY_SIZE, total)
        if (source != null) builder.putString(KEY_SOURCE, source.name)
        return builder.build()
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

    private fun workDataOfError(error: Throwable) = Data.Builder().putString(KEY_ERROR, error.message ?: "APK verification failed").build()

    companion object {
        const val UNIQUE_WORK = "release-apk-download"
        const val CHANNEL_ID = "release_downloads"
        const val NOTIFICATION_ID = 7301
        const val KEY_TAG = "tag"
        const val KEY_VERSION = "version"
        const val KEY_VERSION_CODE = "version_code"
        const val KEY_SOURCE = "source"
        const val KEY_NOTES = "notes"
        const val KEY_URL = "url"
        const val KEY_URLS = "urls"
        const val KEY_SIZE = "size"
        const val KEY_SHA256 = "sha256"
        const val KEY_FILE = "file"
        const val KEY_ERROR = "error"
        const val KEY_DOWNLOADED = "downloaded"

        fun input(release: GitHubReleaseUpdater.Release): Data = baseData(release).build()

        private fun baseData(release: GitHubReleaseUpdater.Release): Data.Builder = Data.Builder()
            .putString(KEY_TAG, release.tag).putString(KEY_VERSION, release.versionName)
            .putString(KEY_NOTES, release.notes).putString(KEY_URL, release.downloadUrls.firstOrNull())
            .putStringArray(KEY_URLS, release.downloadUrls.toTypedArray())
            .putLong(KEY_VERSION_CODE, release.versionCode ?: 0L)
            .putString(KEY_SOURCE, release.source.name)
            .putLong(KEY_SIZE, release.expectedSize).putString(KEY_SHA256, release.sha256)

        /** Reads both current URL lists and pre-mirror work items that only carry KEY_URL. */
        fun releaseFrom(data: Data): GitHubReleaseUpdater.Release {
            val urls = data.getStringArray(KEY_URLS)?.filter { it.isNotBlank() }.orEmpty()
                .ifEmpty { listOfNotNull(data.getString(KEY_URL)?.takeIf { it.isNotBlank() }) }
            require(urls.isNotEmpty()) { "Missing download URL" }
            return GitHubReleaseUpdater.Release(
                tag = data.getString(KEY_TAG) ?: error("Missing release tag"),
                versionName = data.getString(KEY_VERSION) ?: error("Missing version"),
                notes = data.getString(KEY_NOTES).orEmpty(),
                downloadUrls = urls,
                expectedSize = data.getLong(KEY_SIZE, 0L),
                sha256 = data.getString(KEY_SHA256),
                source = data.getString(KEY_SOURCE)?.let { name ->
                    UpdateSource.entries.firstOrNull { it.name == name }
                } ?: UpdateSource.GITHUB,
                versionCode = data.getLong(KEY_VERSION_CODE, 0L).takeIf { it > 0 },
            )
        }
    }
}
