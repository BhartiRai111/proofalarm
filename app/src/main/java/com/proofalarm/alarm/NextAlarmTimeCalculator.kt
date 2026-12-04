package com.proofalarm.alarm

import com.proofalarm.domain.model.Alarm
import java.time.LocalDateTime
import java.time.LocalTime

object NextAlarmTimeCalculator {
    fun next(alarm: Alarm, now: LocalDateTime): LocalDateTime? {
        val time = LocalTime.parse(alarm.scheduledTime)
        return when (alarm.repeatType) {
            "Once" -> (0..1).asSequence().map { now.toLocalDate().plusDays(it.toLong()).atTime(time) }
                .first { it.isAfter(now) }
            "Daily" -> (0..1).asSequence().map { now.toLocalDate().plusDays(it.toLong()).atTime(time) }
                .firstOrNull { it.isAfter(now) }
            else -> {
                val days = if (alarm.repeatType == "Weekly") alarm.repeatDays.ifEmpty { setOf(now.dayOfWeek.value) }
                    else alarm.repeatDays
                (0..7).asSequence().map { now.toLocalDate().plusDays(it.toLong()).atTime(time) }
                    .firstOrNull { it.isAfter(now) && it.dayOfWeek.value in days }
            }
        }
    }
}
