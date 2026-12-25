package com.cov.justdiary.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cov.justdiary.R
import com.cov.justdiary.app.MainActivity

internal object ReminderNotifier {
    const val CHANNEL_ID = "just_diary_reminder"

    /** 通知 / 动作共用的 PendingIntent requestCode。 */
    private const val REQUEST_OPEN_TODAY = 7

    fun ensureChannel(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = appContext.getString(R.string.reminder_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        val appContext = context.applicationContext
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
    }

    fun notifyReminder(context: Context) {
        NotificationManagerCompat.from(context)
            .notify(ReminderSchedule.IDENTIFIER.hashCode(), buildReminderNotification(context))
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(ReminderSchedule.IDENTIFIER.hashCode())
    }

    fun buildReminderNotification(context: Context): android.app.Notification {
        val appContext = context.applicationContext
        val pending = PendingIntent.getActivity(
            appContext,
            REQUEST_OPEN_TODAY,
            Intent(Intent.ACTION_VIEW, Uri.parse("justdiary://editor"), appContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val writeLabel = appContext.getString(R.string.reminder_action_write)

        return NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(appContext, R.color.ic_launcher_background))
            .setContentTitle(appContext.getString(R.string.reminder_title))
            .setContentText(appContext.getString(R.string.reminder_content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .addAction(R.drawable.ic_notification, writeLabel, pending)
            .build()
    }
}
