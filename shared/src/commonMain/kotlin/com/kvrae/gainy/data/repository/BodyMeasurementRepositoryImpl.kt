package com.kvrae.gainy.data.repository

import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.BodyMeasurementDao
import com.kvrae.gainy.data.local.entity.BodyMeasurementEntity
import com.kvrae.gainy.domain.model.BodyMeasurement
import com.kvrae.gainy.domain.model.MeasurementType
import com.kvrae.gainy.domain.repository.BodyMeasurementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BodyMeasurementRepositoryImpl(private val dao: BodyMeasurementDao) : BodyMeasurementRepository {

    override fun observeMeasurements(): Flow<List<BodyMeasurement>> = dao.observeAll().map { rows ->
        rows.mapNotNull { row ->
            val type = MeasurementType.entries.firstOrNull { it.name == row.type } ?: return@mapNotNull null
            BodyMeasurement(row.id, type, row.value, row.date)
        }
    }

    override suspend fun add(type: MeasurementType, value: Double, date: Long) {
        dao.upsert(BodyMeasurementEntity(id = randomId(), type = type.name, value = value, date = date))
    }

    override suspend fun delete(id: String) = dao.delete(id)
}
