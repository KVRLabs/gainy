package com.kvrae.gainy.fakes

import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.dao.WorkoutDao
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.entity.RoutineWithExercises
import com.kvrae.gainy.data.local.entity.SetWithExercise
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.local.entity.WorkoutWithExercises
import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

class InMemoryStore : KeyValueStore {
    val values = mutableMapOf<String, String>()
    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String) {
        values[key] = value
    }
}

class FakeExerciseRepository : ExerciseRepository {
    val exercises = mutableListOf<Exercise>()

    override fun observeExercises(): Flow<List<Exercise>> = flowOf(exercises.toList())
    override suspend fun getExercise(id: String): Exercise? = exercises.firstOrNull { it.id == id }
    override suspend fun ensureSeeded() = Unit

    override suspend fun findOrCreate(name: String, muscleGroup: String?): Exercise =
        exercises.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
            ?: exercise(id = "custom:${exercises.size}", name = name.trim(), isCustom = true).also { exercises += it }
}

fun exercise(id: String, name: String, muscles: List<String> = emptyList(), isCustom: Boolean = false) = Exercise(
    id = id,
    name = name,
    category = "strength",
    equipment = null,
    level = null,
    mechanic = null,
    force = null,
    primaryMuscles = muscles,
    secondaryMuscles = emptyList(),
    instructions = emptyList(),
    isCustom = isCustom,
)

class FakeRoutineDao : RoutineDao() {
    val routines = mutableMapOf<String, RoutineEntity>()
    val routineExercises = mutableListOf<RoutineExerciseEntity>()

    override fun observeAll(): Flow<List<RoutineWithExercises>> = flowOf(emptyList())
    override suspend fun getById(id: String): RoutineWithExercises? = null
    override suspend fun upsert(routine: RoutineEntity) {
        routines[routine.id] = routine
    }
    override suspend fun insertExercises(exercises: List<RoutineExerciseEntity>) {
        routineExercises += exercises
    }
    override suspend fun deleteExercises(routineId: String) {
        routineExercises.removeAll { it.routineId == routineId }
    }
    override suspend fun delete(id: String) {
        routines.remove(id)
    }
}

class FakeWorkoutDao : WorkoutDao() {
    val workouts = mutableMapOf<String, WorkoutEntity>()
    val workoutExercises = mutableMapOf<String, WorkoutExerciseEntity>()
    val sets = mutableMapOf<String, WorkoutSetEntity>()
    val workingSets = MutableStateFlow<List<SetWithExercise>>(emptyList())

    override fun observeActive(): Flow<WorkoutWithExercises?> = flowOf(null)
    override suspend fun getActive(): WorkoutEntity? = workouts.values.firstOrNull { it.endedAt == null }
    override fun observeHistory(): Flow<List<WorkoutWithExercises>> = flowOf(emptyList())
    override fun observeWorkingSets(): Flow<List<SetWithExercise>> = workingSets

    // Mirror OnConflictStrategy.IGNORE.
    override suspend fun insertWorkout(workout: WorkoutEntity) {
        workouts.getOrPut(workout.id) { workout }
    }
    override suspend fun insertWorkoutExercises(exercises: List<WorkoutExerciseEntity>) {
        exercises.forEach { workoutExercises.getOrPut(it.id) { it } }
    }
    override suspend fun insertSets(sets: List<WorkoutSetEntity>) {
        sets.forEach { this.sets.getOrPut(it.id) { it } }
    }

    override suspend fun nextExercisePosition(workoutId: String): Int =
        workoutExercises.values.count { it.workoutId == workoutId }
    override suspend fun nextSetPosition(workoutExerciseId: String): Int =
        sets.values.count { it.workoutExerciseId == workoutExerciseId }
    override suspend fun updateNotes(id: String, notes: String) {
        workouts[id] = workouts.getValue(id).copy(notes = notes)
    }
    override suspend fun updateExerciseNotes(id: String, notes: String) {
        workoutExercises[id] = workoutExercises.getValue(id).copy(notes = notes)
    }
    override suspend fun finish(id: String, endedAt: Long, durationSeconds: Long) {
        workouts[id] = workouts.getValue(id).copy(endedAt = endedAt, durationSeconds = durationSeconds)
    }
    override suspend fun deleteSet(id: String) {
        sets.remove(id)
    }
    override suspend fun deleteWorkoutExercise(id: String) {
        workoutExercises.remove(id)
    }
    override suspend fun deleteWorkout(id: String) {
        workouts.remove(id)
    }
}
