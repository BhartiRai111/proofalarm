package com.proofalarm.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_sessions",
    foreignKeys = [ForeignKey(entity = AlarmEntity::class, parentColumns = ["id"], childColumns = ["alarmId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("alarmId"), Index("scheduledAt"), Index("status")]
)
data class TaskSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val scheduledAt: Long,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val status: String,
    val attempts: Int = 0
)
