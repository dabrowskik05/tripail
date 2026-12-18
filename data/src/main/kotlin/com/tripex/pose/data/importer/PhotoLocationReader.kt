package com.tripex.pose.data.importer

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.domain.importer.ImportedPoint
import com.tripex.pose.domain.importer.PhotoLocationSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Where the player's photos were taken (E9): the position the camera wrote into each picture.
 *
 * **Two things must be right or every photo comes back without a position**, and neither fails
 * loudly:
 * - the app needs `ACCESS_MEDIA_LOCATION`, otherwise Android removes the GPS tags from the
 *   picture it hands over;
 * - on Android 10 and later the picture has to be opened through
 *   [MediaStore.setRequireOriginal], otherwise the same tags are removed anyway.
 *
 * Only photos the app was allowed to see are looked at: on Android 14 a player who shared a few
 * pictures gets an import of a few pictures.
 */
internal class PhotoLocationReader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PhotoLocationSource {

    override suspend fun read(
        sinceMs: Long,
        onTotal: (Int) -> Unit,
        onProgress: (Int) -> Unit,
        sink: (ImportedPoint) -> Unit,
    ) {
        withContext(ioDispatcher) {
            val resolver = context.contentResolver
            val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            resolver.query(
                images,
                arrayOf(
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DATE_TAKEN,
                    MediaStore.Images.Media.DATE_ADDED,
                ),
                "${MediaStore.Images.Media.DATE_ADDED} > ?",
                arrayOf((sinceMs / MS_PER_SECOND).toString()),
                null,
            )?.use { cursor ->
                onTotal(cursor.count)
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val takenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val addedColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                var done = 0
                while (cursor.moveToNext()) {
                    // A cancelled import stops here, not after the whole gallery.
                    ensureActive()
                    val uri = ContentUris.withAppendedId(images, cursor.getLong(idColumn))
                    toPoint(
                        latLong = latLongOf(uri),
                        dateTakenMs = cursor.getLong(takenColumn),
                        dateAddedSec = cursor.getLong(addedColumn),
                    )?.let(sink)
                    done++
                    if (done % PROGRESS_EVERY == 0) onProgress(done)
                }
                onProgress(done)
            }
        }
    }

    private fun latLongOf(uri: android.net.Uri): DoubleArray? = runCatching {
        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.setRequireOriginal(uri) else uri
        context.contentResolver.openInputStream(source)?.use { ExifInterface(it).latLong }
    }.getOrNull()

    companion object {
        private const val MS_PER_SECOND = 1_000L
        private const val PROGRESS_EVERY = 25

        /**
         * One photo's answer, or `null` when it has no usable position.
         *
         * A camera that had no fix writes `0, 0` (a point in the Gulf of Guinea, not a place the
         * player went), and some write nothing a reader can parse. The time is when the picture
         * was taken; when the file does not say, when it arrived on the phone.
         */
        fun toPoint(latLong: DoubleArray?, dateTakenMs: Long, dateAddedSec: Long): ImportedPoint? {
            if (latLong == null || latLong.size < 2) return null
            val (lat, lng) = latLong[0] to latLong[1]
            if (lat.isNaN() || lng.isNaN()) return null
            if (lat == 0.0 && lng == 0.0) return null
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
            val at = when {
                dateTakenMs > 0 -> dateTakenMs
                dateAddedSec > 0 -> dateAddedSec * MS_PER_SECOND
                else -> return null
            }
            return ImportedPoint(lat, lng, at)
        }
    }
}
