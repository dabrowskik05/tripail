package com.tripex.pose.domain.repository

import kotlinx.coroutines.flow.Flow

/** A flight: where it took off, where it landed, when it was noticed (E6). */
data class FlightArc(
    val fromLat: Double,
    val fromLng: Double,
    val toLat: Double,
    val toLng: Double,
    val atMs: Long,
)

interface FlightArcRepository {
    suspend fun add(arc: FlightArc)

    fun observeAll(): Flow<List<FlightArc>>
}
