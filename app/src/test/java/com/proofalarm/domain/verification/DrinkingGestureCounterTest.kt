package com.proofalarm.domain.verification

import org.junit.Assert.assertEquals
import org.junit.Test

class DrinkingGestureCounterTest {
    @Test fun requiresAwayNearNearAwayMotionForACompleteGesture() {
        val counter = DrinkingGestureCounter()
        listOf(false, true, true, false).forEach(counter::observe)
        assertEquals(1, counter.count)
    }

    @Test fun aBriefHandRaiseDoesNotCount() {
        val counter = DrinkingGestureCounter()
        listOf(false, true, false).forEach(counter::observe)
        assertEquals(0, counter.count)
    }

    @Test fun repeatedCompleteGesturesAreCounted() {
        val counter = DrinkingGestureCounter()
        listOf(false, true, true, false, true, true, false).forEach(counter::observe)
        assertEquals(2, counter.count)
    }
}

