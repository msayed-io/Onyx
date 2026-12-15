package com.example.model

import kotlin.math.ceil

data class TrashedAccount(
    val account: OnyxAccount,
    val deletedAtMs: Long,
    val expiresAtMs: Long = deletedAtMs + RETENTION_MS
) {
    fun daysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        val remainingMs = (expiresAtMs - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(1)
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = expiresAtMs <= nowMs

    companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        const val RETENTION_DAYS = 30
        const val RETENTION_MS = RETENTION_DAYS * DAY_MS
    }
}
