package com.tripex.pose.data.repository

import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.data.local.PlaceNoteDao
import com.tripex.pose.data.local.PlaceNoteEntity
import com.tripex.pose.domain.repository.PlaceNoteRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
internal class PlaceNoteRepositoryImpl
    @Inject
    constructor(
        private val dao: PlaceNoteDao,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : PlaceNoteRepository {

        override suspend fun get(placeId: String): String =
            withContext(ioDispatcher) { dao.find(placeId)?.text.orEmpty() }

        override suspend fun save(placeId: String, text: String) {
            withContext(ioDispatcher) {
                if (text.isBlank()) {
                    dao.delete(placeId)
                } else {
                    dao.upsert(PlaceNoteEntity(placeId, text.trim(), System.currentTimeMillis()))
                }
            }
        }
    }
