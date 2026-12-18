package com.tripex.pose.domain.repository

/** The player's own words about a discovered town (E10). Stays on the phone. */
interface PlaceNoteRepository {

    suspend fun get(placeId: String): String

    /** A blank note removes the row: there is no such thing as an empty note. */
    suspend fun save(placeId: String, text: String)
}
