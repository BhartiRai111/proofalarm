package com.proofalarm.feature.task

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proofalarm.alarm.AlarmAudioService
import com.proofalarm.alarm.AlarmStopReceiver
import com.proofalarm.feature.theme.ProofAlarmTheme
import com.proofalarm.feature.proof.ProofCaptureActivity
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ActiveAlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = intent.getStringExtra(AlarmAudioService.EXTRA_TITLE) ?: "ProofAlarm"
        val category = intent.getStringExtra(AlarmAudioService.EXTRA_CATEGORY) ?: "Task"
        val validation = intent.getStringExtra(AlarmAudioService.EXTRA_VALIDATION) ?: "Complete your task"
        val sessionId = intent.getLongExtra(AlarmAudioService.EXTRA_SESSION_ID, -1L)
        val mediaType = intent.getStringExtra(AlarmAudioService.EXTRA_MEDIA_TYPE) ?: "CHECK_IN"
        setContent {
            ProofAlarmTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ActiveAlarmScreen(title, category, validation, sessionId, mediaType, onEmergencyStop = {
                        sendBroadcast(Intent(this, AlarmStopReceiver::class.java).putExtra(AlarmAudioService.EXTRA_SESSION_ID, sessionId))
                        finish()
                    })
                }
            }
        }
    }
}

@Composable
private fun ActiveAlarmScreen(title: String, category: String, validation: String, sessionId: Long, mediaType: String, onEmergencyStop: () -> Unit) {
    var confirmStop by rememberSaveable { mutableStateOf(false) }
    var proofStatus by rememberSaveable { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val captureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val verified = data?.getBooleanExtra(ProofCaptureActivity.EXTRA_VERIFIED, false) == true
            proofStatus = if (verified) "Verified · ${data?.getStringExtra(ProofCaptureActivity.EXTRA_VERIFICATION_DETAILS).orEmpty()}"
            else "${data?.getStringExtra(ProofCaptureActivity.EXTRA_VERIFICATION_STATUS) ?: "Not verified"} · ${data?.getStringExtra(ProofCaptureActivity.EXTRA_VERIFICATION_DETAILS).orEmpty()}"
            if (verified) (context as? ActiveAlarmActivity)?.finish()
        }
    }
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.primary)
        Text(LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault())), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(category, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(18.dp))
        Text("Your task", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(validation, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        if (mediaType == "PHOTO" || mediaType == "VIDEO") {
            Button(onClick = {
                captureLauncher.launch(Intent(context, ProofCaptureActivity::class.java)
                    .putExtra(ProofCaptureActivity.EXTRA_SESSION_ID, sessionId)
                    .putExtra(ProofCaptureActivity.EXTRA_MEDIA_TYPE, mediaType)
                    .putExtra(ProofCaptureActivity.EXTRA_ACTIVITY_NAME, category)
                    .putExtra(ProofCaptureActivity.EXTRA_INSTRUCTIONS, validation))
            }) { Text(if (mediaType == "VIDEO") "Record video" else "Capture photo") }
        } else {
            Text("Check-in is not verified automatically yet. The alarm ends after 30 minutes or emergency stop.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        proofStatus?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
        if (mediaType == "PHOTO" || mediaType == "VIDEO") {
            Text("It stops after successful verification. Rejected proof keeps it ringing; emergency stop or the 30-minute safety limit also ends it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = { confirmStop = true }) { Text("Emergency stop") }
    }
    if (confirmStop) AlertDialog(
        onDismissRequest = { confirmStop = false },
        title = { Text("Stop this alarm?") },
        text = { Text("Emergency stop ends the alarm without completing or verifying this task." ) },
        confirmButton = { TextButton(onClick = onEmergencyStop) { Text("Stop alarm") } },
        dismissButton = { OutlinedButton(onClick = { confirmStop = false }) { Text("Keep ringing") } }
    )
}

