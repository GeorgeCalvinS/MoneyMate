package com.example.moneymate.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockTimerTest {

    private val timer = LockTimer(graceMillis = 60_000)

    @Test
    fun startsLockedAndOpensOnce() {
        assertTrue(timer.isLocked)

        timer.unlock()

        assertFalse(timer.isLocked)
    }

    @Test
    fun locksOnlyAfterTheGracePeriod() {
        timer.unlock()

        timer.onLeave(1_000)
        timer.onReturn(60_999)
        assertFalse(timer.isLocked)

        timer.onLeave(100_000)
        timer.onReturn(160_000)
        assertTrue(timer.isLocked)
    }

    @Test
    fun leavingWhileLockedStaysLocked() {
        timer.onLeave(1_000)
        timer.onReturn(2_000)

        assertTrue(timer.isLocked)
    }
}
