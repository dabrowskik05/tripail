package com.tripex.pose.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * Wikipedia's "articles near a point" — free, no key (E10). The host depends on the app's
 * language (`pl.wikipedia.org`, `en.wikipedia.org`), so the full address is passed per call.
 *
 * Wikipedia requires a non-empty `User-Agent`; the client this is built on sends a bare
 * `Tripail/2.0 (Android)` and nothing about the player.
 */
internal interface WikipediaApi {

    @GET
    suspend fun nearby(
        @Url url: String,
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "geosearch",
        @Query("ggscoord") coordinates: String,
        @Query("ggsradius") radiusMeters: Int = 10_000,
        @Query("ggslimit") limit: Int = 30,
        @Query("prop") properties: String = "coordinates|pageimages|description",
        @Query("pithumbsize") thumbnailSize: Int = 200,
        @Query("format") format: String = "json",
    ): WikipediaResponseDto
}

@Serializable
internal data class WikipediaResponseDto(
    val query: QueryDto? = null,
) {
    @Serializable
    data class QueryDto(val pages: Map<String, PageDto> = emptyMap())

    @Serializable
    data class PageDto(
        val title: String = "",
        val description: String? = null,
        val thumbnail: ThumbnailDto? = null,
        val coordinates: List<CoordinatesDto> = emptyList(),
    )

    @Serializable
    data class ThumbnailDto(val source: String? = null)

    @Serializable
    data class CoordinatesDto(
        val lat: Double,
        @SerialName("lon") val lng: Double,
    )
}
