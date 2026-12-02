package com.tripex.pose.domain.settings

import com.tripex.pose.domain.geo.Place
import kotlinx.coroutines.flow.Flow

/**
 * The last three places the player opened (E7, change 3): newest first, no duplicates.
 * Shown as chips in the empty search field, nowhere else.
 */
interface RecentPlacesRepository {
    fun observe(): Flow<List<Place>>

    suspend fun add(place: Place)

    companion object {
        const val MAX = 3
    }
}
