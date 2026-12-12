package com.radi0dud3.app.player

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReconnectPolicyTest {
    @Test
    fun suppressesErrorsWithinWindow() {
        val state = ReconnectState()
        state.markSuppress(1000L)
        assertTrue(state.shouldSuppressError(1200L))
        assertFalse(state.shouldSuppressError(2000L))
    }

    @Test
    fun reconnectLimitedToTwoAttempts() {
        val state = ReconnectState()
        state.everPlaying = true
        assertTrue(state.canReconnect())
        state.bumpReconnect()
        state.bumpReconnect()
        assertFalse(state.canReconnect())
    }
}
