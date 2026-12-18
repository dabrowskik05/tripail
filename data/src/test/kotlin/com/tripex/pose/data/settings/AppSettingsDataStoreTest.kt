package com.tripex.pose.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.tripex.pose.domain.settings.AppSettingsRepository
import com.tripex.pose.domain.settings.NightMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppSettingsDataStoreTest {

    /** In memory: renaming the real file under a test is unreliable on Windows. */
    private class MemoryStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            state.value = transform(state.value)
            return state.value
        }
    }

    private fun store() = AppSettingsDataStore(MemoryStore(), UnconfinedTestDispatcher())

    @Test
    fun `nothing set means sound on, vibration on, night automatic`() = runTest(UnconfinedTestDispatcher()) {
        val settings = store().observe().first()

        assertEquals(AppSettingsRepository.Settings(sound = true, vibration = true, nightMode = NightMode.AUTO), settings)
    }

    @Test
    fun `what is set is what comes back`() = runTest(UnconfinedTestDispatcher()) {
        val store = store()

        store.setSound(false)
        store.setVibration(false)
        store.setNightMode(NightMode.ON)

        assertEquals(
            AppSettingsRepository.Settings(sound = false, vibration = false, nightMode = NightMode.ON),
            store.observe().first(),
        )
    }
}
