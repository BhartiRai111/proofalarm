package com.proofalarm.alarm

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmRingTimingTest {
    @Test fun serviceRestartPreservesOriginalRingStart() {
        assertEquals(1_000L, AlarmRingTiming.startForSession(8L, 8L, 1_000L, 50_000L))
    }

    @Test fun newSessionStartsAFreshRingWindow() {
        assertEquals(50_000L, AlarmRingTiming.startForSession(8L, 9L, 1_000L, 50_000L))
    }

    @Test fun staleElapsedTimeAfterRebootStartsFreshWindow() {
        assertEquals(5L, AlarmRingTiming.startForSession(8L, 8L, 10L, 5L))
    }

    @Test fun remainingTimeReachesZeroAndNeverBecomesNegative() {
        assertEquals(500L, AlarmRingTiming.remainingMillis(1_000L, 1_500L, 1_000L))
        assertEquals(0L, AlarmRingTiming.remainingMillis(1_000L, 3_000L, 1_000L))
    }

    @Test fun staleStopCannotStopANewerActiveSession() {
        assertEquals(true, AlarmRingTiming.isActiveSession(8L, 8L))
        assertEquals(false, AlarmRingTiming.isActiveSession(9L, 8L))
        assertEquals(false, AlarmRingTiming.isActiveSession(9L, -1L))
    }
}

