package com.tripex.pose.ui.passport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StampLookTest {

    @Test
    fun `a country always gets the same stamp`() {
        assertEquals(StampLook.of("PL"), StampLook.of("pl"))
        assertEquals(StampLook.of("CZ"), StampLook.of("CZ"))
    }

    @Test
    fun `the tilt stays within six degrees`() {
        for (a in 'A'..'Z') {
            for (b in 'A'..'Z') {
                val look = StampLook.of("$a$b")
                assertTrue("$a$b → ${look.tiltDegrees}", look.tiltDegrees in -6f..6f)
            }
        }
    }

    @Test
    fun `all three shapes occur`() {
        val shapes = ('A'..'Z').flatMap { a -> ('A'..'Z').map { b -> StampLook.of("$a$b").shape } }.toSet()
        assertEquals(StampShape.entries.toSet(), shapes)
    }
}
