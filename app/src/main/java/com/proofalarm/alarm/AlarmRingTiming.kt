package com.proofalarm.alarm

/** Keeps the 30-minute ring limit intact when Android recreates the foreground service. */
internal object AlarmRingTiming {
    fun isActiveSession(activeSessionId: Long, requestedSessionId: Long): Boolean =
        requestedSessionId > 0L && activeSessionId == requestedSessionId

    fun startForSession(activeSessionId: Long, requestedSessionId: Long, savedStartElapsed: Long, nowElapsed: Long): Long =
        if (requestedSessionId > 0L && requestedSessionId == activeSessionId && savedStartElapsed > 0L && savedStartElapsed <= nowElapsed) {
            savedStartElapsed
        } else {
            nowElapsed
        }

    fun remainingMillis(startElapsed: Long, nowElapsed: Long, maximumMillis: Long): Long =
        (maximumMillis - (nowElapsed - startElapsed).coerceAtLeast(0L)).coerceAtLeast(0L)
}

