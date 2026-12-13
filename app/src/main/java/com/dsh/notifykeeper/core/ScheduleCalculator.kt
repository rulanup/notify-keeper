package com.dsh.notifykeeper.core

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 定时计算：每日拉取时间点与展示格式化。纯 Kotlin 实现，便于单元测试。
 */
object ScheduleCalculator {
    private val DISPLAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    /**
     * 从 [nowMillis] 起，取触发时刻所在钟点的下一个未来时刻。
     */
    fun nextDailyOccurrence(nowMillis: Long, triggerMillis: Long, zone: ZoneId): Long {
        val now = Instant.ofEpochMilli(nowMillis)
        val timeOfDay = Instant.ofEpochMilli(triggerMillis).atZone(zone).toLocalTime()
        var candidate = now.atZone(zone).toLocalDate().atTime(timeOfDay).atZone(zone)
        if (!candidate.toInstant().isAfter(now)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    /** 首次触发时间：今天的该时刻若已过，则顺延到明天。 */
    fun firstTriggerAt(
        time: LocalTime,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val now = Instant.ofEpochMilli(nowMillis)
        var candidate = now.atZone(zone).toLocalDate().atTime(time).atZone(zone)
        if (!candidate.toInstant().isAfter(now)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun formatDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DISPLAY_FORMAT.withZone(zone).format(Instant.ofEpochMilli(millis))
}
