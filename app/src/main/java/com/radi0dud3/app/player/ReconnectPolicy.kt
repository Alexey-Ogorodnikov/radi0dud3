package com.radi0dud3.app.player

/** Suppress stream errors after intentional stop, switch, or reconnect. */
object ReconnectPolicy {
    const val ERROR_SUPPRESS_MS = 800L
    const val MAX_RECONNECT_ATTEMPTS = 2
}

data class ReconnectState(
    var reconnectAttempts: Int = 0,
    var everPlaying: Boolean = false,
    var suppressErrorsUntil: Long = 0L,
) {
    fun shouldSuppressError(now: Long = System.currentTimeMillis()): Boolean =
        now < suppressErrorsUntil

    fun markSuppress(now: Long = System.currentTimeMillis()) {
        suppressErrorsUntil = now + ReconnectPolicy.ERROR_SUPPRESS_MS
    }

    fun resetForNewStation() {
        everPlaying = false
        reconnectAttempts = 0
    }

    fun onPlaying() {
        everPlaying = true
        reconnectAttempts = 0
    }

    fun canReconnect(): Boolean = everPlaying && reconnectAttempts < ReconnectPolicy.MAX_RECONNECT_ATTEMPTS

    fun bumpReconnect(): Int {
        reconnectAttempts += 1
        return reconnectAttempts
    }
}
