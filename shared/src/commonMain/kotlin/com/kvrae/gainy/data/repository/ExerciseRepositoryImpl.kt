package com.kvrae.gainy.data.repository

import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.ExerciseDao
import com.kvrae.gainy.data.local.entity.ExerciseEntity
import com.kvrae.gainy.data.local.toDomain
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.repository.ExerciseRepository
import com.kvrae.gainy.resources.Res
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class ExerciseRepositoryImpl(
    private val dao: ExerciseDao,
    private val loadLibrary: suspend () -> ByteArray = { Res.readBytes(LIBRARY_PATH) },
) : ExerciseRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getExercise(id: String): Exercise? = dao.getById(id)?.toDomain()

    override suspend fun findOrCreate(name: String, muscleGroup: String?): Exercise {
        val trimmed = name.trim()
        dao.findByName(trimmed)?.let { return it.toDomain() }
        val custom = ExerciseEntity(
            id = "custom:${randomId()}",
            name = trimmed,
            category = "strength",
            equipment = null,
            level = null,
            mechanic = null,
            force = null,
            primaryMuscles = listOfNotNull(
                muscleGroup?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && it != "general" }
            ),
            secondaryMuscles = emptyList(),
            instructions = emptyList(),
            isCustom = true,
        )
        dao.insert(custom)
        return custom.toDomain()
    }

    override suspend fun ensureSeeded() {
        if (dao.countBuiltIn() > 0) return
        val library = json.decodeFromString<List<LibraryExercise>>(loadLibrary().decodeToString())
        dao.insertAll(library.map { it.toEntity() })
    }

    @Serializable
    private data class LibraryExercise(
        val id: String,
        val name: String,
        val category: String = "strength",
        val equipment: String? = null,
        val level: String? = null,
        val mechanic: String? = null,
        val force: String? = null,
        val primaryMuscles: List<String> = emptyList(),
        val secondaryMuscles: List<String> = emptyList(),
        val instructions: List<String> = emptyList(),
    ) {
        fun toEntity() = ExerciseEntity(
            id = "$LIBRARY_ID_PREFIX$id",
            name = name,
            category = category,
            equipment = equipment,
            level = level,
            mechanic = mechanic,
            force = force,
            primaryMuscles = primaryMuscles,
            secondaryMuscles = secondaryMuscles,
            instructions = instructions,
            isCustom = false,
        )
    }

    companion object {
        const val LIBRARY_PATH = "files/exercises.json"
        const val LIBRARY_ID_PREFIX = "fedb:"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
