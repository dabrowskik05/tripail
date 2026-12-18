package com.tripex.pose.data.di

import com.tripex.pose.data.importer.GoogleTimelineParser
import com.tripex.pose.data.importer.PhotoLocationReader
import com.tripex.pose.data.settings.ImportStateStore
import com.tripex.pose.domain.importer.ImportStateRepository
import com.tripex.pose.domain.importer.PhotoLocationSource
import com.tripex.pose.domain.importer.TimelineFileParser
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Reading the past (E9): photos, an exported timeline, and what has been read already. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ImportModule {

    @Binds
    abstract fun bindPhotoSource(impl: PhotoLocationReader): PhotoLocationSource

    @Binds
    abstract fun bindTimelineParser(impl: GoogleTimelineParser): TimelineFileParser

    @Binds
    @Singleton
    abstract fun bindImportState(impl: ImportStateStore): ImportStateRepository
}
