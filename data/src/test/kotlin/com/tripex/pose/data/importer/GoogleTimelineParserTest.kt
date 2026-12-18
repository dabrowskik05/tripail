package com.tripex.pose.data.importer

import com.tripex.pose.domain.importer.ImportedPoint
import com.tripex.pose.domain.importer.UnrecognizedTimelineException
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `android.util.JsonReader` needs Android's implementation, hence Robolectric. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GoogleTimelineParserTest {

    private val parser = GoogleTimelineParser()

    private fun read(name: String): List<ImportedPoint> {
        val points = ArrayList<ImportedPoint>()
        val stream = checkNotNull(javaClass.getResourceAsStream("/timeline/$name")) { "missing $name" }
        stream.use { parser.parse(it) { point -> points += point } }
        return points
    }

    @Test
    fun `the phone export gives path points, the visit and both ends of an activity`() {
        val points = read("phone-timeline.json")

        assertEquals(5, points.size)
        assertEquals(50.0647, points[0].latitude, 1e-9)
        assertEquals(19.9450, points[0].longitude, 1e-9)
        assertEquals(5 * 60_000L, points[1].atMs - points[0].atMs)
        val visit = points.single { it.visit }
        assertEquals(52.2297, visit.latitude, 1e-9)
        assertEquals(21.0122, visit.longitude, 1e-9)
        // 2024-03-01T09:00+01:00
        assertEquals(1_709_280_000_000L, visit.atMs)
    }

    @Test
    fun `the old Records file reads E7 numbers and both kinds of timestamp`() {
        val points = read("records.json")

        // The reading at 0, 0 is kept by the parser; it is the importer's buffer that drops it.
        assertEquals(3, points.size)
        assertEquals(50.0647, points[0].latitude, 1e-9)
        // The same moment, once as ISO text and once as milliseconds in a string.
        assertEquals(1_556_704_800_000L, points[0].atMs)
        assertEquals(1_556_704_800_000L, points[1].atMs)
    }

    @Test
    fun `the monthly semantic history reads visits, segment ends and waypoints`() {
        val points = read("semantic-month.json")

        assertEquals(4, points.size)
        assertTrue(points[0].visit)
        assertEquals(43.7696, points[0].latitude, 1e-9)
        assertEquals(11.2556, points[0].longitude, 1e-9)
        // The waypoint has no time of its own: it takes the start of its segment.
        val waypoint = points.single { it.latitude == 43.6 }
        assertEquals(points[1].atMs, waypoint.atMs)
        assertFalse(waypoint.visit)
    }

    @Test
    fun `the iOS export reads geo strings and offsets from the start`() {
        val points = read("ios.json")

        assertEquals(3, points.size)
        assertTrue(points[0].visit)
        assertEquals(50.0647, points[0].latitude, 1e-9)
        assertEquals(5 * 60_000L, points[2].atMs - points[1].atMs)
    }

    @Test
    fun `a file that is not a timeline is refused`() {
        for (junk in listOf("junk.json")) {
            try {
                read(junk)
                org.junit.Assert.fail("$junk must be refused")
            } catch (expected: UnrecognizedTimelineException) {
                // The message the player sees is written by the screen, not here.
            }
        }
    }

    @Test
    fun `text that is not even JSON is refused`() {
        for (text in listOf("hello", "{ broken", "", "42")) {
            try {
                parser.parse(ByteArrayInputStream(text.toByteArray())) { }
                org.junit.Assert.fail("'$text' must be refused")
            } catch (expected: UnrecognizedTimelineException) {
                // expected
            }
        }
    }

    @Test
    fun `a valid export without any readings is accepted and empty`() {
        val points = ArrayList<ImportedPoint>()
        parser.parse(ByteArrayInputStream("""{"locations":[]}""".toByteArray())) { points += it }
        assertTrue(points.isEmpty())
    }
}
