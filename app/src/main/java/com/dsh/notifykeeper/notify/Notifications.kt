package com.dsh.notifykeeper.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dsh.notifykeeper.R
import com.dsh.notifykeeper.core.Brief
import com.dsh.notifykeeper.ui.MainActivity

/** 通知渠道与通知发送。 */
object Notifications {
    const val CHANNEL_ID = "daily_brief"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_desc)
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** 推送简报通知：标题为总览，正文为编号要点，展开看完整简报。 */
    fun postBrief(context: Context, brief: Brief) {
        if (!canPost(context)) return

        val contentIntent = PendingIntent.getActivity(
            context,
            brief.fingerprint().hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val body = brief.notificationBody(pointCount = 3)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(brief.text.ifBlank { context.getString(R.string.notification_default_title) })
            .setContentText(brief.orderedPoints.firstOrNull()?.text ?: body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(brief.notificationExpanded()))
            .setSubText(brief.date)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(brief.fingerprint().hashCode(), notification) }
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
