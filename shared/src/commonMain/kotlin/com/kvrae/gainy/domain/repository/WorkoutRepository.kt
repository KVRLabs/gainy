package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    /** The in-progress workout, persisted so it survives the app being killed. */
    fun observeActiveWorkout(): Flow<Workout?>
    fun observeHistory(): Flow<List<Workout>>
    fun observePersonalRecords(): Flow<List<PersonalRecord>>

    /** Starts a workout from a routine (or an empty one). Returns the existing active workout if there is one. */
    suspend fun startWorkout(routineId: String?): String
    suspend fun addExercise(exerciseId: String)
    suspend fun removeExercise(workoutExerciseId: String)
    suspend fun updateNotes(notes: String)
    suspend fun updateExerciseNotes(workoutExerciseId: String, notes: String)
    /** Adds a planned set copying the last set's values. */
    suspend fun addSet(workoutExerciseId: String)

    /** Updates a set's reps and weight (kilograms). */
    suspend fun updateSet(setId: String, reps: Int, weightKg: Double)
    suspend fun setSetType(setId: String, type: SetType)
    suspend fun setSetRpe(setId: String, rpe: Double?)
    suspend fun setSetCompleted(setId: String, completed: Boolean)
    suspend fun setRestSeconds(workoutExerciseId: String, seconds: Int)
    suspend fun supersetWithNext(workoutExerciseId: String)
    suspend fun removeFromSuperset(workoutExerciseId: String)
    suspend fun deleteSet(setId: String)
    suspend fun finishWorkout()
    suspend fun discardWorkout()
    suspend fun deleteWorkout(id: String)
}
