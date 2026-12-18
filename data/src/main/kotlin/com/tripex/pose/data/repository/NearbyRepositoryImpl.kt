package com.tripex.pose.data.repository

import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.data.network.WikipediaApi
import com.tripex.pose.data.network.WikipediaResponseDto
import com.tripex.pose.domain.repository.NearbyPlace
import com.tripex.pose.domain.repository.NearbyRepository
import com.tripex.pose.domain.settings.AppLanguage
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
internal class NearbyRepositoryImpl
    @Inject
    constructor(
        private val api: WikipediaApi,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : NearbyRepository {

        private val memory = HashMap<String, List<NearbyPlace>>()

        override suspend fun around(
            latitude: Double,
            longitude: Double,
            radiusMeters: Int,
            language: AppLanguage,
        ): Result<List<NearbyPlace>> = withContext(ioDispatcher) {
            val key = String.format(Locale.ROOT, "%s|%.3f|%.3f|%d", language.tag, latitude, longitude, radiusMeters)
            synchronized(memory) { memory[key] }?.let { return@withContext Result.success(it) }
            runCatching {
                val response = api.nearby(
                    url = "https://${language.tag}.wikipedia.org/w/api.php",
                    coordinates = String.format(Locale.ROOT, "%f|%f", latitude, longitude),
                    radiusMeters = radiusMeters,
                )
                decode(response)
            }.onSuccess { places -> synchronized(memory) { memory[key] = places } }
        }

        internal companion object {
            /** Pages without a position cannot be shown on a map; they are left out. */
            fun decode(response: WikipediaResponseDto): List<NearbyPlace> =
                response.query?.pages?.values.orEmpty().mapNotNull { page ->
                    val at = page.coordinates.firstOrNull() ?: return@mapNotNull null
                    if (page.title.isBlank()) return@mapNotNull null
                    NearbyPlace(
                        title = page.title,
                        latitude = at.lat,
                        longitude = at.lng,
                        description = page.description?.takeIf { it.isNotBlank() },
                        thumbnailUrl = page.thumbnail?.source,
                    )
                }
        }
    }
