package com.proofalarm.feature.alarms

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proofalarm.alarm.AlarmScheduler
import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlarmEditorState(
    val id: Long = 0,
    val title: String = "Wake Up",
    val category: String = "Wake Up",
    val scheduledTime: String = "07:00",
    val repeatType: String = "Daily",
    val repeatDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val validationType: String = "5 squats or jumps (video)",
    val validationConfig: String = "{\"media\":\"video\",\"exercise\":\"squat_or_jump\",\"count\":5}",
    val soundUri: String = "default",
    val voiceAnnouncements: Boolean = true,
    val enabled: Boolean = true,
    val error: String? = null,
    val loading: Boolean = false
)

@HiltViewModel
class AlarmEditorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler
) : ViewModel() {
    private val alarmId = savedState.get<Long>("alarmId") ?: savedState.get<String>("alarmId")?.toLongOrNull() ?: 0L
    private val _state = MutableStateFlow(AlarmEditorState(id = alarmId, loading = alarmId > 0))
    val state = _state.asStateFlow()

    init {
        if (alarmId > 0) viewModelScope.launch {
            repository.getAlarm(alarmId)?.let { alarm ->
                _state.value = AlarmEditorState(
                    id = alarm.id, title = alarm.title, category = alarm.category,
                    scheduledTime = alarm.scheduledTime, repeatType = alarm.repeatType,
                    repeatDays = alarm.repeatDays, validationType = alarm.validationType,
                    validationConfig = alarm.validationConfig, soundUri = alarm.soundUri,
                    voiceAnnouncements = alarm.voiceAnnouncements, enabled = alarm.enabled
                )
            }
            _state.update { it.copy(loading = false) }
        }
    }

    fun update(transform: (AlarmEditorState) -> AlarmEditorState) { _state.update(transform) }
    fun hasExactAlarmPermission() = scheduler.hasExactAlarmPermission()

    fun save(onPermissionRequired: () -> Unit, onSaved: () -> Unit) = viewModelScope.launch {
        val state = _state.value
        if (state.title.isBlank()) { _state.update { it.copy(error = "Add a name for this alarm") }; return@launch }
        if (state.repeatType in setOf("Weekly", "Custom") && state.repeatDays.isEmpty()) { _state.update { it.copy(error = "Choose at least one repeat day") }; return@launch }
        if (state.enabled && !scheduler.hasExactAlarmPermission()) { onPermissionRequired(); return@launch }
        _state.update { it.copy(error = null) }
        val alarm = Alarm(
            id = state.id, title = state.title.trim(), category = state.category,
            scheduledTime = state.scheduledTime, repeatType = state.repeatType,
            repeatDays = if (state.repeatType == "Daily") emptySet() else state.repeatDays,
            enabled = state.enabled, validationType = state.validationType,
            validationConfig = state.validationConfig, soundUri = state.soundUri,
            voiceAnnouncements = state.voiceAnnouncements
        )
        runCatching { repository.saveAlarm(alarm) }.onSuccess { id ->
            if (state.enabled && !scheduler.schedule(id)) {
                repository.setEnabled(id, false)
                _state.update { it.copy(error = "Exact alarm access is required. The alarm was saved disabled.") }
            } else {
                if (!state.enabled) scheduler.cancel(id)
                onSaved()
            }
        }.onFailure { error -> _state.update { it.copy(error = error.message ?: "Could not save alarm") } }
    }
}
