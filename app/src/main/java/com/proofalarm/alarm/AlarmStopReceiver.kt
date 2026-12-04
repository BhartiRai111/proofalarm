package com.proofalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.proofalarm.core.database.TaskSessionDao
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmStopReceiver : BroadcastReceiver() {
    @Inject lateinit var sessionDao: TaskSessionDao

    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getLongExtra(AlarmAudioService.EXTRA_SESSION_ID, -1L)
        val verified = intent.getBooleanExtra(EXTRA_VERIFIED, false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (sessionId > 0) sessionDao.setStatus(sessionId, if (verified) "COMPLETED" else "EMERGENCY_DISMISSED", if (verified) System.currentTimeMillis() else null)
                val activeSessionId = context.getSharedPreferences(AlarmAudioService.STATE_PREFS, Context.MODE_PRIVATE)
                    .getLong(AlarmAudioService.EXTRA_SESSION_ID, -1L)
                if (AlarmRingTiming.isActiveSession(activeSessionId, sessionId)) {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, AlarmAudioService::class.java).setAction(AlarmAudioService.ACTION_STOP)
                            .putExtra(AlarmAudioService.EXTRA_SESSION_ID, sessionId)
                    )
                }
            } finally { pending.finish() }
        }
    }

    companion object { const val EXTRA_VERIFIED = "com.proofalarm.alarm.VERIFIED" }
}

