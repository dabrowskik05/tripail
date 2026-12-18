package com.tripex.pose.domain.settings

import kotlinx.coroutines.flow.Flow

/** How the map looks: follow the phone, or always day, or always night (E10). */
enum class NightMode { AUTO, ON, OFF }

/**
 * The few switches the app has (E10): sound, vibration, night. There is no "calm mode" — calm is
 * the default of the whole app, not a setting. How long a trip lasts before it ends by itself
 * lives with the trip itself ([com.tripex.pose.domain.location.TrackingIntentRepository]).
 */
interface AppSettingsRepository {

    data class Settings(
        val sound: Boolean = true,
        val vibration: Boolean = true,
        val nightMode: NightMode = NightMode.AUTO,
    )

    fun observe(): Flow<Settings>

    suspend fun setSound(on: Boolean)

    suspend fun setVibration(on: Boolean)

    suspend fun setNightMode(mode: NightMode)
}
