package com.kvrae.gainy.data.repository

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.dao.WorkoutDao
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.local.toDomain
import com.kvrae.gainy.domain.model.LoggedSet
import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.model.WorkoutSet
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.domain.usecase.estimateOneRepMax
import com.kvrae.gainy.domain.usecase.linkWithNext
import com.kvrae.gainy.domain.usecase.unlink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WorkoutRepositoryImpl(
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao,
    private val defaultRestSeconds: () -> Int = { 90 },
) : WorkoutRepository {

    /** Serializes writes so two quick taps can't create two active workouts. */
    private val mutex = Mutex()

    override fun observeActiveWorkout(): Flow<Workout?> =
        workoutDao.observeActive().map { active ->
            val workout = active?.toDomain() ?: return@map null
            // Cache per exercise: the same exercise can appear twice in a workout.
            val previousByExercise = mutableMapOf<String, List<WorkoutSet>>()
            workout.copy(
                exercises = workout.exercises.map { entry ->
                    entry.copy(
                        previousSets = previousByExercise.getOrPut(entry.exercise.id) {
                            workoutDao.previousSets(entry.exercise.id).map { it.toDomain() }
                        }
                    )
                }
            )
        }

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
        val exercises = mutableListOf<WorkoutExerciseEntity>()
        val sets = mutableListOf<WorkoutSetEntity>()
        routine?.exercises?.sortedBy { it.routineExercise.position }?.forEachIndexed { index, item ->
            val target = item.routineExercise
            val entry = WorkoutExerciseEntity(
                id = randomId(),
                workoutId = workout.id,
                exerciseId = item.exercise.id,
                position = index,
                notes = target.notes,
                restSeconds = target.restSeconds,
                supersetGroup = target.supersetGroup,
            )
            exercises += entry
            val previous = workoutDao.previousSets(item.exercise.id).filter { it.type != SetType.WARMUP.name }
            sets += plannedSets(
                workoutExerciseId = entry.id,
                count = target.targetSets,
                targetReps = target.targetReps,
                targetWeight = target.targetWeight,
                previous = previous,
            )
        }
        workoutDao.insertFull(workout, exercises, sets)
        workout.id
    }

    override suspend fun addExercise(exerciseId: String) = mutex.withLock {
        val workoutId = workoutDao.getActive()?.id ?: return@withLock
        val entry = WorkoutExerciseEntity(
            id = randomId(),
            workoutId = workoutId,
            exerciseId = exerciseId,
            position = workoutDao.nextExercisePosition(workoutId),
            notes = "",
            restSeconds = defaultRestSeconds(),
        )
        // Mirror last session's set count (at least one set) so the user can just check sets off.
        val previous = workoutDao.previousSets(exerciseId)
        workoutDao.insertWorkoutExercises(listOf(entry))
        workoutDao.insertSets(
            plannedSets(
                workoutExerciseId = entry.id,
                count = previous.size.coerceAtLeast(1),
                targetReps = null,
                targetWeight = null,
                previous = previous,
                keepTypes = true,
            )
        )
    }

    override fun observeLoggedSets(): Flow<List<LoggedSet>> =
        workoutDao.observeCompletedSets().map { rows ->
            rows.map { row ->
                LoggedSet(
                    exerciseId = row.exerciseId,
                    exerciseName = row.exerciseName,
                    primaryMuscles = row.primaryMuscles,
                    workoutId = row.workoutId,
                    date = row.workoutStartedAt,
                    weight = row.weight,
                    reps = row.reps,
                    type = SetType.entries.firstOrNull { it.name == row.type } ?: SetType.NORMAL,
                )
            }
        }

    override fun observeWorkout(id: String): Flow<Workout?> =
        workoutDao.observeWorkout(id).map { it?.toDomain() }

    override suspend fun updateWorkoutDetails(id: String, title: String, notes: String) {
        workoutDao.updateTitle(id, title.trim().ifEmpty { "Workout" })
        workoutDao.updateNotes(id, notes)
    }

    override suspend fun addSet(workoutExerciseId: String, completed: Boolean) = mutex.withLock {
        val last = workoutDao.setsFor(workoutExerciseId).lastOrNull()
        workoutDao.insertSets(
            listOf(
                WorkoutSetEntity(
                    id = randomId(),
                    workoutExerciseId = workoutExerciseId,
                    position = workoutDao.nextSetPosition(workoutExerciseId),
                    reps = last?.reps ?: DEFAULT_REPS,
                    weight = last?.weight ?: 0.0,
                    type = SetType.NORMAL.name,
                    rir = null,
                    completedAt = if (completed) currentTimeMillis() else 0,
                    isCompleted = completed,
                )
            )
        )
    }

    override suspend fun updateSet(setId: String, reps: Int, weightKg: Double) =
        workoutDao.updateSetValues(setId, reps.coerceAtLeast(0), weightKg.coerceAtLeast(0.0))

    override suspend fun setSetType(setId: String, type: SetType) = workoutDao.updateSetType(setId, type.name)

    override suspend fun setSetRpe(setId: String, rpe: Double?) = workoutDao.updateSetRpe(setId, rpe)

    override suspend fun setSetCompleted(setId: String, completed: Boolean) =
        workoutDao.updateSetCompleted(setId, completed, if (completed) currentTimeMillis() else 0L)

    override suspend fun setRestSeconds(workoutExerciseId: String, seconds: Int) =
        workoutDao.updateRestSeconds(workoutExerciseId, seconds)

    override suspend fun supersetWithNext(workoutExerciseId: String) =
        regroup(workoutExerciseId) { groups, index -> linkWithNext(groups, index) }

    override suspend fun removeFromSuperset(workoutExerciseId: String) =
        regroup(workoutExerciseId) { groups, index -> unlink(groups, index) }

    private suspend fun regroup(workoutExerciseId: String, change: (List<Int?>, Int) -> List<Int?>) = mutex.withLock {
        val entry = workoutDao.getWorkoutExercise(workoutExerciseId) ?: return@withLock
        val siblings = workoutDao.exercisesFor(entry.workoutId)
        val index = siblings.indexOfFirst { it.id == workoutExerciseId }
        val updated = change(siblings.map { it.supersetGroup }, index)
        siblings.forEachIndexed { i, sibling ->
            if (sibling.supersetGroup != updated[i]) workoutDao.updateSupersetGroup(sibling.id, updated[i])
        }
    }

    override suspend fun removeExercise(workoutExerciseId: String) =
        workoutDao.deleteWorkoutExercise(workoutExerciseId)

    override suspend fun updateNotes(notes: String) {
        val workoutId = workoutDao.getActive()?.id ?: return
        workoutDao.updateNotes(workoutId, notes)
    }

    override suspend fun updateExerciseNotes(workoutExerciseId: String, notes: String) =
        workoutDao.updateExerciseNotes(workoutExerciseId, notes)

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

    private companion object {
        const val DEFAULT_REPS = 10
    }
}

/**
 * Builds [count] unchecked sets. Each takes the routine target when set, otherwise the
 * matching set from last session, otherwise sensible defaults.
 */
internal fun plannedSets(
    workoutExerciseId: String,
    count: Int,
    targetReps: Int?,
    targetWeight: Double?,
    previous: List<WorkoutSetEntity>,
    keepTypes: Boolean = false,
): List<WorkoutSetEntity> = (0 until count).map { index ->
    val source = previous.getOrNull(index) ?: previous.lastOrNull()
    WorkoutSetEntity(
        id = randomId(),
        workoutExerciseId = workoutExerciseId,
        position = index,
        reps = targetReps ?: source?.reps ?: 10,
        weight = targetWeight ?: source?.weight ?: 0.0,
        type = if (keepTypes && source != null && index < previous.size) source.type else SetType.NORMAL.name,
        rir = null,
        completedAt = 0,
        isCompleted = false,
    )
}
