package com.proofalarm.feature.dashboard

import com.proofalarm.domain.model.Alarm

 data class DashboardUiState(
    val isLoading: Boolean = true,
    val enabledAlarms: List<Alarm> = emptyList(),
    val errorMessage: String? = null
)
