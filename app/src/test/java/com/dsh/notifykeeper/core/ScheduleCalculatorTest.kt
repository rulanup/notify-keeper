package com.dsh.notifykeeper.core

import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals

class ScheduleCalculatorTest {
    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun millis(date: String, time: String): Long =
        LocalDateTime.parse(date + "T" + time + ":00").atZone(zone).toInstant().toEpochMilli()

    @Test
    fun 今天该时刻已过则顺延到明天() {
        val trigger = ScheduleCalculator.firstTriggerAt(
            LocalTime.of(9, 0),
            millis("2026-12-13", "20:00"),
            zone,
        )
        assertEquals(millis("2026-12-14", "09:00"), trigger)
    }

    @Test
    fun 今天该时刻未到则取今天() {
        val trigger = ScheduleCalculator.firstTriggerAt(
            LocalTime.of(9, 0),
            millis("2026-12-13", "08:00"),
            zone,
        )
        assertEquals(millis("2026-12-13", "09:00"), trigger)
    }

    @Test
    fun 每日重复在当日时间已过时顺延到次日() {
        val next = ScheduleCalculator.nextDailyOccurrence(
            millis("2026-12-13", "10:00"),
            millis("2026-12-13", "09:00"),
            zone,
        )
        assertEquals(millis("2026-12-14", "09:00"), next)
    }

    @Test
    fun 每日重复在当日时间未到时保持当天() {
        val next = ScheduleCalculator.nextDailyOccurrence(
            millis("2026-12-13", "08:00"),
            millis("2026-12-13", "09:00"),
            zone,
        )
        assertEquals(millis("2026-12-13", "09:00"), next)
    }
}
