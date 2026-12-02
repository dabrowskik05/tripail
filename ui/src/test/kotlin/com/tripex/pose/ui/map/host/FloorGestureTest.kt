package com.tripex.pose.ui.map.host

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FloorGestureTest {

    private fun pinch(vararg factors: Float, locked: Boolean, atWidest: Boolean = false): FloorGesture.Result {
        val gesture = FloorGesture()
        gesture.begin()
        factors.forEach(gesture::scale)
        return gesture.end(lockedFloor = locked, atWidest = atWidest)
    }

    @Test
    fun `spreading on a fixed floor goes down`() {
        assertEquals(FloorGesture.Result.Down, pinch(1.1f, 1.1f, 1.1f, locked = true))
    }

    @Test
    fun `pinching on a fixed floor goes up`() {
        assertEquals(FloorGesture.Result.Up, pinch(0.9f, 0.85f, locked = true))
    }

    @Test
    fun `a small wobble does nothing`() {
        assertEquals(FloorGesture.Result.None, pinch(1.05f, 0.98f, 1.1f, locked = true))
    }

    @Test
    fun `on a free floor spreading is just zooming`() {
        assertEquals(FloorGesture.Result.None, pinch(1.5f, locked = false))
    }

    @Test
    fun `on a free floor pinching goes up only at the widest zoom`() {
        assertEquals(FloorGesture.Result.None, pinch(0.6f, locked = false, atWidest = false))
        assertEquals(FloorGesture.Result.Up, pinch(0.6f, locked = false, atWidest = true))
    }

    @Test
    fun `every gesture starts from scratch`() {
        val gesture = FloorGesture()
        gesture.begin()
        gesture.scale(2f)
        gesture.end(lockedFloor = true, atWidest = false)

        gesture.begin()
        gesture.scale(1.1f)
        assertEquals(FloorGesture.Result.None, gesture.end(lockedFloor = true, atWidest = false))
    }

    @Test
    fun `the world floor shows no regions and dims nothing`() {
        val world = MapScene(level = MapLevel.World)
        assertFalse(world.showsRegions)
        assertFalse(world.dimsOtherCountries)
    }
}
