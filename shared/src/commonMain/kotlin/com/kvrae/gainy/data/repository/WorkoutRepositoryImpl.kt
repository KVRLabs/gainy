package com.kvrae.gainy.data.repository

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.dao.WorkoutDao
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.local.toDomain
import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.domain.usecase.estimateOneRepMax
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WorkoutRepositoryImpl(
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao,
) : WorkoutRepository {

    /** Serializes writes so two quick taps can't create two active workouts. */
    private val mutex = Mutex()

    override fun observeActiveWorkout(): Flow<Workout?> =
        workoutDao.observeActive().map { it?.toDomain() }

    override fun observeHistory(): Flow<List<Workout>> =
        workoutDao.observeHistory().map { list -> list.map { it.toDomain() } }

    override fun observePersonalRecords(): Flow<List<PersonalRecord>> =
        workoutDao.observeWorkingSets().map { sets ->
            sets.groupBy { it.exerciseId }
                .map { (_, exerciseSets) ->
                    // Best estimated 1RM; ties go to the heavier, then the earlier set.
                    val best = exerciseSets.maxWith(
                        compareBy(
                            { estimateOneRepMax(it.weight, it.reps) },
                            { it.weight },
                            { -it.completedAt },
                        )
                    )
                    PersonalRecord(
                        exerciseId = best.exerciseId,
                        exerciseName = best.exerciseName,
                        weight = best.weight,
                        reps = best.reps,
                        estimated1RM = estimateOneRepMax(best.weight, best.reps),
                        date = best.completedAt,
                    )
                }
                .sortedByDescending { it.date }
        }

    override suspend fun startWorkout(routineId: String?): String = mutex.withLock {
        workoutDao.getActive()?.let { return it.id }
        val routine = routineId?.let { routineDao.getById(it) }
        val workout = WorkoutEntity(
            id = randomId(),
            title = routine?.routine?.name ?: "Workout",
            routineId = routine?.routine?.id,
            startedAt = currentTimeMillis(),
            endedAt = null,
            durationSeconds = 0,
            notes = "",
        )
        val exercises = routine?.exercises
            ?.sortedBy { it.routineExercise.position }
            ?.mapIndexed { index, item ->
                WorkoutExerciseEntity(
                    id = randomId(),
                    workoutId = workout.id,
                    exerciseId = item.exercise.id,
                    position = index,
                    notes = item.routineExercise.notes,
                )
            }
            .orEmpty()
        workoutDao.insertFull(workout, exercises, emptyList())
        workout.id
    }

    override suspend fun addExercise(exerciseId: String) = mutex.withLock {
        val workoutId = workoutDao.getActive()?.id ?: return@withLock
        workoutDao.insertWorkoutExercises(
            listOf(
                WorkoutExerciseEntity(
                    id = randomId(),
                    workoutId = workoutId,
                    exerciseId = exerciseId,
                    position = workoutDao.nextExercisePosition(workoutId),
                    notes = "",
                )
            )
        )
    }

    override suspend fun removeExercise(workoutExerciseId: String) =
        workoutDao.deleteWorkoutExercise(workoutExerciseId)

    override suspend fun updateNotes(notes: String) {
        val workoutId = workoutDao.getActive()?.id ?: return
        workoutDao.updateNotes(workoutId, notes)
    }

    override suspend fun updateExerciseNotes(workoutExerciseId: String, notes: String) =
        workoutDao.updateExerciseNotes(workoutExerciseId, notes)

    override suspend fun logSet(workoutExerciseId: String, reps: Int, weight: Double, type: SetType) =
        mutex.withLock {
            workoutDao.insertSets(
                listOf(
                    WorkoutSetEntity(
                        id = randomId(),
                        workoutExerciseId = workoutExerciseId,
                        position = workoutDao.nextSetPosition(workoutExerciseId),
                        reps = reps,
                        weight = weight,
                        type = type.name,
                        rir = null,
                        completedAt = currentTimeMillis(),
                    )
                )
            )
        }

    override suspend fun deleteSet(setId: String) = workoutDao.deleteSet(setId)

    override suspend fun finishWorkout() = mutex.withLock {
        val active = workoutDao.getActive() ?: return@withLock
        workoutDao.deleteIncompleteSets(active.id)
        val now = currentTimeMillis()
        workoutDao.finish(active.id, endedAt = now, durationSeconds = (now - active.startedAt) / 1000)
    }

    override suspend fun discardWorkout() = mutex.withLock {
        val active = workoutDao.getActive() ?: return@withLock
        workoutDao.deleteWorkout(active.id)
    }

    override suspend fun deleteWorkout(id: String) = workoutDao.deleteWorkout(id)
}
