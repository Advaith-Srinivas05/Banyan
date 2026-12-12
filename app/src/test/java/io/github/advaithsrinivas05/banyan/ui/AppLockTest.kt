package io.github.advaithsrinivas05.banyan.ui

import io.github.advaithsrinivas05.banyan.ui.lock.AppLock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppLockTest {
    @Before
    fun unlock() {
        AppLock.unlocked = true
        AppLock.leftAt = null
    }

    @Test
    fun shortTripAwayStaysUnlocked() {
        AppLock.leftAt = 1_000
        AppLock.returned(1_000 + AppLock.GRACE_MS - 1)
        assertTrue(AppLock.unlocked)
    }

    @Test
    fun aMinuteAwayLocks() {
        AppLock.leftAt = 1_000
        AppLock.returned(1_000 + AppLock.GRACE_MS)
        assertFalse(AppLock.unlocked)
    }

    @Test
    fun comingBackWithoutLeavingStaysUnlocked() {
        // A rotation restarts the activity without onStop recording a departure.
        AppLock.returned(Long.MAX_VALUE)
        assertTrue(AppLock.unlocked)
    }
}
