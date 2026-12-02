package com.tripex.pose.ui.celebration

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * A short, quiet two-note chime for a discovery — generated, so there is no audio file to ship.
 *
 * Silent whenever the phone is on silent or vibrate: a sound the player did not expect in a
 * quiet room is exactly the kind of surprise this app avoids.
 */
internal object DiscoverySound {

    /** Until the settings switch exists (E10), sound is on. */
    var enabled: Boolean = true

    private const val SAMPLE_RATE = 44_100
    private const val DURATION_S = 0.3
    private const val LOW_HZ = 660.0
    private const val HIGH_HZ = 880.0
    private const val VOLUME = 0.25
    private const val DECAY = 9.0

    private val samples: ShortArray by lazy { synthesize() }

    fun play(context: Context) {
        if (!enabled) return
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        runCatching {
            val data = samples
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.size * 2)
                .build()
            track.write(data, 0, data.size)
            track.setNotificationMarkerPosition(data.size)
            track.setPlaybackPositionUpdateListener(
                object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack) {
                        t.release()
                    }

                    override fun onPeriodicNotification(t: AudioTrack) = Unit
                },
            )
            track.play()
        }
    }

    /** First half the low note, second half the high one, each fading out exponentially. */
    private fun synthesize(): ShortArray {
        val total = (SAMPLE_RATE * DURATION_S).toInt()
        val half = total / 2
        return ShortArray(total) { i ->
            val inNote = if (i < half) i else i - half
            val hz = if (i < half) LOW_HZ else HIGH_HZ
            val t = inNote.toDouble() / SAMPLE_RATE
            // A few milliseconds of attack, so the note does not start with a click.
            val attack = (inNote / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
            val envelope = attack * exp(-DECAY * t)
            (sin(2 * PI * hz * t) * envelope * VOLUME * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
