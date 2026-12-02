package com.tripex.pose.ui.map.host

/**
 * Pinching as a lift between floors (E7, change 2): zoom is never "dead".
 *
 * On the fixed floors (World, Continent) the camera cannot zoom, so the pinch is read as an
 * intention instead: spread the fingers to go one floor down, where they are; pinch them to go
 * one floor up. On the free floors (Country, Region) zooming is real, and only a pinch that
 * pushes against the widest allowed zoom goes up.
 *
 * Pure — the surface feeds it scale factors, a test can do the same.
 */
class FloorGesture {

    enum class Result { Down, Up, None }

    private var total = 1f

    fun begin() {
        total = 1f
    }

    fun scale(factor: Float) {
        if (factor > 0f) total *= factor
    }

    /**
     * @param lockedFloor World or Continent: the camera itself does not zoom.
     * @param atWidest the camera is (practically) at the floor's widest zoom.
     */
    fun end(lockedFloor: Boolean, atWidest: Boolean): Result = when {
        total < UP_BELOW && (lockedFloor || atWidest) -> Result.Up
        total > DOWN_ABOVE && lockedFloor -> Result.Down
        else -> Result.None
    }.also { total = 1f }

    companion object {
        const val DOWN_ABOVE = 1.25f
        const val UP_BELOW = 0.8f
    }
}
