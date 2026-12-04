package com.proofalarm.domain.model

data class ProofRecord(
    val id: Long,
    val sessionId: Long,
    val mediaPath: String,
    val mediaType: String,
    val capturedAt: Long,
    val verificationStatus: String
)
