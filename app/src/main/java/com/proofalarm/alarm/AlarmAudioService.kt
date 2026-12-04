package com.proofalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.proofalarm.core.database.TaskSessionDao
import com.proofalarm.feature.task.ActiveAlarmActivity
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmAudioService : Service() {
    @Inject lateinit var taskSessionDao: TaskSessionDao
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable {
        val sessionId = getSharedPreferences(STATE_PREFS, MODE_PRIVATE).getLong(EXTRA_SESSION_ID, -1L)
        if (sessionId > 0) updateSessionStatus(sessionId, "TIMED_OUT")
        stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val preferences = getSharedPreferences(STATE_PREFS, MODE_PRIVATE)
            val requestedSession = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
            val activeSession = preferences.getLong(EXTRA_SESSION_ID, -1L)
            if (requestedSession <= 0L || requestedSession == activeSession) {
                preferences.edit().clear().apply()
                stopSelf()
                return START_NOT_STICKY
            }
            return START_STICKY
        }
        val prefs = getSharedPreferences(STATE_PREFS, MODE_PRIVATE)
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: prefs.getString(EXTRA_TITLE, "ProofAlarm") ?: "ProofAlarm"
        val category = intent?.getStringExtra(EXTRA_CATEGORY) ?: prefs.getString(EXTRA_CATEGORY, "") ?: ""
        val validation = intent?.getStringExtra(EXTRA_VALIDATION) ?: prefs.getString(EXTRA_VALIDATION, "") ?: ""
        val sound = intent?.getStringExtra(EXTRA_SOUND) ?: prefs.getString(EXTRA_SOUND, "default") ?: "default"
        val voice = intent?.getBooleanExtra(EXTRA_VOICE, prefs.getBoolean(EXTRA_VOICE, true)) ?: prefs.getBoolean(EXTRA_VOICE, true)
        val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, prefs.getLong(EXTRA_SESSION_ID, -1L)) ?: prefs.getLong(EXTRA_SESSION_ID, -1L)
        val mediaType = intent?.getStringExtra(EXTRA_MEDIA_TYPE) ?: prefs.getString(EXTRA_MEDIA_TYPE, "CHECK_IN") ?: "CHECK_IN"
        val previousSessionId = prefs.getLong(EXTRA_SESSION_ID, -1L)
        val nowElapsed = SystemClock.elapsedRealtime()
        val ringStartedAt = AlarmRingTiming.startForSession(
            previousSessionId, sessionId, prefs.getLong(EXTRA_RING_STARTED_AT, -1L), nowElapsed
        )
        if (previousSessionId > 0L && previousSessionId != sessionId) updateSessionStatus(previousSessionId, "INTERRUPTED")
        prefs.edit().putString(EXTRA_TITLE, title).putString(EXTRA_CATEGORY, category)
            .putString(EXTRA_VALIDATION, validation).putString(EXTRA_SOUND, sound)
            .putBoolean(EXTRA_VOICE, voice).putLong(EXTRA_SESSION_ID, sessionId)
            .putLong(EXTRA_RING_STARTED_AT, ringStartedAt).putString(EXTRA_MEDIA_TYPE, mediaType).apply()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(title, category, validation, sessionId, mediaType))
        val remaining = AlarmRingTiming.remainingMillis(ringStartedAt, nowElapsed, MAX_RING_MILLIS)
        if (remaining == 0L) {
            if (sessionId > 0L) updateSessionStatus(sessionId, "TIMED_OUT")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startSound(sound)
        if (voice) announce(title, category)
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, remaining)
        return START_STICKY
    }

    private fun buildNotification(title: String, category: String, validation: String, sessionId: Long, mediaType: String): Notification {
        val fullScreen = PendingIntent.getActivity(
            this, 0,
            Intent(this, ActiveAlarmActivity::class.java)
                .putExtra(EXTRA_TITLE, title).putExtra(EXTRA_CATEGORY, category).putExtra(EXTRA_VALIDATION, validation)
                .putExtra(EXTRA_SESSION_ID, sessionId).putExtra(EXTRA_MEDIA_TYPE, mediaType)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getBroadcast(this, sessionId.hashCode(), Intent(this, AlarmStopReceiver::class.java).putExtra(EXTRA_SESSION_ID, sessionId), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$title is ringing")
            .setContentText("$category · Proof required: $validation")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setOngoing(true)
            .addAction(0, "Emergency stop", stop)
            .build()
    }

    private fun startSound(sound: String) {
        val uri = when (sound) {
            "ringtone" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            "notification" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) ?: return
        runCatching {
            player?.let { media -> runCatching { if (media.isPlaying) media.stop(); media.release() } }
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                setWakeMode(this@AlarmAudioService, android.os.PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(this@AlarmAudioService, uri)
                isLooping = true
                setOnPreparedListener { prepared -> if (player === prepared) prepared.start() }
                setOnErrorListener { failed, _, _ ->
                    failed.release()
                    if (player === failed) player = null
                    true
                }
                prepareAsync()
            }
        }
    }

    private fun updateSessionStatus(sessionId: Long, status: String) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { taskSessionDao.setStatus(sessionId, status, System.currentTimeMillis()) }
        }
    }

    private fun announce(title: String, category: String) {
        tts?.shutdown()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.speak("$title. Time for $category.", TextToSpeech.QUEUE_FLUSH, null, "proofalarm-announcement")
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Active alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Ringing alarms and emergency stop controls"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        player?.let { media -> runCatching { if (media.isPlaying) media.stop(); media.release() } }
        player = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        getSharedPreferences(STATE_PREFS, MODE_PRIVATE).edit().clear().apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.proofalarm.action.STOP_ALARM"
        const val EXTRA_TITLE = "com.proofalarm.extra.TITLE"
        const val EXTRA_CATEGORY = "com.proofalarm.extra.CATEGORY"
        const val EXTRA_VALIDATION = "com.proofalarm.extra.VALIDATION"
        const val EXTRA_SOUND = "com.proofalarm.extra.SOUND"
        const val EXTRA_VOICE = "com.proofalarm.extra.VOICE"
        const val EXTRA_SESSION_ID = "com.proofalarm.extra.SESSION_ID"
        const val EXTRA_MEDIA_TYPE = "com.proofalarm.extra.MEDIA_TYPE"
        const val CHANNEL_ID = "active_alarms"
        const val STATE_PREFS = "active_alarm_state"
        const val EXTRA_RING_STARTED_AT = "com.proofalarm.extra.RING_STARTED_AT_ELAPSED"
        const val NOTIFICATION_ID = 5101
        const val MAX_RING_MILLIS = 30L * 60L * 1000L
    }
}

