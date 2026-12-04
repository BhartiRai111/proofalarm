package com.proofalarm.domain

import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import com.proofalarm.domain.usecase.ObserveAlarmsUseCase
import com.proofalarm.domain.usecase.completionPercent
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardProgressTest {
    @Test fun emptyDayHasZeroProgress() {
        assertEquals(0, completionPercent(0, 0))
    }

    @Test fun progressIsClampedToValidTaskRange() {
        assertEquals(50, completionPercent(1, 2))
        assertEquals(100, completionPercent(4, 2))
        assertEquals(0, completionPercent(-1, 2))
    }

    @Test fun observeAlarmsUseCaseEmitsRepositoryData() = runTest {
        val expected = listOf(Alarm(1, "Water", "WATER", "09:00", "DAILY", emptySet(), true, "VIDEO"))
        val repository = mockk<AlarmRepository>()
        every { repository.observeAlarms() } returns flowOf(expected)

        assertEquals(expected, ObserveAlarmsUseCase(repository)().first())
    }
}
