package com.proofalarm.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "proof_records",
    foreignKeys = [ForeignKey(entity = TaskSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("verificationStatus")]
)
data class ProofRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Relative path inside app-private files; never a public media URI. */
    val mediaPath: String,
    val mediaType: String,
    val capturedAt: Long,
    val verificationStatus: String,
    val confidence: Float? = null,
    val detectedCount: Int? = null,
    val verificationDetails: String = ""
)
