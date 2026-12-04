package com.proofalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmRecoveryReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (!AlarmRecoveryActions.shouldReschedule(intent.action)) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { scheduler.rescheduleEnabledAlarms() } finally { pending.finish() }
        }
    }
}

