package com.tripex.pose.ui.map.host

import com.tripex.pose.domain.repository.FlightArc
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/** A flight drawn as a slightly bent line, so it reads as a flight and not as a road. */
internal object FlightPath {

    private const val POINTS = 32
    private const val BEND = 0.12

    /** `[lng, lat]` pairs from take-off to landing. */
    fun points(arc: FlightArc): List<Pair<Double, Double>> {
        val dLng = arc.toLng - arc.fromLng
        val dLat = arc.toLat - arc.fromLat
        val length = sqrt(dLng * dLng + dLat * dLat)
        if (length == 0.0) return listOf(arc.fromLng to arc.fromLat)
        // Unit vector at a right angle to the route; the bulge goes that way.
        val nLng = -dLat / length
        val nLat = dLng / length
        return (0 until POINTS).map { i ->
            val t = i.toDouble() / (POINTS - 1)
            val bulge = sin(PI * t) * length * BEND
            (arc.fromLng + dLng * t + nLng * bulge) to (arc.fromLat + dLat * t + nLat * bulge)
        }
    }
}
