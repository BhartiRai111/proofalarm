package com.proofalarm.alarm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRecoveryActionsTest {
    @Test fun knownSystemChangesRescheduleAlarms() {
        listOf(
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.TIME_SET",
            "android.intent.action.TIMEZONE_CHANGED",
            "android.intent.action.MY_PACKAGE_REPLACED",
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ).forEach { assertTrue(AlarmRecoveryActions.shouldReschedule(it)) }
    }

    @Test fun unrelatedAndNullBroadcastsAreIgnored() {
        assertFalse(AlarmRecoveryActions.shouldReschedule("com.example.UNRELATED"))
        assertFalse(AlarmRecoveryActions.shouldReschedule(null))
    }
}

