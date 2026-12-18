package com.tripex.pose.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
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

@Dao
internal interface CountryStampDao {
    /** `-1` when the country already has its stamp. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(stamp: CountryStampEntity): Long

    /** An imported trip can turn out to be older than the stamp: the earlier date wins, never the later. */
    @Query("UPDATE country_stamp SET firstAt = :atMs WHERE iso2 = :iso2 AND firstAt > :atMs")
    suspend fun moveEarlier(iso2: String, atMs: Long): Int

    @Query("SELECT * FROM country_stamp ORDER BY firstAt")
    fun observeAll(): Flow<List<CountryStampEntity>>
}

/** The player's own note on a place (E10; table created in v8). */
@Entity(tableName = "place_note")
internal data class PlaceNoteEntity(
    @PrimaryKey val placeId: String,
    val text: String,
    val updatedAt: Long,
)

@Dao
internal interface PlaceNoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: PlaceNoteEntity)

    @Query("DELETE FROM place_note WHERE placeId = :placeId")
    suspend fun delete(placeId: String)

    @Query("SELECT * FROM place_note WHERE placeId = :placeId")
    suspend fun find(placeId: String): PlaceNoteEntity?
}
