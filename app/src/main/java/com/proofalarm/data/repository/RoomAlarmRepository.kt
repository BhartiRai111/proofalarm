package com.proofalarm.data.repository

import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.AlarmEntity
import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomAlarmRepository @Inject constructor(private val alarmDao: AlarmDao) : AlarmRepository {
    override fun observeAlarms(): Flow<List<Alarm>> = alarmDao.observeAll().map { rows -> rows.map(AlarmEntity::toDomainModel) }

    override suspend fun getAlarm(id: Long): Alarm? = alarmDao.getById(id)?.toDomainModel()

    override suspend fun saveAlarm(alarm: Alarm): Long {
        val row = alarm.toEntity()
        if (alarm.id == 0L) return alarmDao.insert(row)
        val existing = alarmDao.getById(alarm.id) ?: return alarmDao.insert(row.copy(id = 0))
        alarmDao.update(row.copy(createdAt = existing.createdAt, updatedAt = System.currentTimeMillis()))
        return alarm.id
    }

    override suspend fun deleteAlarm(id: Long) { alarmDao.getById(id)?.let { alarmDao.delete(it) } }

    override suspend fun setEnabled(id: Long, enabled: Boolean) = alarmDao.setEnabled(id, enabled)
}

fun AlarmEntity.toDomainModel() = Alarm(
    id = id,
    title = title,
    category = category,
    scheduledTime = scheduledTime,
    repeatType = repeatType,
    repeatDays = repeatDays.split(',').mapNotNull(String::toIntOrNull).toSet(),
    enabled = enabled,
    validationType = validationType,
    validationConfig = validationConfig,
    soundUri = soundUri,
    voiceAnnouncements = voiceAnnouncements
)

private fun Alarm.toEntity() = AlarmEntity(
    id = id, title = title, category = category, scheduledTime = scheduledTime,
    repeatType = repeatType, repeatDays = repeatDays.sorted().joinToString(","),
    enabled = enabled, validationType = validationType, validationConfig = validationConfig,
    soundUri = soundUri, voiceAnnouncements = voiceAnnouncements
)
