package com.proofalarm.domain.verification

import javax.inject.Inject

class JumpVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = unsupported("Jump verification is not supported yet.")
}
class WaterVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = unsupported("Water-drinking verification is not supported yet.")
}
class FoodVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = unsupported("Food verification is not supported yet.")
}
class GymVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = unsupported("Gym attendance verification is not supported yet.")
}
class StudyVerification @Inject constructor() : ActivityVerifier {
    override suspend fun verify(request: VerificationRequest) = unsupported("Study verification is not supported yet.")
}
private fun unsupported(message: String) = VerificationResult(VerificationStatus.ERROR, details = "$message The alarm remains active.")

