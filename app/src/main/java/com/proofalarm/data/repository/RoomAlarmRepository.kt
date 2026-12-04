package com.proofalarm.data.repository

import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.AlarmEntity
import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAlarmRepository @Inject constructor(private val alarmDao: AlarmDao) : AlarmRepository {
    override fun observeAlarms(): Flow<List<Alarm>> = alarmDao.observeAll().map { rows -> rows.map(AlarmEntity::toDomain) }
}

private fun AlarmEntity.toDomain() = Alarm(
    id = id,
    title = title,
    category = category,
    scheduledTime = scheduledTime,
    repeatType = repeatType,
    repeatDays = repeatDays.split(',').mapNotNull(String::toIntOrNull).toSet(),
    enabled = enabled,
    validationType = validationType
)
