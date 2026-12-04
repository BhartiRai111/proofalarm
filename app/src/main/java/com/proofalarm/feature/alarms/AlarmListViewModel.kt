package com.proofalarm.feature.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proofalarm.alarm.AlarmScheduler
import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import com.proofalarm.domain.repository.ProofRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AlarmListViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val proofRepository: ProofRepository,
    private val scheduler: AlarmScheduler
) : ViewModel() {
    val alarms = repository.observeAlarms().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun hasExactAlarmPermission() = scheduler.hasExactAlarmPermission()

    fun setEnabled(alarm: Alarm, enabled: Boolean) = viewModelScope.launch {
        repository.setEnabled(alarm.id, enabled)
        if (enabled && !scheduler.schedule(alarm.id)) repository.setEnabled(alarm.id, false)
        if (!enabled) scheduler.cancel(alarm.id)
    }

    fun delete(alarm: Alarm) = viewModelScope.launch {
        scheduler.cancel(alarm.id)
        proofRepository.deleteEvidenceForAlarm(alarm.id)
        repository.deleteAlarm(alarm.id)
    }
}
