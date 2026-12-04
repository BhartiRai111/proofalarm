package com.proofalarm.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.proofalarm.core.datastore.ThemeMode
import com.proofalarm.feature.navigation.ProofAlarmNavHost
import com.proofalarm.feature.settings.SettingsViewModel
import com.proofalarm.feature.theme.ProofAlarmTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val themeMode = settingsViewModel.themeMode.collectAsStateWithLifecycle()
            ProofAlarmTheme(darkTheme = when (themeMode.value) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }) {
                Surface(modifier = Modifier.fillMaxSize()) { ProofAlarmNavHost() }
            }
        }
    }
}

