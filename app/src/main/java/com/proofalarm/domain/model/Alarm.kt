package com.proofalarm.domain.model

data class Alarm(
    val id: Long,
    val title: String,
    val category: String,
    val scheduledTime: String,
    val repeatType: String,
    val repeatDays: Set<Int>,
    val enabled: Boolean,
    val validationType: String
)
