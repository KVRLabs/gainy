package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>
    suspend fun getRoutine(id: String): Routine?

    /** Creates a routine (when [id] is null) or replaces an existing one. Returns its id. */
    suspend fun saveRoutine(id: String?, name: String, description: String, exerciseIds: List<String>): String
    suspend fun deleteRoutine(id: String)
}
