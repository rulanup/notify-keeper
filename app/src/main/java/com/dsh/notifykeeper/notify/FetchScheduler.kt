package com.dsh.notifykeeper.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.core.ScheduleCalculator
import com.dsh.notifykeeper.ui.MainActivity
import java.time.LocalTime
import java.time.ZoneId

/** 每天在配置的时间点触发一次拉取。 */
object FetchScheduler {
    const val ACTION_FETCH = "com.dsh.notifykeeper.action.FETCH_REPORT"

    fun scheduleNext(context: Context, config: AppConfig) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = ScheduleCalculator.firstTriggerAt(
            time = LocalTime.of(config.notifyHour, config.notifyMinute),
            nowMillis = System.currentTimeMillis(),
            zone = ZoneId.systemDefault(),
        )
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt, showIntent),
            fetchPendingIntent(context),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(fetchPendingIntent(context))
    }

    private fun fetchPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, FetchReceiver::class.java).setAction(ACTION_FETCH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
