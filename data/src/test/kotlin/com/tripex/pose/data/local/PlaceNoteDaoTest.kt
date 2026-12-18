package com.tripex.pose.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tripex.pose.data.repository.PlaceNoteRepositoryImpl
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaceNoteDaoTest {

    private lateinit var database: TripexPoseDatabase
    private lateinit var notes: PlaceNoteRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TripexPoseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        notes = PlaceNoteRepositoryImpl(database.placeNoteDao(), UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `no note reads as an empty text`() = runTest(UnconfinedTestDispatcher()) {
        assertEquals("", notes.get("osm:R1"))
    }

    @Test
    fun `a note is kept and replaced`() = runTest(UnconfinedTestDispatcher()) {
        notes.save("osm:R1", "Pierogi at the market")
        assertEquals("Pierogi at the market", notes.get("osm:R1"))

        notes.save("osm:R1", "Pierogi and a castle")
        assertEquals("Pierogi and a castle", notes.get("osm:R1"))
        assertEquals("another town has its own", "", notes.get("osm:R2"))
    }

    @Test
    fun `saving blank text removes the note`() = runTest(UnconfinedTestDispatcher()) {
        notes.save("osm:R1", "something")
        notes.save("osm:R1", "   ")

        assertEquals("", notes.get("osm:R1"))
    }

    @Test
    fun `the first date of a country moves earlier but never later`() = runTest(UnconfinedTestDispatcher()) {
        val dao = database.countryStampDao()
        dao.insert(CountryStampEntity("PL", 1_000L))

        dao.moveEarlier("PL", 500L)
        dao.moveEarlier("PL", 900L)

        assertEquals(500L, dao.observeAll().first().single().firstAt)
    }
}
