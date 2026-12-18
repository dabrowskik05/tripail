package com.tripex.pose.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.domain.importer.ImportStateRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Two small facts about imports, in the settings file (E9). */
@Singleton
internal class ImportStateStore
    @Inject
    constructor(
        @SettingsPrefs private val dataStore: DataStore<Preferences>,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : ImportStateRepository {

        override suspend fun lastPhotoImportAt(): Long = read { it[LAST_PHOTO_IMPORT] ?: 0L }

        override suspend fun setLastPhotoImportAt(atMs: Long) {
            withContext(ioDispatcher) { dataStore.edit { it[LAST_PHOTO_IMPORT] = atMs } }
        }

        override suspend fun isImportCardHandled(): Boolean = read { it[CARD_HANDLED] ?: false }

        override suspend fun markImportCardHandled() {
            withContext(ioDispatcher) { dataStore.edit { it[CARD_HANDLED] = true } }
        }

        private suspend fun <T> read(pick: (Preferences) -> T): T = withContext(ioDispatcher) {
            val prefs = dataStore.data.catch { emit(emptyPreferences()) }.first()
            pick(prefs)
        }

        private companion object {
            val LAST_PHOTO_IMPORT = longPreferencesKey("last_photo_import_at")
            val CARD_HANDLED = booleanPreferencesKey("import_card_handled")
        }
    }
