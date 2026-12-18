package com.tripex.pose.domain.importer

import java.io.InputStream

/**
 * One remembered position from the past (E9): where a photo was taken, or where an export of the
 * Google timeline says the player was.
 *
 * @param visit the source says the player *stayed* here (a place visit in the timeline) — such a
 *   point alone is enough to make its town a candidate for discovery.
 */
data class ImportedPoint(
    val latitude: Double,
    val longitude: Double,
    val atMs: Long,
    val visit: Boolean = false,
)

/** Where photo positions come from. Android's media store in the app, a fake in tests. */
interface PhotoLocationSource {
    /**
     * Reads positions of photos newer than [sinceMs], oldest first is **not** guaranteed.
     *
     * @param onTotal called once with the number of photos about to be looked at.
     * @param onProgress called as photos are done, with how many.
     * @param sink receives every photo that carries a usable position.
     */
    suspend fun read(
        sinceMs: Long,
        onTotal: (Int) -> Unit,
        onProgress: (Int) -> Unit,
        sink: (ImportedPoint) -> Unit,
    )
}

/**
 * Reads an exported Google timeline file as a stream — such files exceed 100 MB, so nothing may
 * hold the whole document.
 */
interface TimelineFileParser {
    /**
     * @throws UnrecognizedTimelineException when the file is not a timeline export at all.
     */
    fun parse(input: InputStream, sink: (ImportedPoint) -> Unit)
}

class UnrecognizedTimelineException(message: String = "Not a timeline export") : Exception(message)

/** The little the app remembers about imports. */
interface ImportStateRepository {
    /** Photos at or before this moment were already imported; `0` = never. */
    suspend fun lastPhotoImportAt(): Long

    suspend fun setLastPhotoImportAt(atMs: Long)

    /** The one-time "Have you travelled before?" card has been answered either way. */
    suspend fun isImportCardHandled(): Boolean

    suspend fun markImportCardHandled()
}
