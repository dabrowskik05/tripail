package com.tripex.pose.data.di

import android.content.Context
import androidx.room.Room
import com.tripex.pose.data.local.AreaStatsDao
import com.tripex.pose.data.local.GeocodeCacheDao
import com.tripex.pose.data.local.Migrations
import com.tripex.pose.data.local.TripexPoseDatabase
import com.tripex.pose.data.local.UnlockedHexDao
import com.tripex.pose.data.local.UnlockedPlaceDao
import com.tripex.pose.data.local.UnlockedRegionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        h3: com.tripex.pose.domain.geo.H3Converter,
    ): TripexPoseDatabase =
        Room.databaseBuilder(
            context,
            TripexPoseDatabase::class.java,
            "tripex_pose.db",
        ).addMigrations(*Migrations.all(h3::cellCenter))
            .build()

    @Provides
    fun provideUnlockedHexDao(database: TripexPoseDatabase): UnlockedHexDao =
        database.unlockedHexDao()

    @Provides
    fun provideTrailPointDao(database: TripexPoseDatabase): com.tripex.pose.data.local.TrailPointDao =
        database.trailPointDao()

    @Provides
    fun provideAreaStatsDao(database: TripexPoseDatabase): AreaStatsDao =
        database.areaStatsDao()

    @Provides
    fun provideUnlockedRegionDao(database: TripexPoseDatabase): UnlockedRegionDao =
        database.unlockedRegionDao()

    @Provides
    fun provideUnlockedPlaceDao(database: TripexPoseDatabase): UnlockedPlaceDao =
        database.unlockedPlaceDao()

    @Provides
    fun provideFlightArcDao(database: TripexPoseDatabase): com.tripex.pose.data.local.FlightArcDao =
        database.flightArcDao()

    @Provides
    fun providePlaceNoteDao(database: TripexPoseDatabase): com.tripex.pose.data.local.PlaceNoteDao =
        database.placeNoteDao()

    @Provides
    fun provideCountryStampDao(database: TripexPoseDatabase): com.tripex.pose.data.local.CountryStampDao =
        database.countryStampDao()

    @Provides
    fun provideGeocodeCacheDao(database: TripexPoseDatabase): GeocodeCacheDao =
        database.geocodeCacheDao()
}
