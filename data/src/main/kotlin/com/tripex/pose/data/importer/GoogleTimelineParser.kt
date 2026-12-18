package com.tripex.pose.data.importer

import android.util.JsonReader
import android.util.JsonToken
import com.tripex.pose.domain.importer.ImportedPoint
import com.tripex.pose.domain.importer.TimelineFileParser
import com.tripex.pose.domain.importer.UnrecognizedTimelineException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.time.Instant
import java.time.OffsetDateTime
import javax.inject.Inject

/**
 * Reads the position history in an export of the Google timeline, whichever of the four shapes
 * it comes in (E9):
 *
 * 1. the export from a phone (`Timeline.json`): `semanticSegments[]` with `timelinePath[].point`,
 *    `visit.topCandidate.placeLocation.latLng`, `activity.start/end.latLng`, and `rawSignals[]`;
 * 2. the old Takeout `Records.json`: `locations[]` with `latitudeE7`, `longitudeE7`, `timestamp`
 *    or `timestampMs`;
 * 3. the monthly "Semantic Location History": `timelineObjects[]` with `placeVisit.location`,
 *    `activitySegment.startLocation / endLocation` and `waypointPath.waypoints[]`;
 * 4. the iOS export: an array at the root, positions written as `"geo:50.06,19.93"`.
 *
 * Google does not publish any of these, so the parser does not match shapes — it looks at what a
 * thing *is*. Anything that has a latitude and a longitude (as E7 integers, as numbers, or as a
 * `"50.06°, 19.93°"` / `"geo:50.06,19.93"` string) is a position, and its time is the nearest
 * one written on it or on whatever contains it. A format that changes its key names still reads,
 * and a format nobody has seen yet at least has a chance.
 *
 * **Streaming.** Files exceed 100 MB. The top-level arrays are walked element by element and only
 * one element is ever held in memory.
 */
internal class GoogleTimelineParser @Inject constructor() : TimelineFileParser {

    override fun parse(input: InputStream, sink: (ImportedPoint) -> Unit) {
        try {
            JsonReader(InputStreamReader(input, Charsets.UTF_8).buffered()).use { reader ->
                reader.isLenient = true
                when (reader.peek()) {
                    JsonToken.BEGIN_ARRAY -> {
                        // The iOS export. An array of anything but objects is not a timeline.
                        if (!streamArray(reader, sink)) throw UnrecognizedTimelineException()
                    }

                    JsonToken.BEGIN_OBJECT -> if (!streamObject(reader, sink)) throw UnrecognizedTimelineException()
                    else -> throw UnrecognizedTimelineException()
                }
            }
        } catch (broken: IOException) {
            throw UnrecognizedTimelineException(broken.message ?: "Unreadable file")
        } catch (broken: IllegalStateException) {
            throw UnrecognizedTimelineException(broken.message ?: "Unreadable file")
        }
    }

    /** @return whether a top-level array of readings was found. */
    private fun streamObject(reader: JsonReader, sink: (ImportedPoint) -> Unit): Boolean {
        var found = false
        reader.beginObject()
        while (reader.hasNext()) {
            val name = reader.nextName()
            if (name in TOP_LEVEL_ARRAYS && reader.peek() == JsonToken.BEGIN_ARRAY) {
                streamArray(reader, sink)
                found = true
            } else {
                reader.skipValue()
            }
        }
        reader.endObject()
        return found
    }

    /** @return whether the array held at least one object — an empty `[]` is not evidence. */
    private fun streamArray(reader: JsonReader, sink: (ImportedPoint) -> Unit): Boolean {
        var sawObject = false
        reader.beginArray()
        while (reader.hasNext()) {
            val element = readTree(reader)
            if (element is Map<*, *>) sawObject = true
            collect(element, inherited = null, visit = false, sink = sink)
        }
        reader.endArray()
        return sawObject
    }

    private fun readTree(reader: JsonReader): Any? = when (reader.peek()) {
        JsonToken.BEGIN_OBJECT -> {
            val map = HashMap<String, Any?>()
            reader.beginObject()
            while (reader.hasNext()) map[reader.nextName()] = readTree(reader)
            reader.endObject()
            map
        }

        JsonToken.BEGIN_ARRAY -> {
            val list = ArrayList<Any?>()
            reader.beginArray()
            while (reader.hasNext()) list += readTree(reader)
            reader.endArray()
            list
        }

        JsonToken.STRING -> reader.nextString()
        JsonToken.NUMBER -> reader.nextDouble()
        JsonToken.BOOLEAN -> reader.nextBoolean()
        else -> {
            reader.skipValue()
            null
        }
    }

    private fun collect(node: Any?, inherited: Long?, visit: Boolean, sink: (ImportedPoint) -> Unit) {
        when (node) {
            is Map<*, *> -> {
                val own = timeOf(node, inherited)
                numericPosition(node)?.let { (lat, lng) -> emit(lat, lng, own, visit, sink) }
                for ((rawKey, value) in node) {
                    val key = (rawKey as? String)?.lowercase() ?: continue
                    when (value) {
                        is String -> stringPosition(value)?.let { (lat, lng) -> emit(lat, lng, own, visit, sink) }
                        is Map<*, *>, is List<*> -> collect(value, own, visit || key in VISIT_KEYS, sink)
                    }
                }
            }

            is List<*> -> for (item in node) collect(item, inherited, visit, sink)
            is String -> stringPosition(node)?.let { (lat, lng) -> emit(lat, lng, inherited, visit, sink) }
        }
    }

    /** A reading without any time cannot be placed in a trip, so it is left out. */
    private fun emit(lat: Double, lng: Double, atMs: Long?, visit: Boolean, sink: (ImportedPoint) -> Unit) {
        if (atMs == null) return
        sink(ImportedPoint(lat, lng, atMs, visit))
    }

    /** E7 integers (`latitudeE7`, `latE7`) or plain numbers (`latitude`). */
    private fun numericPosition(map: Map<*, *>): Pair<Double, Double>? {
        val lowered = map.entries.mapNotNull { (k, v) -> (k as? String)?.lowercase()?.let { it to v } }.toMap()
        fun number(vararg names: String): Double? = names.firstNotNullOfOrNull { (lowered[it] as? Double) }
        val latE7 = number("latitudee7", "late7")
        val lngE7 = number("longitudee7", "lnge7")
        if (latE7 != null && lngE7 != null) return latE7 / E7 to lngE7 / E7
        val lat = number("latitude", "lat")
        val lng = number("longitude", "lng", "lon")
        return if (lat != null && lng != null) lat to lng else null
    }

    /** `"50.06°, 19.93°"` or `"geo:50.06,19.93"`; anything else is not a position. */
    private fun stringPosition(text: String): Pair<Double, Double>? {
        if (text.length > MAX_POSITION_LENGTH || ',' !in text) return null
        val match = POSITION.matchEntire(text.trim()) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lng = match.groupValues[2].toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lng in -180.0..180.0) lat to lng else null
    }

    /**
     * The time written on this node, else on its `duration`, else — for the iOS export, where a
     * path point only says how many minutes after the start it was recorded — the start plus that
     * offset, else whatever the enclosing node had.
     */
    private fun timeOf(map: Map<*, *>, inherited: Long?): Long? {
        fun read(source: Map<*, *>, vararg names: String): Long? =
            names.firstNotNullOfOrNull { name ->
                source.entries.firstOrNull { (it.key as? String)?.equals(name, ignoreCase = true) == true }
                    ?.value?.let(::parseTime)
            }
        read(map, "time", "timestamp", "startTime", "startTimestamp", "timestampMs")?.let { return it }
        (map["duration"] as? Map<*, *>)?.let { duration ->
            read(duration, "startTimestamp", "startTimestampMs", "startTime")?.let { return it }
        }
        val offsetMinutes = (map["durationMinutesOffsetFromStartTime"] as? String)?.toLongOrNull()
        if (offsetMinutes != null && inherited != null) return inherited + offsetMinutes * MS_PER_MINUTE
        return inherited
    }

    private fun parseTime(value: Any?): Long? {
        val text = when (value) {
            is String -> value.trim()
            is Double -> value.toLong().toString()
            else -> return null
        }
        if (text.isEmpty()) return null
        if (text.all { it.isDigit() }) {
            val number = text.toLongOrNull() ?: return null
            // Seconds, not milliseconds, below roughly the year 5138 expressed in seconds.
            return if (number < SECONDS_CEILING) number * MS_PER_SECOND else number
        }
        return runCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
    }

    private companion object {
        val TOP_LEVEL_ARRAYS = setOf("locations", "semanticSegments", "timelineObjects", "rawSignals")
        val VISIT_KEYS = setOf("visit", "placevisit")
        val POSITION = Regex("""(?:geo:)?\s*(-?\d{1,3}(?:\.\d+)?)\s*°?\s*,\s*(-?\d{1,3}(?:\.\d+)?)\s*°?(?:;.*)?""")
        const val E7 = 1e7
        const val MAX_POSITION_LENGTH = 48
        const val MS_PER_SECOND = 1_000L
        const val MS_PER_MINUTE = 60_000L
        const val SECONDS_CEILING = 100_000_000_000L
    }
}
