package com.proofalarm.domain.verification

import javax.inject.Inject

class JumpVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = VerificationResult(
        VerificationStatus.ERROR,
        details = "Jump verification is not supported yet. The alarm remains active."
    )
}

