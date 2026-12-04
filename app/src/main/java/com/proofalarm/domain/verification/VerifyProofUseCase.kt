package com.proofalarm.domain.verification

import android.content.Context
import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.ProofRecordDao
import com.proofalarm.core.database.TaskSessionDao
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

class VerifyProofUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val proofDao: ProofRecordDao,
    private val sessionDao: TaskSessionDao,
    private val alarmDao: AlarmDao,
    private val engine: VerificationEngine
) {
    suspend operator fun invoke(proofId: Long): VerificationResult {
        proofDao.updateVerification(proofId, VerificationStatus.PROCESSING.name, null, null, "Pose analysis is running on this device.")
        val proof = proofDao.getById(proofId) ?: return VerificationResult(VerificationStatus.ERROR, details = "Proof record was not found.")
        val session = sessionDao.getById(proof.sessionId) ?: return save(proofId, VerificationResult(VerificationStatus.ERROR, details = "Alarm session was not found."))
        val alarm = alarmDao.getById(session.alarmId) ?: return save(proofId, VerificationResult(VerificationStatus.ERROR, details = "Alarm settings were not found."))
        val legacyJumpOption = "\"exercise\"\\s*:\\s*\"squat_or_jump\"".toRegex().containsMatchIn(alarm.validationConfig)
        val result = if (legacyJumpOption) {
            VerificationResult(VerificationStatus.ERROR, details = "This saved alarm allows squats or jumps. The current model only verifies squats; edit the alarm to require squats only. The alarm remains active.")
        } else {
            engine.verify(VerificationRequest(
                mediaPath = File(context.filesDir, proof.mediaPath).absolutePath,
                mediaType = proof.mediaType,
                activity = alarm.category,
                requiredCount = Regex("\"count\"\\s*:\\s*(\\d+)").find(alarm.validationConfig)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5
            ))
        }
        return save(proofId, result)
    }

    private suspend fun save(proofId: Long, result: VerificationResult): VerificationResult {
        proofDao.updateVerification(proofId, result.status.name, result.confidence, result.detectedCount, result.details)
        return result
    }
}

