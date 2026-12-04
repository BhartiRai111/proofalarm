package com.proofalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.TaskSessionDao
import com.proofalarm.core.database.TaskSessionEntity
import com.proofalarm.domain.model.ProofMediaTypeResolver
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var alarmDao: AlarmDao
    @Inject lateinit var taskSessionDao: TaskSessionDao
    @Inject lateinit var scheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != null) return
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (id < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = alarmDao.getById(id) ?: return@launch
                if (!alarm.enabled) return@launch
                val now = System.currentTimeMillis()
                val sessionId = taskSessionDao.insert(
                    TaskSessionEntity(alarmId = id, scheduledAt = now, startedAt = now, status = "ACTIVE")
                )
                if (alarm.repeatType == "Once") alarmDao.setEnabled(id, false)
                else scheduler.schedule(alarm)
                val mediaType = ProofMediaTypeResolver.resolve(alarm.category, alarm.validationConfig)
                val service = Intent(context, AlarmAudioService::class.java)
                    .putExtra(AlarmAudioService.EXTRA_TITLE, alarm.title)
                    .putExtra(AlarmAudioService.EXTRA_CATEGORY, alarm.category)
                    .putExtra(AlarmAudioService.EXTRA_VALIDATION, alarm.validationType)
                    .putExtra(AlarmAudioService.EXTRA_SOUND, alarm.soundUri)
                    .putExtra(AlarmAudioService.EXTRA_VOICE, alarm.voiceAnnouncements)
                    .putExtra(AlarmAudioService.EXTRA_SESSION_ID, sessionId)
                    .putExtra(AlarmAudioService.EXTRA_MEDIA_TYPE, mediaType)
                ContextCompat.startForegroundService(context, service)
            } finally {
                pending.finish()
            }
        }
    }
}
