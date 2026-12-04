package com.proofalarm.domain.verification

data class VerificationRequest(
    val mediaPath: String,
    val mediaType: String,
    val activity: String,
    val requiredCount: Int,
    val confidenceThreshold: Float = 0.65f
) {
    fun hasValidConfidenceThreshold(): Boolean = confidenceThreshold.isFinite() && confidenceThreshold in 0f..1f
}

enum class VerificationStatus { VERIFIED, REJECTED, LOW_CONFIDENCE, INVALID_MEDIA, PROCESSING, ERROR }

data class VerificationResult(
    val status: VerificationStatus,
    val confidence: Float? = null,
    val detectedCount: Int? = null,
    val details: String
)

interface VerificationEngine { suspend fun verify(request: VerificationRequest): VerificationResult }
interface ActivityVerifier { suspend fun verify(request: VerificationRequest): VerificationResult }

