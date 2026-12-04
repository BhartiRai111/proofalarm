package com.proofalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.AlarmEntity
import com.proofalarm.app.MainActivity
import com.proofalarm.data.repository.toDomainModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmDao: AlarmDao
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun hasExactAlarmPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    suspend fun schedule(id: Long): Boolean {
        val alarm = alarmDao.getById(id) ?: return false
        return schedule(alarm)
    }

    suspend fun schedule(alarm: AlarmEntity): Boolean {
        cancel(alarm.id)
        if (!alarm.enabled || !hasExactAlarmPermission()) return !alarm.enabled
        val next = NextAlarmTimeCalculator.next(alarm.toDomainModel(), LocalDateTime.now()) ?: return false
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val operation = pendingIntent(alarm.id)
        val showIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
        return true
    }

    fun cancel(id: Long) { alarmManager.cancel(pendingIntent(id)) }

    suspend fun rescheduleEnabledAlarms() {
        if (!hasExactAlarmPermission()) return
        alarmDao.getEnabled().forEach { schedule(it) }
    }

    private fun pendingIntent(id: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ALARM_ID, id)
        return PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object { const val EXTRA_ALARM_ID = "com.proofalarm.extra.ALARM_ID" }
}
