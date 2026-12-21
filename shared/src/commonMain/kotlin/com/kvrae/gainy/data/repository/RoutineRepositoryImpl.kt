package com.kvrae.gainy.data.repository

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.toDomain
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.domain.model.RoutineExercise
import com.kvrae.gainy.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepositoryImpl(private val dao: RoutineDao) : RoutineRepository {

    override fun observeRoutines(): Flow<List<Routine>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getRoutine(id: String): Routine? = dao.getById(id)?.toDomain()

    override suspend fun saveRoutine(
        id: String?,
        name: String,
        description: String,
        exercises: List<RoutineExercise>,
    ): String {
        val now = currentTimeMillis()
        val existing = id?.let { dao.getById(it)?.routine }
        val routine = RoutineEntity(
            id = existing?.id ?: randomId(),
            name = name.trim(),
            description = description.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val entities = exercises.mapIndexed { index, entry ->
            RoutineExerciseEntity(
                id = randomId(),
                routineId = routine.id,
                exerciseId = entry.exercise.id,
                position = index,
                notes = entry.notes,
                targetSets = entry.targetSets.coerceIn(1, 20),
                targetReps = entry.targetReps,
                targetWeight = entry.targetWeight,
                restSeconds = entry.restSeconds,
                supersetGroup = entry.supersetGroup,
            )
        }
        dao.save(routine, entities)
        return routine.id
    }

    override suspend fun deleteRoutine(id: String) = dao.delete(id)
}
