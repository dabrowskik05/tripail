package com.tripex.pose.data.repository

import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.data.local.CountryStampDao
import com.tripex.pose.data.local.CountryStampEntity
import com.tripex.pose.domain.repository.CountryStamp
import com.tripex.pose.domain.repository.CountryStampRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
internal class CountryStampRepositoryImpl
    @Inject
    constructor(
        private val dao: CountryStampDao,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : CountryStampRepository {

        override suspend fun add(iso2: String, atMs: Long): Boolean = withContext(ioDispatcher) {
            dao.insert(CountryStampEntity(iso2.uppercase(), atMs)) != IGNORED
        }

        override fun observeAll(): Flow<List<CountryStamp>> =
            dao.observeAll().map { rows -> rows.map { CountryStamp(it.iso2, it.firstAt) } }

        private companion object {
            const val IGNORED = -1L
        }
    }
