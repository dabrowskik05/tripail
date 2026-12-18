package com.tripex.pose.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.domain.settings.AppSettingsRepository
import com.tripex.pose.domain.settings.NightMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Sound, vibration and night mode in the settings file (E10). Unset means the default. */
@Singleton
internal class AppSettingsDataStore
    @Inject
    constructor(
        @SettingsPrefs private val dataStore: DataStore<Preferences>,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : AppSettingsRepository {

        override fun observe(): Flow<AppSettingsRepository.Settings> =
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .map { prefs ->
                    AppSettingsRepository.Settings(
                        sound = prefs[SOUND] ?: true,
                        vibration = prefs[VIBRATION] ?: true,
                        nightMode = prefs[NIGHT]?.let { runCatching { NightMode.valueOf(it) }.getOrNull() }
                            ?: NightMode.AUTO,
                    )
                }

        override suspend fun setSound(on: Boolean) = write { it[SOUND] = on }

        override suspend fun setVibration(on: Boolean) = write { it[VIBRATION] = on }

        override suspend fun setNightMode(mode: NightMode) = write { it[NIGHT] = mode.name }

        private suspend fun write(change: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
            // A switch that could not be saved is not worth crashing for; it simply does not stick.
            withContext(ioDispatcher) { runCatching { dataStore.edit { change(it) } } }
        }

        private companion object {
            val SOUND = booleanPreferencesKey("sound")
            val VIBRATION = booleanPreferencesKey("vibration")
            val NIGHT = stringPreferencesKey("night_mode")
        }
    }
