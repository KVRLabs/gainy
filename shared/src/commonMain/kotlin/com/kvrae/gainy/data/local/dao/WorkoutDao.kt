package com.kvrae.gainy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kvrae.gainy.data.local.entity.SetWithExercise
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.local.entity.WorkoutWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract fun observeActive(): Flow<WorkoutWithExercises?>

    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract suspend fun getActive(): WorkoutEntity?

    @Transaction
    @Query("SELECT * FROM workouts WHERE endedAt IS NOT NULL ORDER BY startedAt DESC")
    abstract fun observeHistory(): Flow<List<WorkoutWithExercises>>

    @Query(
        """
        SELECT e.id AS exerciseId, e.name AS exerciseName, s.weight, s.reps, s.completedAt
        FROM workout_sets s
        JOIN workout_exercises we ON we.id = s.workoutExerciseId
        JOIN exercises e ON e.id = we.exerciseId
        WHERE s.type != 'WARMUP' AND s.reps > 0 AND s.weight > 0
        """
    )
    abstract fun observeWorkingSets(): Flow<List<SetWithExercise>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertWorkout(workout: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertWorkoutExercises(exercises: List<WorkoutExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_exercises WHERE workoutId = :workoutId")
    abstract suspend fun nextExercisePosition(workoutId: String): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId")
    abstract suspend fun nextSetPosition(workoutExerciseId: String): Int

    @Query("UPDATE workouts SET notes = :notes WHERE id = :id")
    abstract suspend fun updateNotes(id: String, notes: String)

    @Query("UPDATE workout_exercises SET notes = :notes WHERE id = :id")
    abstract suspend fun updateExerciseNotes(id: String, notes: String)

    @Query("UPDATE workouts SET endedAt = :endedAt, durationSeconds = :durationSeconds WHERE id = :id")
    abstract suspend fun finish(id: String, endedAt: Long, durationSeconds: Long)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    abstract suspend fun deleteSet(id: String)

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    abstract suspend fun deleteWorkoutExercise(id: String)

    @Query("DELETE FROM workouts WHERE id = :id")
    abstract suspend fun deleteWorkout(id: String)

    /** Inserts a full workout tree (used when starting from a routine and when importing). */
    @Transaction
    open suspend fun insertFull(
        workout: WorkoutEntity,
        exercises: List<WorkoutExerciseEntity>,
        sets: List<WorkoutSetEntity>,
    ) {
        insertWorkout(workout)
        insertWorkoutExercises(exercises)
        insertSets(sets)
    }
}
