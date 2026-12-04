package com.proofalarm.alarm

import com.proofalarm.domain.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class NextAlarmTimeCalculatorTest {
    private fun alarm(repeat: String, days: Set<Int> = emptySet()) = Alarm(
        id = 1, title = "Wake up", category = "Wake Up", scheduledTime = "07:00",
        repeatType = repeat, repeatDays = days, enabled = true, validationType = "Squats"
    )

    @Test fun onceAlarmMovesToTomorrowWhenTodaysTimeHasPassed() {
        assertEquals(LocalDateTime.parse("2026-12-05T07:00:00"), NextAlarmTimeCalculator.next(alarm("Once"), LocalDateTime.parse("2026-12-04T08:00:00")))
    }

    @Test fun dailyAlarmMovesToTomorrowAfterTimePasses() {
        assertEquals(LocalDateTime.parse("2026-12-05T07:00:00"), NextAlarmTimeCalculator.next(alarm("Daily"), LocalDateTime.parse("2026-12-04T08:00:00")))
    }

    @Test fun customDaysSelectsTheNextMatchingWeekday() {
        assertEquals(LocalDateTime.parse("2026-12-07T07:00:00"), NextAlarmTimeCalculator.next(alarm("Custom", setOf(1)), LocalDateTime.parse("2026-12-04T08:00:00")))
    }

    @Test fun weeklyRepeatUsesTheSelectedWeekday() {
        assertEquals(LocalDateTime.parse("2026-12-05T07:00:00"), NextAlarmTimeCalculator.next(alarm("Weekly", setOf(6)), LocalDateTime.parse("2026-12-04T08:00:00")))
    }

    @Test fun onceAlarmIncludesTodayWhenItsTimeIsStillAhead() {
        assertEquals(LocalDateTime.parse("2026-12-04T07:00:00"), NextAlarmTimeCalculator.next(alarm("Once"), LocalDateTime.parse("2026-12-04T06:59:00")))
    }
}
