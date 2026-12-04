package com.proofalarm.domain.repository

import com.proofalarm.domain.model.Alarm
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun observeAlarms(): Flow<List<Alarm>>
    suspend fun getAlarm(id: Long): Alarm?
    suspend fun saveAlarm(alarm: Alarm): Long
    suspend fun deleteAlarm(id: Long)
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
