package com.tripex.pose.domain.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelWindowTest {

    private val day = 24L * 60 * 60 * 1000

    @Test
    fun `a week-long trip ends seven days after it starts`() {
        assertEquals(1_000L + 7 * day, TravelWindow.untilFrom(1_000L, 7))
    }

    @Test
    fun `no limit means no end`() {
        assertNull(TravelWindow.untilFrom(1_000L, null))
        assertFalse(TravelWindow.isExpired(Long.MAX_VALUE, null))
    }

    @Test
    fun `a trip is over exactly at its end`() {
        val until = TravelWindow.untilFrom(0L, 1)
        assertFalse(TravelWindow.isExpired(day - 1, until))
        assertTrue(TravelWindow.isExpired(day, until))
    }

    private class Intent(
        private val requested: Boolean,
        private val configured: Boolean,
        private val until: Long?,
    ) : TrackingIntentRepository {
        override suspend fun set(requested: Boolean) = Unit
        override suspend fun isRequested() = requested
        override fun observe() = kotlinx.coroutines.flow.flowOf(requested)
        override suspend fun travelUntil() = until
        override suspend fun isTripConfigured() = configured
    }

    @Test
    fun `an old always-on switch is not a trip`() = kotlinx.coroutines.test.runTest {
        assertFalse(Intent(requested = true, configured = false, until = null).isTripActive(0L))
        assertTrue(Intent(requested = true, configured = true, until = null).isTripActive(0L))
        assertFalse(Intent(requested = true, configured = true, until = 10L).isTripActive(10L))
        assertFalse(Intent(requested = false, configured = true, until = null).isTripActive(0L))
    }

    @Test
    fun `the default is a week`() {
        assertEquals(7, TravelWindow.DEFAULT_DAYS)
        assertTrue(7 in TravelWindow.DAY_OPTIONS)
        assertTrue(null in TravelWindow.DAY_OPTIONS)
    }
}
