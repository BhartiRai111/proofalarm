package com.proofalarm.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proofalarm.domain.usecase.ObserveAlarmsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(observeAlarms: ObserveAlarmsUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeAlarms()
                .catch { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Couldn't load your alarms") } }
                .collect { alarms -> _uiState.value = DashboardUiState(isLoading = false, enabledAlarms = alarms.filter { it.enabled }) }
        }
    }
}
