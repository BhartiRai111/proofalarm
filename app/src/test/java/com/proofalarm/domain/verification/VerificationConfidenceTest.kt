package com.proofalarm.domain.verification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationConfidenceTest {
    private fun request(threshold: Float) = VerificationRequest("proof", "PHOTO", "Study", 1, threshold)

    @Test fun acceptsInclusiveThresholdRange() {
        assertTrue(request(0f).hasValidConfidenceThreshold())
        assertTrue(request(0.65f).hasValidConfidenceThreshold())
        assertTrue(request(1f).hasValidConfidenceThreshold())
    }

    @Test fun rejectsOutOfRangeAndNanThresholds() {
        assertFalse(request(-0.01f).hasValidConfidenceThreshold())
        assertFalse(request(1.01f).hasValidConfidenceThreshold())
        assertFalse(request(Float.NaN).hasValidConfidenceThreshold())
    }
}

