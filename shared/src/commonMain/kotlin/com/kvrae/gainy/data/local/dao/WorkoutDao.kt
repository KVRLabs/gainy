package com.kvrae.gainy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kvrae.gainy.data.local.entity.CompletedSetRow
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
        WHERE s.isCompleted = 1 AND s.type != 'WARMUP' AND s.reps > 0 AND s.weight > 0
        """
    )
    abstract fun observeWorkingSets(): Flow<List<SetWithExercise>>

    @Query(
        """
        SELECT e.id AS exerciseId, e.name AS exerciseName, e.primaryMuscles AS primaryMuscles,
               w.id AS workoutId, w.startedAt AS workoutStartedAt, s.weight, s.reps, s.type
        FROM workout_sets s
        JOIN workout_exercises we ON we.id = s.workoutExerciseId
        JOIN workouts w ON w.id = we.workoutId
        JOIN exercises e ON e.id = we.exerciseId
        WHERE s.isCompleted = 1 AND w.endedAt IS NOT NULL
        ORDER BY w.startedAt, we.position, s.position
        """
    )
    abstract fun observeCompletedSets(): Flow<List<CompletedSetRow>>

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

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    abstract fun observeWorkout(id: String): Flow<WorkoutWithExercises?>

    /** Completed sets of [exerciseId] from the most recent finished workout that included it. */
    @Query(
        """
        SELECT s.* FROM workout_sets s
        JOIN workout_exercises we ON we.id = s.workoutExerciseId
        WHERE s.isCompleted = 1 AND we.workoutId = (
            SELECT w.id FROM workouts w
            JOIN workout_exercises we2 ON we2.workoutId = w.id
            WHERE we2.exerciseId = :exerciseId AND w.endedAt IS NOT NULL
            ORDER BY w.startedAt DESC LIMIT 1
        ) AND we.exerciseId = :exerciseId
        ORDER BY we.position, s.position
        """
    )
    abstract suspend fun previousSets(exerciseId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE id = :id")
    abstract suspend fun getSet(id: String): WorkoutSetEntity?

    @Query("SELECT * FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY position")
    abstract suspend fun setsFor(workoutExerciseId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_exercises WHERE id = :id")
    abstract suspend fun getWorkoutExercise(id: String): WorkoutExerciseEntity?

    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY position")
    abstract suspend fun exercisesFor(workoutId: String): List<WorkoutExerciseEntity>

    @Query("UPDATE workout_sets SET reps = :reps, weight = :weight WHERE id = :id")
    abstract suspend fun updateSetValues(id: String, reps: Int, weight: Double)

    @Query("UPDATE workout_sets SET type = :type WHERE id = :id")
    abstract suspend fun updateSetType(id: String, type: String)

    @Query("UPDATE workout_sets SET rpe = :rpe WHERE id = :id")
    abstract suspend fun updateSetRpe(id: String, rpe: Double?)

    @Query("UPDATE workout_sets SET isCompleted = :completed, completedAt = :completedAt WHERE id = :id")
    abstract suspend fun updateSetCompleted(id: String, completed: Boolean, completedAt: Long)

    @Query("UPDATE workout_exercises SET supersetGroup = :group WHERE id = :id")
    abstract suspend fun updateSupersetGroup(id: String, group: Int?)

    @Query("UPDATE workout_exercises SET restSeconds = :restSeconds WHERE id = :id")
    abstract suspend fun updateRestSeconds(id: String, restSeconds: Int)

    @Query("UPDATE workouts SET title = :title WHERE id = :id")
    abstract suspend fun updateTitle(id: String, title: String)

    @Query(
        """
        DELETE FROM workout_sets WHERE isCompleted = 0
        AND workoutExerciseId IN (SELECT id FROM workout_exercises WHERE workoutId = :workoutId)
        """
    )
    abstract suspend fun deleteIncompleteSets(workoutId: String)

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
