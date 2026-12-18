package com.tripex.pose.domain.repository

import kotlinx.coroutines.flow.Flow

/** One page of the passport: the first moment the player was in a country (E8). */
data class CountryStamp(val iso2: String, val firstAt: Long)

interface CountryStampRepository {

    /**
     * Records the first visit. Idempotent; a second visit never moves the date later, an older
     * one (an imported trip) moves it earlier.
     *
     * @return true when the country was new.
     */
    suspend fun add(iso2: String, atMs: Long): Boolean

    /** Oldest first. */
    fun observeAll(): Flow<List<CountryStamp>>
}
