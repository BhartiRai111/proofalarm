package com.proofalarm.alarm

internal object AlarmRecoveryActions {
    private val supported = setOf(
        "android.intent.action.BOOT_COMPLETED",
        "android.intent.action.TIME_SET",
        "android.intent.action.TIMEZONE_CHANGED",
        "android.intent.action.MY_PACKAGE_REPLACED",
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    )

    fun shouldReschedule(action: String?): Boolean = action in supported
}

