package com.proofalarm.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "daily_statistics", indices = [Index(value = ["dateEpochDay"], unique = true)])
data class DailyStatisticsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val totalTasks: Int,
    val completedTasks: Int,
    val missedTasks: Int,
    val completionRate: Float
)
