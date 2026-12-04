package com.proofalarm.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.proofalarm.core.datastore.ThemeMode

@Composable
fun SettingsScreen(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = themeMode == mode, onClick = { onThemeModeChange(mode) })
                        Text(mode.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        Text("Privacy and alarm behavior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Alarm times use Android's exact-alarm access. Android may also require notification and full-screen alarm access.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Camera permission is requested only when you open proof capture. Photos and silent videos stay in this app's private storage and are not uploaded.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Pose and image-label models run on this device. Water checks identify a container and hand-to-mouth gesture, not swallowing; gym photos cannot prove attendance.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("An alarm stops after verification, emergency dismissal, or the 30-minute safety limit. Device manufacturers may still restrict alarms through battery settings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val ThemeMode.label: String get() = when (this) {
    ThemeMode.SYSTEM -> "Follow system"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

