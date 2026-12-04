package com.proofalarm.domain.usecase

/** Returns zero for an empty day and otherwise clamps rounded completion to 0..100. */
fun completionPercent(completed: Int, total: Int): Int {
    if (total <= 0) return 0
    return ((completed.coerceIn(0, total) * 100f) / total).toInt()
}
