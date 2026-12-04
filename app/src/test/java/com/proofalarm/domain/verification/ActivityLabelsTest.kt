package com.proofalarm.domain.verification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityLabelsTest {
    @Test fun foodVerifierAcceptsFoodLabelsAndRejectsUnrelatedLabels() {
        assertTrue(ActivityLabels.FOOD.matches("meal"))
        assertTrue(ActivityLabels.FOOD.matches("fruit"))
        assertFalse(ActivityLabels.FOOD.matches("car"))
    }

    @Test fun gymAndStudyRequireTheirOwnVisualEvidence() {
        assertTrue(ActivityLabels.GYM.matches("dumbbell"))
        assertFalse(ActivityLabels.GYM.matches("book"))
        assertTrue(ActivityLabels.STUDY.matches("laptop"))
        assertFalse(ActivityLabels.STUDY.matches("plate"))
    }
}

