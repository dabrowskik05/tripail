package com.tripex.pose.ui.celebration

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tripex.pose.domain.discovery.DiscoveryEvent

/**
 * One celebration at a time (change 8 of the plan).
 *
 * Two cities found in the same minute must not talk over each other: the second waits until the
 * first has finished. A country always goes before a city. Anything past [capacity] is dropped —
 * a backlog of celebrations is not a reward, it is a queue at the post office.
 */
@Stable
class CelebrationQueue(private val capacity: Int = DEFAULT_CAPACITY) {

    /** What is on screen now, or `null`. */
    var current: DiscoveryEvent? by mutableStateOf(null)
        private set

    private val waiting = ArrayList<DiscoveryEvent>()

    /** @return false when the event was dropped because the queue is full. */
    fun offer(event: DiscoveryEvent): Boolean {
        val held = waiting.size + if (current != null) 1 else 0
        if (held >= capacity) return false
        if (current == null) current = event else waiting += event
        return true
    }

    /** The current celebration has finished; the next one, country first, takes its place. */
    fun done() {
        val next = waiting.firstOrNull { it is DiscoveryEvent.CountryEntered } ?: waiting.firstOrNull()
        if (next != null) waiting.remove(next)
        current = next
    }

    private companion object {
        const val DEFAULT_CAPACITY = 3
    }
}
