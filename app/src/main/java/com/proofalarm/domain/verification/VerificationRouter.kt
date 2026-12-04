package com.proofalarm.domain.verification

import javax.inject.Inject

class VerificationRouter @Inject constructor(
    private val squat: SquatVerification,
    private val jump: JumpVerification,
    private val water: WaterVerification,
    private val food: FoodVerification,
    private val gym: GymVerification,
    private val study: StudyVerification
) : VerificationEngine {
    override suspend fun verify(request: VerificationRequest): VerificationResult {
        if (!request.hasValidConfidenceThreshold()) return VerificationResult(
            VerificationStatus.ERROR,
            details = "Confidence threshold must be between 0% and 100%. The alarm remains active."
        )
        val activity = request.activity.lowercase()
        return when {
            "jump" in activity -> jump.verify(request)
            "water" in activity || "drink" in activity -> water.verify(request)
            "food" in activity || "breakfast" in activity || "lunch" in activity || "dinner" in activity -> food.verify(request)
            "gym" in activity -> gym.verify(request)
            "study" in activity -> study.verify(request)
            request.mediaType != "VIDEO" -> VerificationResult(VerificationStatus.ERROR, details = "This activity requires a video. The alarm remains active.")
            else -> squat.verify(request)
        }
    }
}

