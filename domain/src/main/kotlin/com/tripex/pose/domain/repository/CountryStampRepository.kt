package com.tripex.pose.domain.repository

import kotlinx.coroutines.flow.Flow

/** One page of the passport: the first moment the player was in a country (E8). */
data class CountryStamp(val iso2: String, val firstAt: Long)

interface CountryStampRepository {

    /**
     * Records the first visit. Idempotent — the date of the first visit is never overwritten.
     *
     * @return true when the country was new.
     */
    suspend fun add(iso2: String, atMs: Long): Boolean

    /** Oldest first. */
    fun observeAll(): Flow<List<CountryStamp>>
}
