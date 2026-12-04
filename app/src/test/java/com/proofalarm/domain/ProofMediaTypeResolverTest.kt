package com.proofalarm.domain

import com.proofalarm.domain.model.ProofMediaTypeResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class ProofMediaTypeResolverTest {
    @Test fun movementTasksUseVideoByDefault() {
        assertEquals(ProofMediaTypeResolver.VIDEO, ProofMediaTypeResolver.resolve("Wake Up", "{}"))
        assertEquals(ProofMediaTypeResolver.VIDEO, ProofMediaTypeResolver.resolve("Exercise", "{}"))
        assertEquals(ProofMediaTypeResolver.VIDEO, ProofMediaTypeResolver.resolve("Drink Water", "{}"))
    }

    @Test fun foodAndSetupTasksUsePhotoByDefault() {
        assertEquals(ProofMediaTypeResolver.PHOTO, ProofMediaTypeResolver.resolve("Breakfast", "{}"))
        assertEquals(ProofMediaTypeResolver.PHOTO, ProofMediaTypeResolver.resolve("Study", "{}"))
    }

    @Test fun explicitActivityConfigurationTakesPrecedence() {
        assertEquals(ProofMediaTypeResolver.PHOTO, ProofMediaTypeResolver.resolve("Wake Up", "{\"media\":\"photo\"}"))
    }

    @Test fun confirmationActivitiesDoNotOpenCamera() {
        assertEquals(ProofMediaTypeResolver.CHECK_IN, ProofMediaTypeResolver.resolve("Sleep", "{\"type\":\"bedtime_confirmation\"}"))
    }
}
