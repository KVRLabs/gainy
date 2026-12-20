package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.BodyMeasurement
import com.kvrae.gainy.domain.model.MeasurementType
import kotlinx.coroutines.flow.Flow

interface BodyMeasurementRepository {
    /** All measurements, oldest first. */
    fun observeMeasurements(): Flow<List<BodyMeasurement>>

    /** Saves a value in storage units (kg, %, cm). */
    suspend fun add(type: MeasurementType, value: Double, date: Long)
    suspend fun delete(id: String)
}
