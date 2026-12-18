package com.tripex.pose.service

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tripex.pose.BuildConfig
import com.tripex.pose.R
import com.tripex.pose.core.di.DefaultDispatcher
import com.tripex.pose.core.logging.Logger
import com.tripex.pose.domain.location.DomainLocation
import com.tripex.pose.domain.location.DwellDetector
import com.tripex.pose.domain.location.LocationConfig
import com.tripex.pose.domain.location.LocationFilter
import com.tripex.pose.domain.location.LocationTracker
import com.tripex.pose.domain.location.TrackingIntentRepository
import com.tripex.pose.domain.location.TrackingSession
import com.tripex.pose.domain.location.TrackingSessionRepository
import com.tripex.pose.domain.location.TrackingState
import com.tripex.pose.domain.location.TrackingStateHolder
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.location.FlightDetector
import com.tripex.pose.domain.location.TravelWindow
import com.tripex.pose.domain.repository.FlightArc
import com.tripex.pose.domain.repository.FlightArcRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import com.tripex.pose.domain.usecase.AutoUnlockCityUseCase
import com.tripex.pose.domain.usecase.StampCountryUseCase
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import com.tripex.pose.domain.usecase.UnlockAreaUseCase
import com.tripex.pose.settings.AppLanguageApplier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The location Foreground Service (ETAP 7).
 *
 * What makes it survive the app being swiped out of the recents list is not one trick but four,
 * and each one covers a different failure:
 *
 * 1. `stopWithTask="false"` + `START_STICKY` — the service is not tied to the task, and Android
 *    revives it if the process is killed anyway.
 * 2. A **persisted intent** ([TrackingIntentRepository]) — on a revival there is no Intent and no
 *    UI left to ask, so the answer has to already be on disk. Without it the service either
 *    resumes for somebody who switched tracking off, or stops for somebody who did not.
 * 3. A **persisted session** ([TrackingSessionRepository]) — the trail is bridged across the
 *    restart and the dwell timer picks up where it left off instead of at zero.
 * 4. A **partial wake lock** — with the screen off and the CPU asleep, a subscribed collector
 *    still stops collecting.
 *
 * The one thing it cannot do is out-argue an OEM battery manager. That is what the
 * battery-optimisation exemption in the UI is for, and why this class reports GPS silence rather
 * than assuming a live subscription means live fixes.
 */
@AndroidEntryPoint
class TrackingService : Service() {

    @Inject lateinit var locationTracker: LocationTracker
    @Inject lateinit var unlockArea: UnlockAreaUseCase
    @Inject lateinit var trackingState: TrackingStateHolder
    @Inject lateinit var locationFilter: LocationFilter
    @Inject lateinit var dwellDetector: DwellDetector
    @Inject lateinit var autoUnlockCity: AutoUnlockCityUseCase
    @Inject lateinit var trackingIntent: TrackingIntentRepository
    @Inject lateinit var trackingSession: TrackingSessionRepository
    @Inject lateinit var logger: Logger
    @Inject lateinit var appLanguage: AppLanguageApplier
    @Inject lateinit var flightArcs: FlightArcRepository
    @Inject lateinit var unlockedPlaces: UnlockedPlaceRepository
    @Inject lateinit var stampCountry: StampCountryUseCase
    @Inject @field:DefaultDispatcher lateinit var defaultDispatcher: CoroutineDispatcher

    private val serviceScope by lazy { CoroutineScope(SupervisorJob() + defaultDispatcher) }
    private var locationJob: Job? = null
    private var watchdogJob: Job? = null

    /** Only for the jitter filter; bridging uses [session], which survives a restart. */
    private var lastAccepted: DomainLocation? = null
    private var session: TrackingSession = TrackingSession.EMPTY
    private var lastFixAtMs: Long = 0L
    private var lastNotificationAtMs: Long = 0L
    private var wakeLock: PowerManager.WakeLock? = null
    private val modeClassifier = com.tripex.pose.domain.location.TravelModeClassifier()

    /** Today's distance for the notification. Lost with the process — acceptable (E6). */
    private var dayStartMs: Long = 0L
    private var todayMeters: Double = 0.0

    /** When this trip ends by itself; read from disk when tracking starts. */
    private var travelUntil: Long? = null

    /**
     * The context the notification resolves its strings against.
     *
     * A service has no Activity, so below API 33 nothing has installed the chosen language on
     * this process and `getString` would answer in the default one — a Polish notification over
     * an English app (V3.5.6). Read fresh each time so changing the language in settings is
     * picked up by the next update rather than at the next service restart.
     */
    private val strings: Context get() = appLanguage.localize(this)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        TrackingNotification.ensureChannel(strings)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must run before any I/O — Android 14 kills the process if FGS is late.
        try {
            ServiceCompat.startForeground(
                this,
                TrackingNotification.NOTIFICATION_ID,
                TrackingNotification.build(
                    strings,
                    strings.getString(R.string.tracking_notification_starting),
                ),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (denied: SecurityException) {
            // Revived with the app closed: without "always" location the system refuses a
            // location service from the background. The trip is kept; opening the app resumes
            // it (MainActivity.onStart). Asking for background location is not worth it (E6).
            logger.w(TAG, "Cannot run in the background: ${denied.message}")
            postNotice(strings.getString(R.string.travel_paused))
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                // The only path that counts as "the player stopped". Everything else —
                // swipe, process death, reboot — is an interruption, not a decision.
                //
                // The stop happens *inside* the coroutine, after the write: stopSelf() leads to
                // onDestroy(), which cancels serviceScope. Stopping first would cancel the very
                // write that makes the stop stick, and the service would come back.
                serviceScope.launch {
                    trackingIntent.set(false)
                    trackingIntent.setTravelUntil(null)
                    trackingSession.clear()
                    stopTrackingInternal()
                }
                return START_NOT_STICKY
            }

            ACTION_START -> return startIfPermitted()

            // Revived by the system with no Intent: ask the disk what the player wanted.
            else -> {
                logger.i(TAG, "Revived without an Intent — restoring intent from disk")
                serviceScope.launch {
                    if (trackingIntent.isRequested() && !trackingIntent.isTripConfigured()) {
                        // Left behind by the old always-on tracking — not a trip.
                        trackingIntent.set(false)
                        stopTrackingInternal()
                    } else if (trackingIntent.isRequested() &&
                        TravelWindow.isExpired(System.currentTimeMillis(), trackingIntent.travelUntil())
                    ) {
                        finishExpiredTrip()
                    } else if (trackingIntent.isRequested()) {
                        startIfPermitted()
                    } else {
                        logger.i(TAG, "Tracking was switched off — not resuming")
                        stopTrackingInternal()
                    }
                }
                return START_STICKY
            }
        }
    }

    private fun startIfPermitted(): Int {
        if (!hasFineLocationPermission()) {
            trackingState.update(TrackingState.PermissionMissing)
            updateNotification(strings.getString(R.string.tracking_notification_permission_missing))
            stopTrackingInternal()
            return START_NOT_STICKY
        }
        serviceScope.launch { trackingIntent.set(true) }
        startTrackingInternal()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        logger.i(TAG, "Task removed — tracking continues in foreground")
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        locationJob?.cancel()
        locationJob = null
        watchdogJob?.cancel()
        watchdogJob = null
        releaseWakeLock()
        trackingState.update(TrackingState.Idle)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startTrackingInternal() {
        if (locationJob?.isActive == true) return

        trackingState.update(TrackingState.Tracking)
        acquireWakeLock()
        updateNotification(strings.getString(R.string.tracking_notification_active))

        locationJob = serviceScope.launch {
            // Restored *before* the first fix arrives, so the very first fix after a restart can
            // already bridge back to where the trail left off (V3.7.3).
            session = trackingSession.load()
            session.lastFix?.let {
                logger.i(TAG, "Restored trail anchor, age=${System.currentTimeMillis() - it.atMs} ms")
            }
            travelUntil = trackingIntent.travelUntil()
            refreshTravelNotification()

            locationTracker.locationUpdates(LocationConfig.TRAVEL)
                .catch { error ->
                    if (error is SecurityException) {
                        // The trip stays on; the app resumes it the next time it is opened.
                        trackingState.update(TrackingState.PermissionMissing)
                        postNotice(strings.getString(R.string.travel_paused))
                        stopTrackingInternal()
                    } else {
                        logger.e(TAG, "Location stream failed", error)
                    }
                }
                .collect { location -> onFix(location) }
        }

        startSilenceWatchdog()
    }

    private suspend fun onFix(location: DomainLocation) {
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        // Before the filter on purpose: standing still rejects every fix on jitter, and a
        // watchdog fed only accepted fixes would call that a dead GPS and resubscribe forever.
        lastFixAtMs = SystemClock.elapsedRealtime()

        if (!locationFilter.shouldAccept(
                candidate = location,
                lastAccepted = lastAccepted,
                nowElapsedRealtimeNanos = nowNanos,
                allowMock = BuildConfig.DEBUG,
            )
        ) {
            return
        }

        val nowMs = System.currentTimeMillis()
        if (TravelWindow.isExpired(nowMs, travelUntil)) {
            finishExpiredTrip()
            return
        }

        // A flight: both ends become points, the line between them a dashed arc, never a
        // corridor across everything below the plane.
        val last = session.lastFix
        val flew = last != null && FlightDetector.isFlight(
            from = last,
            toLat = location.latitude,
            toLng = location.longitude,
            nowMs = nowMs,
            anySpeed = BuildConfig.DEBUG,
        )
        if (last != null && flew) {
            flightArcs.add(FlightArc(last.latitude, last.longitude, location.latitude, location.longitude, nowMs))
            unlockArea.single(last.latitude, last.longitude, nowMs)
            unlockArea.single(location.latitude, location.longitude, nowMs)
            logger.i(TAG, "Flight detected")
        }

        stampCountryQuietly(location, nowMs)

        val previous = if (flew) null else session.bridgeableFix(nowMs)
        val mode = modeClassifier.update(previous, location, nowMs)
        val newlyUnlocked = if (flew) 0 else unlockArea(location, previous, mode, nowMs)
        lastAccepted = location
        countDistance(previous, location, nowMs)

        val dwell = updateDwell(location, nowMs)
        session = TrackingSession(
            lastFix = TrackingSession.Fix(location.latitude, location.longitude, nowMs),
            dwell = dwell,
        )
        trackingSession.save(session)

        if (newlyUnlocked > 0 || flew) maybeUpdateUnlockedNotification()
    }

    /**
     * The passport stamp for the country the fix is in (E8). A failed lookup must never reach the
     * collector: an exception out of `onFix` ends the whole location subscription, and the trip
     * would stop recording without a word.
     */
    private suspend fun stampCountryQuietly(location: DomainLocation, nowMs: Long) {
        try {
            stampCountry(location.latitude, location.longitude, nowMs)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            logger.w(TAG, "Passport lookup failed: ${failure.message}")
        }
    }

    private fun countDistance(previous: TrackingSession.Fix?, location: DomainLocation, nowMs: Long) {
        val midnight = startOfDay(nowMs)
        if (midnight != dayStartMs) {
            dayStartMs = midnight
            todayMeters = 0.0
        }
        if (previous != null && previous.atMs >= midnight) {
            todayMeters += TrailCorridor.distanceMeters(
                previous.latitude, previous.longitude, location.latitude, location.longitude,
            )
        }
    }

    private fun startOfDay(nowMs: Long): Long =
        java.util.Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

    /** "Today: 2 towns · 14 km" — the only numbers worth a glance while travelling. */
    private suspend fun refreshTravelNotification() {
        val midnight = startOfDay(System.currentTimeMillis())
        val cities = runCatching {
            unlockedPlaces.observeAll().first().count {
                it.source == UnlockedPlaceRepository.Source.Auto && it.unlockedAt >= midnight
            }
        }.getOrDefault(0)
        val km = (todayMeters / 1_000.0).roundToInt()
        val text = strings.resources.getQuantityString(R.plurals.travel_today_cities, cities, cities) +
            " · " + strings.getString(R.string.travel_today_km, km)
        updateNotification(text)
    }

    /** The trip's time is up: stop, forget the trip, and say so once, quietly. */
    private suspend fun finishExpiredTrip() {
        // Everything that writes first: stopping cancels the coroutine this runs in.
        val days = trackingIntent.observeTravelDays().first() ?: TravelWindow.DEFAULT_DAYS
        trackingIntent.set(false)
        trackingIntent.setTravelUntil(null)
        trackingSession.clear()
        logger.i(TAG, "Trip ended by itself")
        postNotice(strings.resources.getQuantityString(R.plurals.travel_ended, days, days))
        stopTrackingInternal()
    }

    /**
     * Standing still in a town claims the whole town.
     *
     * Everything here runs on [defaultDispatcher] inside the service scope — the main thread
     * never sees a fix, a reverse geocode or a database write.
     */
    private suspend fun updateDwell(
        location: DomainLocation,
        nowMs: Long,
    ): DwellDetector.State {
        val (next, dwelled) = dwellDetector.update(
            state = session.dwell,
            lat = location.latitude,
            lng = location.longitude,
            nowMs = nowMs,
            dwellMillis = debugDwellMillis() ?: DwellDetector.DWELL_MILLIS,
        )
        if (!dwelled) return next

        when (val result = autoUnlockCity(location.latitude, location.longitude)) {
            is AutoUnlockCityUseCase.Result.Unlocked ->
                logger.i(TAG, "Auto-unlocked ${result.name} (r=${result.radiusMeters.toInt()} m)")
            AutoUnlockCityUseCase.Result.AlreadyOwned -> Unit
            AutoUnlockCityUseCase.Result.NothingHere -> Unit
            AutoUnlockCityUseCase.Result.Offline -> Unit
        }
        return next
    }

    /**
     * Debug builds only: `adb shell setprop debug.tripail.dwell_s 20` shortens the stop, so a
     * city can be tested on the emulator without waiting minutes per attempt.
     */
    private fun debugDwellMillis(): Long? {
        if (!BuildConfig.DEBUG) return null
        val value = runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("get", String::class.java)
                .invoke(null, DEBUG_DWELL_PROPERTY) as? String
        }.getOrNull()
        return value?.toLongOrNull()?.takeIf { it > 0 }?.let { it * 1_000 }
    }

    /**
     * A subscription that stopped delivering looks exactly like standing indoors — until it has
     * looked that way for too long. Saying so in the notification is the difference between
     * discovering the problem now and discovering it after the trip.
     */
    private fun startSilenceWatchdog() {
        watchdogJob?.cancel()
        lastFixAtMs = SystemClock.elapsedRealtime()
        watchdogJob = serviceScope.launch {
            var reported = false
            while (isActive) {
                delay(WATCHDOG_TICK_MS)
                if (TravelWindow.isExpired(System.currentTimeMillis(), travelUntil)) {
                    finishExpiredTrip()
                    break
                }
                val silentFor = SystemClock.elapsedRealtime() - lastFixAtMs
                if (silentFor >= LocationConfig.GPS_SILENCE_TIMEOUT_MS) {
                    // Once per silent episode. Re-subscribing every tick would be a storm, and
                    // a provider that is genuinely down does not recover faster for being asked
                    // twice a minute.
                    if (!reported) {
                        logger.w(TAG, "No fix for $silentFor ms — resubscribing")
                        updateNotification(strings.getString(R.string.tracking_notification_no_signal))
                        reported = true
                        restartLocationStream()
                    }
                } else if (reported) {
                    reported = false
                    refreshTravelNotification()
                }
            }
        }
    }

    /** Re-subscribes without touching the wake lock, the session or the watchdog. */
    private fun restartLocationStream() {
        locationJob?.cancel()
        locationJob = serviceScope.launch {
            locationTracker.locationUpdates(LocationConfig.TRAVEL)
                .catch { error -> logger.e(TAG, "Location stream failed on resubscribe", error) }
                .collect { location -> onFix(location) }
        }
    }

    private fun stopTrackingInternal() {
        locationJob?.cancel()
        locationJob = null
        watchdogJob?.cancel()
        watchdogJob = null
        lastAccepted = null
        session = TrackingSession.EMPTY
        releaseWakeLock()
        trackingState.update(TrackingState.Idle)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val power = getSystemService(PowerManager::class.java) ?: return
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            // Belt and braces: a lock that outlives its release path drains the battery it was
            // taken to protect. The service releases it explicitly; this is the backstop.
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
            .onFailure { logger.w(TAG, "Wake lock release failed: ${it.message}") }
        wakeLock = null
    }

    private suspend fun maybeUpdateUnlockedNotification() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastNotificationAtMs < NOTIFICATION_THROTTLE_MS) return
        lastNotificationAtMs = now
        refreshTravelNotification()
    }

    /** A one-off, dismissible message — the trip ended or paused. */
    @android.annotation.SuppressLint("MissingPermission")
    private fun postNotice(text: String) {
        if (!canPostNotifications()) return
        runCatching {
            TrackingNotification.ensureChannel(strings)
            NotificationManagerCompat.from(this).notify(
                TrackingNotification.NOTICE_ID,
                TrackingNotification.buildNotice(strings, text),
            )
        }.onFailure { logger.w(TAG, "Could not post a notice: ${it.message}") }
    }

    /**
     * Updates the ongoing notification's text.
     *
     * Guarded because from Android 13 posting one needs `POST_NOTIFICATIONS`, and the player can
     * refuse it. Refusing does not stop the tracking — the foreground service runs either way —
     * it only means there is nothing to update, so this returns instead of throwing.
     *
     * The suppression is for the guard being in [canPostNotifications] rather than inline, which
     * lint cannot follow across a function boundary. The check is real, and the call is wrapped
     * as well, so a revoked permission mid-flight cannot bring the service down either.
     */
    @android.annotation.SuppressLint("MissingPermission")
    private fun updateNotification(text: String) {
        if (!canPostNotifications()) return
        runCatching {
            NotificationManagerCompat.from(this).notify(
                TrackingNotification.NOTIFICATION_ID,
                TrackingNotification.build(strings, text),
            )
        }.onFailure { logger.w(TAG, "Could not update the notification: ${it.message}") }
    }

    private fun canPostNotifications(): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    companion object {
        const val ACTION_START = "com.tripex.pose.action.START_TRACKING"
        const val ACTION_STOP = "com.tripex.pose.action.STOP_TRACKING"

        private const val TAG = "TrackingService"
        private const val NOTIFICATION_THROTTLE_MS = 10_000L
        private const val WATCHDOG_TICK_MS = 30_000L
        private const val WAKE_LOCK_TAG = "tripail:tracking"
        private const val DEBUG_DWELL_PROPERTY = "debug.tripail.dwell_s"

        /** Longer than any single trip; the explicit release is the real mechanism. */
        private const val WAKE_LOCK_TIMEOUT_MS = 12L * 60 * 60 * 1000
    }
}
