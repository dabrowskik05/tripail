package com.tripex.pose.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.core.logging.Logger
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.settings.RecentPlacesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Three small JSON objects in the settings file — enough to pick a place again (E7). */
@Singleton
internal class RecentPlacesStore
    @Inject
    constructor(
        @SettingsPrefs private val dataStore: DataStore<Preferences>,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
        private val logger: Logger,
    ) : RecentPlacesRepository {

        override fun observe(): Flow<List<Place>> =
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .map { prefs -> decode(prefs[RECENT]) }

        override suspend fun add(place: Place) {
            withContext(ioDispatcher) {
                runCatching {
                    dataStore.edit { prefs ->
                        val list = decode(prefs[RECENT])
                            .filterNot { it.sameAs(place) }
                        prefs[RECENT] = encode((listOf(place) + list).take(RecentPlacesRepository.MAX))
                    }
                }.onFailure { logger.w(TAG, "Could not remember a place: ${it.message}") }
            }
        }

        private fun Place.sameAs(other: Place): Boolean =
            if (id.isNotBlank() && other.id.isNotBlank()) id == other.id else displayName == other.displayName

        private fun encode(places: List<Place>): String = JSONArray().apply {
            places.forEach { place ->
                put(
                    JSONObject().apply {
                        put("name", place.displayName)
                        put("lat", place.latitude)
                        put("lng", place.longitude)
                        put("kind", place.kind.name)
                        put("id", place.id)
                        place.countryCode?.let { put("cc", it) }
                        put("ctx", JSONArray(place.context))
                        place.boundingBox?.let { b ->
                            put("box", JSONArray(listOf(b.north, b.south, b.east, b.west)))
                        }
                    },
                )
            }
        }.toString()

        private fun decode(raw: String?): List<Place> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    val box = o.optJSONArray("box")
                    val ctx = o.optJSONArray("ctx")
                    Place(
                        displayName = o.getString("name"),
                        latitude = o.getDouble("lat"),
                        longitude = o.getDouble("lng"),
                        boundingBox = box?.let {
                            GeoBounds(north = it.getDouble(0), south = it.getDouble(1), east = it.getDouble(2), west = it.getDouble(3))
                        },
                        kind = runCatching { PlaceKind.valueOf(o.getString("kind")) }.getOrDefault(PlaceKind.Unknown),
                        id = o.optString("id"),
                        context = ctx?.let { c -> (0 until c.length()).map { c.getString(it) } }.orEmpty(),
                        countryCode = o.optString("cc").takeIf { it.isNotBlank() },
                    )
                }
            }.getOrDefault(emptyList())
        }

        private companion object {
            const val TAG = "RecentPlaces"
            val RECENT = stringPreferencesKey("recent_places")
        }
    }
