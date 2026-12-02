package com.tripex.pose.ui.map

import app.cash.turbine.test
import com.tripex.pose.domain.location.TrackingController
import com.tripex.pose.domain.location.TrackingSetupRepository
import com.tripex.pose.domain.location.TrackingState
import com.tripex.pose.domain.location.TrackingStateHolder
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * The explore level only. Search moved to `SearchViewModel` when the top bar became shared
 * (V3.2.2), so the tests that used to live here moved with it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val trackingController = mockk<TrackingController>(relaxed = true)
    private val trackingStateHolder = TrackingStateHolder()
    private val trackingSetup = FakeTrackingSetup()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** E6: a trip is switched on with the "Discover" button, never by opening a screen. */
    @Test
    fun `having location permission does not start tracking`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onIntent(
            MapContract.Intent.PermissionsUpdated(fineGranted = true, coarseOnly = false),
        )
        advanceUntilIdle()

        verify(exactly = 0) { trackingController.startTracking() }
    }

    @Test
    fun `missing location is not asked for on its own`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onIntent(
                MapContract.Intent.PermissionsUpdated(fineGranted = false, coarseOnly = false),
            )
            advanceUntilIdle()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `coarse-only permission is reported as needing precise location`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.state.test {
            skipItems(1)
            viewModel.onIntent(
                MapContract.Intent.PermissionsUpdated(fineGranted = false, coarseOnly = true),
            )
            advanceUntilIdle()

            assertEquals(
                MapContract.StatusMessage.PreciseLocationRequired,
                expectMostRecentItem().statusMessage,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `active tracking is reported`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.state.test {
            skipItems(1)
            trackingStateHolder.update(TrackingState.Tracking)
            advanceUntilIdle()

            assertEquals(
                MapContract.StatusMessage.TrackingActive,
                expectMostRecentItem().statusMessage,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no background prompt is ever raised`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.state.test {
            skipItems(1)
            viewModel.onIntent(
                MapContract.Intent.PermissionsUpdated(
                    fineGranted = true,
                    coarseOnly = false,
                    backgroundGranted = true,
                ),
            )
            advanceUntilIdle()

            assertNull(expectMostRecentItem().backgroundPrompt)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun createViewModel() = MapViewModel(
        trackingController = trackingController,
        trackingSetup = trackingSetup,
        trackingStateHolder = trackingStateHolder,
    )

    private class FakeTrackingSetup(var seen: Boolean = false) : TrackingSetupRepository {
        override suspend fun hasSeenReliabilityPrompt(): Boolean = seen

        override suspend fun markReliabilityPromptSeen() {
            seen = true
        }
    }
}
