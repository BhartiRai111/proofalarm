package com.proofalarm.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.usecase.completionPercent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(state: DashboardUiState, onQuickAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 22.dp)) {
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("Good ${greeting()},", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text("Make your next promise count.", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            }
        }
        item { ProgressCard(alarmCount = state.enabledAlarms.size) }
        item { NextAlarmCard(alarm = state.enabledAlarms.firstOrNull(), onQuickAdd = onQuickAdd) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Today's routine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("${state.enabledAlarms.size} active", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }
        when {
            state.isLoading -> item { CircularProgressIndicator(Modifier.size(28.dp)) }
            state.errorMessage != null -> item { Text(state.errorMessage, color = colors.error) }
            state.enabledAlarms.isEmpty() -> item { EmptyRoutine(onQuickAdd) }
            else -> items(state.enabledAlarms.take(4), key = { it.id }) { alarm -> AlarmRow(alarm) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ProgressCard(alarmCount: Int) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f)) {
                Text("TODAY'S PROGRESS", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("0%", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("0 completed · $alarmCount planned", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            CircularProgressIndicator(progress = { completionPercent(0, alarmCount) / 100f }, modifier = Modifier.size(62.dp), strokeWidth = 6.dp, color = colors.primary, trackColor = colors.surface)
        }
    }
}

@Composable
private fun NextAlarmCard(alarm: Alarm?, onQuickAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = colors.primary)
                Text("  NEXT ALARM", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            if (alarm == null) {
                Text("Nothing scheduled yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Create your first routine reminder.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onQuickAdd, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Quick add alarm")
                }
            } else {
                Text(alarm.scheduledTime, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text(alarm.title, style = MaterialTheme.typography.titleMedium)
                Text("${alarm.category} · ${alarm.validationType}", color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EmptyRoutine(onQuickAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(34.dp), tint = colors.primary)
            Spacer(Modifier.height(10.dp))
            Text("Your routine starts here", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Create a task alarm, then complete it with a photo or video check where supported.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onQuickAdd) { Text("Browse alarms") }
        }
    }
}

@Composable
private fun AlarmRow(alarm: Alarm) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(alarm.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${alarm.category} · ${alarm.scheduledTime}", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Rounded.NorthEast, contentDescription = "Scheduled", tint = colors.primary)
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "morning"
    in 12..16 -> "afternoon"
    else -> "evening"
}





