package com.proofalarm.domain.verification

import org.junit.Assert.assertEquals
import org.junit.Test

class SquatCounterTest {
    @Test fun countsOnlyFullDownAndReturnToStandingCycles() {
        val counter = SquatCounter()
        listOf(175.0, 120.0, 95.0, 105.0, 150.0, 170.0, 100.0, 90.0, 160.0)
            .forEach(counter::observe)
        assertEquals(2, counter.count)
    }

    @Test fun doesNotCountAnIncompleteSquatOrDuplicateStandingFrames() {
        val counter = SquatCounter()
        listOf(175.0, 90.0, 120.0, 175.0, 175.0, 160.0)
            .forEach(counter::observe)
        assertEquals(1, counter.count)
    }

    @Test fun shallowBendDoesNotCount() {
        val counter = SquatCounter()
        listOf(175.0, 130.0, 120.0, 170.0)
            .forEach(counter::observe)
        assertEquals(0, counter.count)
    }
}

