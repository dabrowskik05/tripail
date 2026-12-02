package com.tripex.pose.ui.celebration

import com.tripex.pose.domain.discovery.DiscoveryEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrationQueueTest {

    private fun city(name: String) = DiscoveryEvent.CityDiscovered(name, 52.0, 21.0, 5_000.0)

    @Test
    fun `the first event is shown at once and the next one waits`() {
        val queue = CelebrationQueue()

        queue.offer(city("Łowicz"))
        queue.offer(city("Kutno"))

        assertEquals("Łowicz", (queue.current as DiscoveryEvent.CityDiscovered).name)
        queue.done()
        assertEquals("Kutno", (queue.current as DiscoveryEvent.CityDiscovered).name)
        queue.done()
        assertNull(queue.current)
    }

    @Test
    fun `a country goes before a city that arrived earlier`() {
        val queue = CelebrationQueue()
        queue.offer(city("Łowicz"))
        queue.offer(city("Kutno"))
        queue.offer(DiscoveryEvent.CountryEntered("CZ", "Czechy"))

        queue.done()

        assertTrue(queue.current is DiscoveryEvent.CountryEntered)
    }

    @Test
    fun `a fourth event is dropped`() {
        val queue = CelebrationQueue()

        assertTrue(queue.offer(city("A")))
        assertTrue(queue.offer(city("B")))
        assertTrue(queue.offer(city("C")))
        assertFalse(queue.offer(city("D")))

        queue.done()
        queue.done()
        assertEquals("C", (queue.current as DiscoveryEvent.CityDiscovered).name)
        queue.done()
        assertNull(queue.current)
    }
}
