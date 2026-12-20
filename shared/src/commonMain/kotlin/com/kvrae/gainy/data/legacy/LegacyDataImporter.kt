package com.kvrae.gainy.data.legacy

import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.dao.WorkoutDao
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.repository.ExerciseRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One-time import of the pre-Room JSON blob (key "gainy_state") into the database.
 * Legacy ids are reused and inserts ignore conflicts, so an interrupted import can safely re-run.
 * The original blob is left in place as a backup.
 */
class LegacyDataImporter(
    private val store: KeyValueStore,
    private val exercises: ExerciseRepository,
    private val routineDao: RoutineDao,
    private val workoutDao: WorkoutDao,
) {
    suspend fun importIfNeeded() {
        if (store.getString(IMPORTED_KEY) == "true") return
        val raw = store.getString(LEGACY_KEY)
        if (raw != null) {
            val state = runCatching { json.decodeFromString<LegacyState>(raw) }.getOrNull()
            if (state != null) import(state)
        }
        store.putString(IMPORTED_KEY, "true")
    }

    private suspend fun import(state: LegacyState) {
        state.templates.forEach { template ->
            val routineId = template.id.ifBlank { randomId() }
            val routineExercises = template.exercises.mapIndexed { index, exercise ->
                RoutineExerciseEntity(
                    id = exercise.id.ifBlank { randomId() },
                    routineId = routineId,
                    exerciseId = exercises.findOrCreate(exercise.name, exercise.muscleGroup).id,
                    position = index,
                    notes = exercise.notes,
                )
            }
            routineDao.save(
                RoutineEntity(
                    id = routineId,
                    name = template.name,
                    description = template.description,
                    createdAt = template.createdAt,
                    updatedAt = template.createdAt,
                ),
                routineExercises,
            )
        }

        val importedSets = mutableSetOf<Triple<String, Double, Int>>()
        state.history.forEach { session ->
            val workoutId = session.id.ifBlank { randomId() }
            val workoutExercises = mutableListOf<WorkoutExerciseEntity>()
            val sets = mutableListOf<WorkoutSetEntity>()
            session.exercises.forEachIndexed { index, entry ->
                val exercise = exercises.findOrCreate(entry.name)
                val workoutExerciseId = entry.id.ifBlank { randomId() }
                workoutExercises += WorkoutExerciseEntity(
                    id = workoutExerciseId,
                    workoutId = workoutId,
                    exerciseId = exercise.id,
                    position = index,
                    notes = entry.notes,
                )
                entry.sets.forEachIndexed { setIndex, set ->
                    sets += WorkoutSetEntity(
                        id = set.id.ifBlank { randomId() },
                        workoutExerciseId = workoutExerciseId,
                        position = setIndex,
                        reps = set.reps,
                        weight = set.weight,
                        type = if (set.isWarmup) SetType.WARMUP.name else SetType.NORMAL.name,
                        rir = set.rir.takeIf { it > 0 },
                        completedAt = session.startedAt,
                    )
                    if (!set.isWarmup) importedSets += Triple(exercise.name.lowercase(), set.weight, set.reps)
                }
            }
            workoutDao.insertFull(
                WorkoutEntity(
                    id = workoutId,
                    title = session.title,
                    routineId = null,
                    startedAt = session.startedAt,
                    endedAt = session.endedAt.takeIf { it > 0L }
                        ?: (session.startedAt + session.durationSeconds * 1000),
                    durationSeconds = session.durationSeconds,
                    notes = session.notes,
                ),
                workoutExercises,
                sets,
            )
        }

        // The old app recorded PRs even for sets in workouts that were never finished.
        // Keep those by importing them as sets of one "Imported personal records" workout.
        val orphanRecords = state.personalRecords.filter {
            Triple(it.exerciseName.trim().lowercase(), it.weight, it.reps) !in importedSets
        }
        if (orphanRecords.isNotEmpty()) importOrphanRecords(orphanRecords)
    }

    private suspend fun importOrphanRecords(records: List<LegacyPersonalRecord>) {
        val workoutId = "legacy-prs"
        val date = records.maxOf { it.date }
        val workoutExercises = mutableListOf<WorkoutExerciseEntity>()
        val sets = mutableListOf<WorkoutSetEntity>()
        records.forEachIndexed { index, record ->
            val workoutExerciseId = "legacy-pr-${record.id.ifBlank { index.toString() }}"
            workoutExercises += WorkoutExerciseEntity(
                id = workoutExerciseId,
                workoutId = workoutId,
                exerciseId = exercises.findOrCreate(record.exerciseName).id,
                position = index,
                notes = "",
            )
            sets += WorkoutSetEntity(
                id = "$workoutExerciseId-set",
                workoutExerciseId = workoutExerciseId,
                position = 0,
                reps = record.reps,
                weight = record.weight,
                type = SetType.NORMAL.name,
                rir = null,
                completedAt = record.date,
            )
        }
        workoutDao.insertFull(
            WorkoutEntity(
                id = workoutId,
                title = "Imported personal records",
                routineId = null,
                startedAt = date,
                endedAt = date,
                durationSeconds = 0,
                notes = "Personal records carried over from an earlier version of Gainy.",
            ),
            workoutExercises,
            sets,
        )
    }

    companion object {
        const val LEGACY_KEY = "gainy_state"
        const val IMPORTED_KEY = "gainy_state_imported_to_db"
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    }
}

// Shapes of the legacy JSON document, kept only for the import above.

@Serializable
internal data class LegacyState(
    val templates: List<LegacyTemplate> = emptyList(),
    val history: List<LegacySession> = emptyList(),
    val personalRecords: List<LegacyPersonalRecord> = emptyList(),
)

@Serializable
internal data class LegacyTemplate(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val exercises: List<LegacyExerciseTemplate> = emptyList(),
    val createdAt: Long = 0,
)

@Serializable
internal data class LegacyExerciseTemplate(
    val id: String = "",
    val name: String = "",
    val muscleGroup: String = "General",
    val notes: String = "",
)

@Serializable
internal data class LegacySession(
    val id: String = "",
    val title: String = "",
    val startedAt: Long = 0,
    val endedAt: Long = 0,
    val durationSeconds: Long = 0,
    val notes: String = "",
    val exercises: List<LegacyExerciseEntry> = emptyList(),
)

@Serializable
internal data class LegacyExerciseEntry(
    val id: String = "",
    val name: String = "",
    val notes: String = "",
    val sets: List<LegacySet> = emptyList(),
)

@Serializable
internal data class LegacySet(
    val id: String = "",
    val reps: Int = 0,
    val weight: Double = 0.0,
    val isWarmup: Boolean = false,
    val rir: Int = 0,
)

@Serializable
internal data class LegacyPersonalRecord(
    val id: String = "",
    val exerciseName: String = "",
    val weight: Double = 0.0,
    val reps: Int = 0,
    val estimated1RM: Double = 0.0,
    val date: Long = 0,
)
