package com.proofalarm.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.proofalarm.core.database.ProofAlarmDatabase
import com.proofalarm.core.database.ProofRecordDao
import com.proofalarm.core.database.ProofRecordEntity
import com.proofalarm.core.database.TaskSessionDao
import com.proofalarm.domain.model.ProofRecord
import com.proofalarm.domain.repository.ProofRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProofRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ProofAlarmDatabase,
    private val proofDao: ProofRecordDao,
    private val sessionDao: TaskSessionDao
) : ProofRepository {
    override fun observeForSession(sessionId: Long): Flow<List<ProofRecord>> =
        proofDao.observeForSession(sessionId).map { records -> records.map { it.toDomain() } }

    override suspend fun submitEvidence(sessionId: Long, relativeMediaPath: String, mediaType: String): Long {
        require(mediaType in setOf(MEDIA_PHOTO, MEDIA_VIDEO)) { "Unsupported proof media type" }
        val session = sessionDao.getById(sessionId) ?: throw IOException("This alarm session is no longer available")
        require(session.status != "EMERGENCY_DISMISSED") { "This alarm was emergency-dismissed" }
        val mediaFile = resolvePrivateProofFile(relativeMediaPath)
        require(mediaFile.isFile && mediaFile.length() > 0L) { "Captured proof file is missing or empty" }
        val now = System.currentTimeMillis()
        return database.withTransaction {
            val id = proofDao.insert(
                ProofRecordEntity(
                    sessionId = sessionId,
                    mediaPath = relativeMediaPath,
                    mediaType = mediaType,
                    capturedAt = now,
                    verificationStatus = STATUS_PENDING,
                    verificationDetails = "Captured locally. Verification is not available until Phase 4."
                )
            )
            sessionDao.recordAttempt(sessionId, "PROOF_SUBMITTED")
            id
        }
    }

    override suspend fun deleteEvidence(proofId: Long) {
        val record = proofDao.getById(proofId) ?: return
        deletePrivateProofFile(record.mediaPath)
        database.withTransaction { proofDao.deleteById(proofId) }
    }

    override suspend fun deleteEvidenceForAlarm(alarmId: Long) {
        val records = proofDao.getForAlarm(alarmId)
        records.forEach { deletePrivateProofFile(it.mediaPath) }
        database.withTransaction { proofDao.deleteForAlarm(alarmId) }
    }

    private fun resolvePrivateProofFile(relativeMediaPath: String): File {
        val proofsDirectory = File(context.filesDir, PROOFS_DIRECTORY).canonicalFile
        val mediaFile = File(context.filesDir, relativeMediaPath).canonicalFile
        require(mediaFile.path.startsWith(proofsDirectory.path + File.separator)) { "Proof files must stay in private app storage" }
        return mediaFile
    }

    private fun deletePrivateProofFile(relativeMediaPath: String) {
        val file = resolvePrivateProofFile(relativeMediaPath)
        if (file.exists() && !file.delete()) throw IOException("Could not delete the private proof file")
    }

    private fun ProofRecordEntity.toDomain() = ProofRecord(id, sessionId, mediaPath, mediaType, capturedAt, verificationStatus)

    companion object {
        const val MEDIA_PHOTO = "PHOTO"
        const val MEDIA_VIDEO = "VIDEO"
        const val STATUS_PENDING = "PENDING"
        const val PROOFS_DIRECTORY = "proofs"
    }
}
