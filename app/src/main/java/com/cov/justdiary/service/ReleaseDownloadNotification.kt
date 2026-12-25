package com.cov.justdiary.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import com.cov.justdiary.R
import com.cov.justdiary.app.LaunchIntent
import com.cov.justdiary.app.MainActivity

internal object ReleaseDownloadNotification {
    const val CHANNEL_ID = "release_downloads"
    const val NOTIFICATION_ID = 7301

    fun ensureChannel(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, appContext.getString(R.string.update_channel_name), NotificationManager.IMPORTANCE_LOW))
    }

    fun notificationInfo(
        context: Context,
        percent: Int,
        downloaded: Long,
        total: Long = 0L,
        source: UpdateSource? = null,
    ): ForegroundInfo {
        val appContext = context.applicationContext
        val progressText = if (total > 0) "$percent% · ${formatBytes(downloaded)} / ${formatBytes(total)}" else appContext.getString(R.string.update_downloading)
        val text = if (source != null) {
            "${appContext.getString(R.string.update_source_line, sourceLabel(appContext, source))} · $progressText"
        } else {
            progressText
        }
        val open = PendingIntent.getActivity(appContext, NOTIFICATION_ID, Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LaunchIntent.EXTRA_OPEN_SETTINGS, true)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(appContext.getString(R.string.update_downloading))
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

    private fun sourceLabel(context: Context, source: UpdateSource): String = context.getString(
        when (source) {
            UpdateSource.MIRROR -> R.string.update_source_mirror
            UpdateSource.GITHUB -> R.string.update_source_github
        },
    )

    private fun formatBytes(value: Long): String = if (value < 1024) "$value B" else "%.1f MB".format(value / 1024.0 / 1024.0)
}
