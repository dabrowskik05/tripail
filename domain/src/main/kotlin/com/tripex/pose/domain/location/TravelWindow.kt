package com.tripex.pose.domain.location

/**
 * When a trip switches itself off (E6, change 5): a forgotten trip must not track for weeks.
 */
object TravelWindow {

    const val DEFAULT_DAYS = 7

    /** The choices offered in settings; `null` there means "no limit". */
    val DAY_OPTIONS: List<Int?> = listOf(1, 3, 7, 14, null)

    private const val DAY_MS = 24L * 60 * 60 * 1000

    /** End of a trip started at [nowMs], or `null` for one without a limit. */
    fun untilFrom(nowMs: Long, days: Int?): Long? = days?.takeIf { it > 0 }?.let { nowMs + it * DAY_MS }

    fun isExpired(nowMs: Long, untilMs: Long?): Boolean = untilMs != null && nowMs >= untilMs
}
