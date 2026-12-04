package com.proofalarm.feature.alarms

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import java.util.Locale

private val categories = listOf("Wake Up", "Sleep", "Drink Water", "Breakfast", "Lunch", "Dinner", "Gym", "Exercise", "Study", "Medicine")
private val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private data class ProofPlan(val title: String, val config: String)
private val templates = mapOf(
    "Wake Up" to ProofPlan("5 squats (video)", "{\"media\":\"video\",\"exercise\":\"squat\",\"count\":5}"),
    "Sleep" to ProofPlan("Bedtime confirmation", "{\"type\":\"bedtime_confirmation\"}"),
    "Drink Water" to ProofPlan("Drinking gesture with bottle/cup (video)", "{\"media\":\"video\",\"action\":\"drinking\"}"),
    "Breakfast" to ProofPlan("Food photo", "{\"media\":\"photo\",\"subject\":\"meal\",\"meal\":\"breakfast\"}"),
    "Lunch" to ProofPlan("Food photo", "{\"media\":\"photo\",\"subject\":\"meal\",\"meal\":\"lunch\"}"),
    "Dinner" to ProofPlan("Food photo", "{\"media\":\"photo\",\"subject\":\"meal\",\"meal\":\"dinner\"}"),
    "Gym" to ProofPlan("Gym/workout equipment photo", "{\"media\":\"photo\",\"context\":\"workout_ready\"}"),
    "Exercise" to ProofPlan("5 exercise repetitions (video)", "{\"media\":\"video\",\"action\":\"exercise_repetitions\",\"count\":5}"),
    "Study" to ProofPlan("Book or computer study setup photo", "{\"media\":\"photo\",\"subject\":\"study_setup\"}"),
    "Medicine" to ProofPlan("Medicine taken confirmation", "{\"type\":\"medicine_checkin\"}")
)

@Composable
fun AlarmEditorScreen(onBack: () -> Unit, viewModel: AlarmEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var checkedFullScreen by remember { mutableStateOf(false) }
    var deferredSave by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (viewModel.hasExactAlarmPermission()) viewModel.save({ }, onBack)
        else viewModel.update { it.copy(error = "Exact alarm access is needed to enable this alarm. You can save it disabled instead.") }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) deferredSave?.invoke()
        else {
            deferredSave = null
            viewModel.update { it.copy(error = "Allow notifications so the alarm can appear on your lock screen.") }
        }
    }
    fun save() = viewModel.save({
        permissionLauncher.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }, onBack)
    fun handleSave() {
        if (state.enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            deferredSave = { handleSave() }
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (state.enabled && Build.VERSION.SDK_INT >= 34 && !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent() && !checkedFullScreen) {
            checkedFullScreen = true
            context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
            return
        }
        save()
    }

    Scaffold(topBar = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text(if (state.id == 0L) "New alarm" else "Edit alarm", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column {
                Text("Choose a time and the routine to go with it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = {
                    val pieces = state.scheduledTime.split(':')
                    TimePickerDialog(context, { _, hour, minute ->
                        viewModel.update { it.copy(scheduledTime = "%02d:%02d".format(Locale.US, hour, minute)) }
                    }, pieces.getOrNull(0)?.toIntOrNull() ?: 7, pieces.getOrNull(1)?.toIntOrNull() ?: 0, android.text.format.DateFormat.is24HourFormat(context)).show()
                }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Icon(Icons.Rounded.AccessTime, null)
                    Text("  ${state.scheduledTime}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }

            Text("Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { category ->
                            FilterChip(selected = state.category == category, onClick = {
                                val plan = templates.getValue(category)
                                viewModel.update { current -> current.copy(category = category, title = if (current.title == current.category) category else current.title, validationType = plan.title, validationConfig = plan.config) }
                            }, label = { Text(category) })
                        }
                    }
                }
            }
            OutlinedTextField(value = state.title, onValueChange = { value -> viewModel.update { it.copy(title = value) } }, label = { Text("Alarm name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Column {
                Text("Repeat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Once", "Daily", "Weekly", "Custom").forEach { repeat ->
                        FilterChip(selected = state.repeatType == repeat, onClick = { viewModel.update { it.copy(repeatType = repeat) } }, label = { Text(repeat) })
                    }
                }
                if (state.repeatType == "Weekly" || state.repeatType == "Custom") {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        weekdays.forEachIndexed { index, day ->
                            FilterChip(selected = index + 1 in state.repeatDays, onClick = {
                                viewModel.update { current -> current.copy(repeatDays = if (index + 1 in current.repeatDays) current.repeatDays - (index + 1) else current.repeatDays + (index + 1)) }
                            }, label = { Text(day) })
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Proof plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("${state.category}: ${state.validationType}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.category == "Wake Up" || state.category == "Exercise") {
                        OutlinedTextField(
                            value = Regex("\\d+").find(state.validationConfig)?.value ?: "5",
                            onValueChange = { count ->
                                val safeCount = count.filter(Char::isDigit).take(2).ifBlank { "5" }
                                val verb = if (state.category == "Wake Up") "squats (video)" else "squats (video)"
                                viewModel.update { current -> current.copy(validationType = "$safeCount $verb", validationConfig = Regex("\\\"count\\\"\\s*:\\s*\\d+").replace(current.validationConfig, "\"count\":$safeCount")) }
                            },
                            label = { Text("Required count") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                    Text(
                        when (state.category) {
                            "Wake Up", "Exercise" -> "Squat form and repetitions are checked on this device. Jump verification is not supported yet."
                            "Drink Water" -> "The video check looks for a bottle/cup and a hand-to-mouth gesture; it cannot confirm swallowing."
                            "Breakfast", "Lunch", "Dinner" -> "The photo check recognizes food labels on this device."
                            "Gym" -> "The photo check looks for gym/workout labels; it cannot confirm physical gym attendance."
                            "Study" -> "The photo check looks for study setup labels such as books or computers."
                            else -> "This activity uses a local confirmation; no AI proof check is available yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Column {
                Text("Alarm sound", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("default" to "Alarm", "ringtone" to "Ringtone", "notification" to "Soft tone").forEach { (value, label) ->
                        FilterChip(selected = state.soundUri == value, onClick = { viewModel.update { it.copy(soundUri = value) } }, label = { Text(label) })
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Voice announcement", style = MaterialTheme.typography.titleMedium); Text("Say the alarm name aloud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Switch(checked = state.voiceAnnouncements, onCheckedChange = { value -> viewModel.update { it.copy(voiceAnnouncements = value) } })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Alarm enabled", style = MaterialTheme.typography.titleMedium)
                Switch(checked = state.enabled, onCheckedChange = { value -> viewModel.update { it.copy(enabled = value) } })
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { handleSave() }, modifier = Modifier.fillMaxWidth()) { Text("Save alarm") }
            Spacer(Modifier.height(12.dp))
        }
    }
}

