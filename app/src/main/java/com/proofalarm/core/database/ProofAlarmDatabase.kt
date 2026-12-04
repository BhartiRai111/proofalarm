package com.proofalarm.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AlarmEntity::class, TaskSessionEntity::class, ProofRecordEntity::class, DailyStatisticsEntity::class],
    version = 2,
    exportSchema = true
)
abstract class ProofAlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun taskSessionDao(): TaskSessionDao
    abstract fun proofRecordDao(): ProofRecordDao
}
