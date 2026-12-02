package com.tripex.pose.domain.location

import kotlinx.coroutines.flow.Flow

/**
 * Whether the player has asked to be tracked — persisted, so it outlives the process (V3.7.2).
 *
 * This is deliberately *not* [TrackingState]: that one says what the service is doing right now,
 * this one says what the player wants. The difference matters exactly once, and it is the case
 * this whole stage exists for: when Android kills the process and later revives the service with
 * a `null` Intent, there is nobody left to ask. Without a stored intent the service either
 * resumes tracking somebody who switched it off, or gives up on somebody who did not.
 *
 * Being swiped out of the recents list, having the process killed and rebooting the phone are
 * **not** stopping. Only [set] with `false`, from an explicit user action, is.
 */
interface TrackingIntentRepository {

    suspend fun set(requested: Boolean)

    /** Read once, on a cold start of the service. */
    suspend fun isRequested(): Boolean

    fun observe(): Flow<Boolean>

    /** When the current trip ends by itself (wall clock), or `null` for no limit (E6). */
    suspend fun travelUntil(): Long? = null

    suspend fun setTravelUntil(untilMs: Long?) = Unit

    /**
     * Whether [setTravelUntil] was ever called. A "requested" without it is left over from the
     * old always-on tracking and must not resume as an endless trip.
     */
    suspend fun isTripConfigured(): Boolean = true

    /** Requested, set up as a trip, and not past its end. */
    suspend fun isTripActive(nowMs: Long): Boolean =
        isRequested() && isTripConfigured() && !TravelWindow.isExpired(nowMs, travelUntil())

    /** Settings: how many days a trip lasts before it switches itself off; `null` = no limit. */
    fun observeTravelDays(): Flow<Int?> = kotlinx.coroutines.flow.flowOf(TravelWindow.DEFAULT_DAYS)

    suspend fun setTravelDays(days: Int?) = Unit

    /** When the "looks like a trip" card was last shown, so it asks at most once a day. */
    suspend fun tripHintShownAt(): Long = 0L

    suspend fun setTripHintShownAt(atMs: Long) = Unit
}
