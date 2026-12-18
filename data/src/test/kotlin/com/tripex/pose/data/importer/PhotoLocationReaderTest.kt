package com.tripex.pose.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The filtering rules of the photo import: what is a position and what is a camera's shrug. */
class PhotoLocationReaderTest {

    private fun point(latLong: DoubleArray?, taken: Long = 1_700_000_000_000L, added: Long = 1_600_000_000L) =
        PhotoLocationReader.toPoint(latLong, taken, added)

    @Test
    fun `a photo with a position becomes a point at the time it was taken`() {
        val result = point(doubleArrayOf(50.06, 19.94))!!

        assertEquals(50.06, result.latitude, 1e-9)
        assertEquals(19.94, result.longitude, 1e-9)
        assertEquals(1_700_000_000_000L, result.atMs)
    }

    @Test
    fun `no position, no point`() {
        assertNull(point(null))
        assertNull(point(doubleArrayOf()))
        assertNull(point(doubleArrayOf(50.0)))
    }

    @Test
    fun `zero and zero is a camera without a fix`() {
        assertNull(point(doubleArrayOf(0.0, 0.0)))
    }

    @Test
    fun `positions outside the globe or not numbers are dropped`() {
        assertNull(point(doubleArrayOf(95.0, 19.0)))
        assertNull(point(doubleArrayOf(50.0, 200.0)))
        assertNull(point(doubleArrayOf(Double.NaN, 19.0)))
    }

    @Test
    fun `a photo that does not say when it was taken uses when it arrived`() {
        val result = point(doubleArrayOf(50.06, 19.94), taken = 0L, added = 1_600_000_000L)!!

        assertEquals(1_600_000_000_000L, result.atMs)
    }

    @Test
    fun `a photo with no date at all cannot be placed in time`() {
        assertNull(point(doubleArrayOf(50.06, 19.94), taken = 0L, added = 0L))
    }
}
