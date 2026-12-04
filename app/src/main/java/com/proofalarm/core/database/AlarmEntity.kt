package com.proofalarm.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "alarms", indices = [Index("enabled"), Index("scheduledTime")])
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    /** Local wall-clock time in HH:mm format. */
    val scheduledTime: String,
    val repeatType: String,
    /** Comma-separated ISO weekday numbers (1=Monday .. 7=Sunday). */
    val repeatDays: String = "",
    val enabled: Boolean = true,
    val validationType: String,
    val validationConfig: String = "{}",
    val soundUri: String = "default",
    val voiceAnnouncements: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
