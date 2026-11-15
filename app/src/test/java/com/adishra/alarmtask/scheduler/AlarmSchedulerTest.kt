package com.adishra.alarmtask.scheduler

import com.adishra.alarmtask.data.AlarmEntity
import com.adishra.alarmtask.data.RepeatType
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmSchedulerTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    // 15 Nov 2026 is a Sunday.
    private fun at(day: Int, h: Int, m: Int, nanos: Int = 0) = ZonedDateTime.of(2026, 11, day, h, m, 0, nanos, zone)
    private fun ms(z: ZonedDateTime) = z.toInstant().toEpochMilli()
    private fun alarm(repeat: RepeatType = RepeatType.NONE, days: List<Int> = emptyList()) =
        AlarmEntity(hour = 7, minute = 0, taskName = "t", repeatType = repeat, selectedDays = days)

    @Test fun onceLaterToday() =
        assertEquals(ms(at(15, 7, 0)), AlarmScheduler.nextTriggerMillis(alarm(), at(15, 6, 59)))

    @Test fun onceAlreadyPassedGoesToTomorrow() =
        assertEquals(ms(at(16, 7, 0)), AlarmScheduler.nextTriggerMillis(alarm(), at(15, 7, 30)))

    @Test fun dailyJustAfterFiringGoesToTomorrow() =
        assertEquals(ms(at(16, 7, 0)), AlarmScheduler.nextTriggerMillis(alarm(RepeatType.DAILY), at(15, 7, 0, 200_000_000)))

    @Test fun weeklyPicksNextSelectedDay() = // Mon(1) + Wed(3), now is Sunday
        assertEquals(ms(at(16, 7, 0)), AlarmScheduler.nextTriggerMillis(alarm(RepeatType.WEEKLY, listOf(1, 3)), at(15, 6, 59)))

    @Test fun weeklySameDayAfterFiringGoesToNextWeek() = // Sunday(7) only
        assertEquals(ms(at(22, 7, 0)), AlarmScheduler.nextTriggerMillis(alarm(RepeatType.WEEKLY, listOf(7)), at(15, 7, 0, 200_000_000)))

    @Test fun weeklyWithoutDaysHasNoTrigger() =
        assertNull(AlarmScheduler.nextTriggerMillis(alarm(RepeatType.WEEKLY), at(15, 6, 59)))
}
