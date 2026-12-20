package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun observeExercises(): Flow<List<Exercise>>
    suspend fun getExercise(id: String): Exercise?

    /** Returns the library exercise with this name (case-insensitive), creating a custom one if needed. */
    suspend fun findOrCreate(name: String, muscleGroup: String? = null): Exercise

    /** Loads the bundled exercise library into the database on first launch. */
    suspend fun ensureSeeded()
}
