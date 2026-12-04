package com.proofalarm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProofRecordDao {
    @Insert
    suspend fun insert(proof: ProofRecordEntity): Long

    @Query("SELECT * FROM proof_records WHERE sessionId = :sessionId ORDER BY capturedAt DESC")
    fun observeForSession(sessionId: Long): Flow<List<ProofRecordEntity>>

    @Query("SELECT * FROM proof_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProofRecordEntity?

    @Query("UPDATE proof_records SET verificationStatus = :status, confidence = :confidence, detectedCount = :detectedCount, verificationDetails = :details WHERE id = :id")
    suspend fun updateVerification(id: Long, status: String, confidence: Float?, detectedCount: Int?, details: String)

    @Query("SELECT proof_records.* FROM proof_records INNER JOIN task_sessions ON proof_records.sessionId = task_sessions.id WHERE task_sessions.alarmId = :alarmId")
    suspend fun getForAlarm(alarmId: Long): List<ProofRecordEntity>

    @Query("DELETE FROM proof_records WHERE sessionId IN (SELECT id FROM task_sessions WHERE alarmId = :alarmId)")
    suspend fun deleteForAlarm(alarmId: Long)

    @Query("DELETE FROM proof_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

