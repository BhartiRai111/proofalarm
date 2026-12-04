package com.proofalarm.domain.repository

import com.proofalarm.domain.model.ProofRecord
import kotlinx.coroutines.flow.Flow

interface ProofRepository {
    fun observeForSession(sessionId: Long): Flow<List<ProofRecord>>
    suspend fun submitEvidence(sessionId: Long, relativeMediaPath: String, mediaType: String): Long
    suspend fun deleteEvidence(proofId: Long)
    suspend fun deleteEvidenceForAlarm(alarmId: Long)
}
