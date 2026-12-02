package com.tripex.pose.data.repository

import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.data.local.FlightArcDao
import com.tripex.pose.data.local.FlightArcEntity
import com.tripex.pose.domain.repository.FlightArc
import com.tripex.pose.domain.repository.FlightArcRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
internal class FlightArcRepositoryImpl
    @Inject
    constructor(
        private val dao: FlightArcDao,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : FlightArcRepository {

        override suspend fun add(arc: FlightArc) {
            withContext(ioDispatcher) {
                dao.insert(FlightArcEntity(0, arc.fromLat, arc.fromLng, arc.toLat, arc.toLng, arc.atMs))
            }
        }

        override fun observeAll(): Flow<List<FlightArc>> =
            dao.observeAll().map { rows ->
                rows.map { FlightArc(it.fromLat, it.fromLng, it.toLat, it.toLng, it.at) }
            }
    }
