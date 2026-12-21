package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.domain.model.RoutineExercise
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>
    suspend fun getRoutine(id: String): Routine?

    /** Creates a routine (when [id] is null) or replaces an existing one, keeping [exercises] in order. Returns its id. */
    suspend fun saveRoutine(id: String?, name: String, description: String, exercises: List<RoutineExercise>): String
    suspend fun deleteRoutine(id: String)
}
