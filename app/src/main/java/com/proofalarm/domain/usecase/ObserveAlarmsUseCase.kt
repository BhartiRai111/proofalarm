package com.proofalarm.domain.usecase

import com.proofalarm.domain.model.Alarm
import com.proofalarm.domain.repository.AlarmRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAlarmsUseCase @Inject constructor(private val repository: AlarmRepository) {
    operator fun invoke(): Flow<List<Alarm>> = repository.observeAlarms()
}
