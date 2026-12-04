package com.proofalarm.feature.alarms

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.proofalarm.domain.model.Alarm

@Composable
fun AlarmListScreen(onCreate: () -> Unit, onEdit: (Long) -> Unit, viewModel: AlarmListViewModel = hiltViewModel()) {
    val alarms by viewModel.alarms.collectAsState()
    var alarmToDelete by remember { mutableStateOf<Alarm?>(null) }
    var pendingEnable by remember { mutableStateOf<Alarm?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val exactAccessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        pendingEnable?.let { alarm ->
            if (viewModel.hasExactAlarmPermission()) viewModel.setEnabled(alarm, true)
            else permissionMessage = "Allow Alarms & reminders access, then try again."
            pendingEnable = null
        }
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val alarm = pendingEnable
        if (granted && alarm != null) {
            if (Build.VERSION.SDK_INT >= 31 && !viewModel.hasExactAlarmPermission()) {
                exactAccessLauncher.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            } else viewModel.setEnabled(alarm, true)
        } else if (!granted) {
            permissionMessage = "Allow notifications before enabling an alarm."
            pendingEnable = null
        }
    }
    Scaffold(floatingActionButton = {
        Button(onClick = onCreate) { Icon(Icons.Rounded.Add, null); Text("  Add alarm") }
    }) { insets ->
        LazyColumn(
            Modifier.fillMaxSize().padding(insets).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(Modifier.padding(top = 22.dp, bottom = 8.dp)) {
                    Text("Your alarms", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Plan a routine, then choose how you’ll prove it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            permissionMessage?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (alarms.isEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("No alarms yet", style = MaterialTheme.typography.titleLarge)
                        Text("Add your first routine alarm.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onCreate, modifier = Modifier.padding(top = 10.dp)) { Text("Create alarm") }
                    }
                }
            }
            items(alarms, key = { it.id }) { alarm ->
                Card(onClick = { onEdit(alarm.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(alarm.scheduledTime, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(alarm.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                                permissionMessage = null
                                if (!enabled) viewModel.setEnabled(alarm, false)
                                else {
                                    pendingEnable = alarm
                                    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else if (Build.VERSION.SDK_INT >= 31 && !viewModel.hasExactAlarmPermission()) {
                                        exactAccessLauncher.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                                    } else {
                                        viewModel.setEnabled(alarm, true)
                                        pendingEnable = null
                                    }
                                }
                            })
                            IconButton(onClick = { alarmToDelete = alarm }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${alarm.title}") }
                        }
                        Text("${alarm.category} · ${repeatLabel(alarm)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Proof plan: ${alarm.validationType}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item { Spacer(Modifier.size(72.dp)) }
        }
    }
    alarmToDelete?.let { alarm ->
        AlertDialog(
            onDismissRequest = { alarmToDelete = null },
            title = { Text("Delete alarm?") },
            text = { Text("${alarm.title} will be removed from your routine.") },
            confirmButton = { TextButton(onClick = { viewModel.delete(alarm); alarmToDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { alarmToDelete = null }) { Text("Cancel") } }
        )
    }
}

private fun repeatLabel(alarm: Alarm): String = when (alarm.repeatType) {
    "Custom", "Weekly" -> alarm.repeatDays.sorted().joinToString(" · ") { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").getOrElse(it - 1) { "?" } }
    else -> alarm.repeatType
}
