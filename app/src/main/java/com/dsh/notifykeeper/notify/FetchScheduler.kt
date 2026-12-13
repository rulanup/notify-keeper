package com.dsh.notifykeeper.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.core.ScheduleCalculator
import com.dsh.notifykeeper.ui.MainActivity
import java.time.LocalTime
import java.time.ZoneId

/** 每天在配置的时间点触发一次拉取。 */
object FetchScheduler {
    const val ACTION_FETCH = "com.dsh.notifykeeper.action.FETCH_REPORT"
    private const val TAG = "FetchScheduler"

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
        val operation = fetchPendingIntent(context)

        // setAlarmClock 属于用户可见闹钟，但在部分设备/系统版本上会因缺少精确闹钟权限抛
        // SecurityException；这里做降级，保证不会因为排程失败而让 App 崩溃。
        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                operation,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "setAlarmClock 无权限，降级为 setAndAllowWhileIdle", e)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }.onFailure { Log.w(TAG, "设置闹钟失败", it) }
        } catch (e: Exception) {
            Log.w(TAG, "设置闹钟失败", e)
        }
    }

    fun cancel(context: Context) {
        runCatching {
            context.getSystemService(AlarmManager::class.java)?.cancel(fetchPendingIntent(context))
        }
    }

    private fun fetchPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, FetchReceiver::class.java).setAction(ACTION_FETCH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
