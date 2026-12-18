package com.tripex.pose.domain.repository

import com.tripex.pose.domain.settings.AppLanguage

/** Something worth seeing: an article of Wikipedia that has a place (E10). */
data class NearbyPlace(
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val description: String?,
    val thumbnailUrl: String?,
)

interface NearbyRepository {

    /**
     * Articles within [radiusMeters] of a point, in [language]. Fails without a connection.
     * Answers are remembered for the life of the process: the same card opened twice is one
     * request.
     */
    suspend fun around(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        language: AppLanguage,
    ): Result<List<NearbyPlace>>
}
