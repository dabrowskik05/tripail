package com.tripex.pose.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** One flight, drawn as a dashed arc (E6). */
@Entity(tableName = "flight_arc")
internal data class FlightArcEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromLat: Double,
    val fromLng: Double,
    val toLat: Double,
    val toLng: Double,
    val at: Long,
)

@Dao
internal interface FlightArcDao {
    @Insert
    suspend fun insert(arc: FlightArcEntity): Long

    @Query("SELECT * FROM flight_arc ORDER BY at")
    fun observeAll(): Flow<List<FlightArcEntity>>
}

/** First time the player was in a country — the passport stamp (E8; table created in v8). */
@Entity(tableName = "country_stamp")
internal data class CountryStampEntity(
    @PrimaryKey val iso2: String,
    val firstAt: Long,
)

/** The player's own note on a place (E10; table created in v8). */
@Entity(tableName = "place_note")
internal data class PlaceNoteEntity(
    @PrimaryKey val placeId: String,
    val text: String,
    val updatedAt: Long,
)
