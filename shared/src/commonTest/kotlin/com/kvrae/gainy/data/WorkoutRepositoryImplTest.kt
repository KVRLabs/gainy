package com.kvrae.gainy.data

import com.kvrae.gainy.data.local.entity.SetWithExercise
import com.kvrae.gainy.data.repository.WorkoutRepositoryImpl
import com.kvrae.gainy.fakes.FakeRoutineDao
import com.kvrae.gainy.fakes.FakeWorkoutDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseWithExercise
import com.kvrae.gainy.data.local.entity.RoutineWithExercises
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.fakes.exerciseEntity

class WorkoutRepositoryImplTest {
    private val workoutDao = FakeWorkoutDao()
    private val routineDao = FakeRoutineDao()
    private val repository = WorkoutRepositoryImpl(workoutDao, routineDao, defaultRestSeconds = { 120 })

    private fun storeRoutine(vararg targets: RoutineExerciseEntity) {
        routineDao.stored["r1"] = RoutineWithExercises(
            routine = RoutineEntity("r1", "Push", "", 0, 0),
            exercises = targets.map { RoutineExerciseWithExercise(it, exerciseEntity(it.exerciseId)) },
        )
    }

    /** Records a finished workout with completed sets for [exerciseId]. */
    private suspend fun finishedWorkout(exerciseId: String, vararg sets: Pair<Int, Double>, warmup: Boolean = false) {
        workoutDao.insertFull(
            WorkoutEntity("old", "Old", null, startedAt = 1, endedAt = 2, durationSeconds = 1, notes = ""),
            listOf(WorkoutExerciseEntity("old-e", "old", exerciseId, 0, "")),
            sets.mapIndexed { i, (reps, weight) ->
                WorkoutSetEntity(
                    "old-s$i", "old-e", i, reps, weight,
                    type = if (warmup && i == 0) "WARMUP" else "NORMAL",
                    rir = null, completedAt = 2,
                )
            },
        )
    }

    @Test
    fun startingFromRoutineUsesTargetsFirst() = runTest {
        storeRoutine(RoutineExerciseEntity("re1", "r1", "bench", 0, "", targetSets = 3, targetReps = 8, targetWeight = 60.0, restSeconds = 150))
        repository.startWorkout("r1")

        val entry = workoutDao.workoutExercises.values.single()
        assertEquals(150, entry.restSeconds)
        val planned = workoutDao.sets.values.sortedBy { it.position }
        assertEquals(3, planned.size)
        assertTrue(planned.all { it.reps == 8 && it.weight == 60.0 && !it.isCompleted })
    }

    @Test
    fun startingFromRoutineFallsBackToLastSessionIgnoringWarmups() = runTest {
        finishedWorkout("bench", 5 to 40.0, 5 to 80.0, 4 to 82.5, warmup = true)
        storeRoutine(RoutineExerciseEntity("re1", "r1", "bench", 0, "", targetSets = 3))
        repository.startWorkout("r1")

        val active = workoutDao.getActive()!!
        val entryId = workoutDao.workoutExercises.values.single { it.workoutId == active.id }.id
        val planned = workoutDao.sets.values.filter { it.workoutExerciseId == entryId }.sortedBy { it.position }
        // Working sets were 80x5 and 82.5x4; the third set repeats the last one.
        assertEquals(listOf(80.0, 82.5, 82.5), planned.map { it.weight })
        assertEquals(listOf(5, 4, 4), planned.map { it.reps })
    }

    @Test
    fun addedExerciseMirrorsLastSessionAndUsesDefaultRest() = runTest {
        finishedWorkout("squat", 5 to 100.0, 5 to 100.0)
        repository.startWorkout(null)
        repository.addExercise("squat")

        val active = workoutDao.getActive()!!
        val entry = workoutDao.workoutExercises.values.single { it.workoutId == active.id }
        assertEquals(120, entry.restSeconds)
        assertEquals(2, workoutDao.sets.values.count { it.workoutExerciseId == entry.id })
    }

    @Test
    fun finishingDropsUncheckedSetsAndKeepsCompletedOnes() = runTest {
        storeRoutine(RoutineExerciseEntity("re1", "r1", "bench", 0, "", targetSets = 3, targetReps = 5, targetWeight = 50.0))
        repository.startWorkout("r1")
        val first = workoutDao.sets.values.minBy { it.position }
        repository.setSetCompleted(first.id, true)
        repository.finishWorkout()

        assertEquals(listOf(first.id), workoutDao.sets.keys.toList())
        assertTrue(workoutDao.sets.getValue(first.id).completedAt > 0)
    }

    @Test
    fun addSetCopiesTheLastSet() = runTest {
        storeRoutine(RoutineExerciseEntity("re1", "r1", "bench", 0, "", targetSets = 1, targetReps = 6, targetWeight = 70.0))
        repository.startWorkout("r1")
        val entryId = workoutDao.workoutExercises.values.single().id
        repository.addSet(entryId)

        val sets = workoutDao.sets.values.sortedBy { it.position }
        assertEquals(2, sets.size)
        assertEquals(6, sets[1].reps)
        assertEquals(70.0, sets[1].weight)
        assertEquals(1, sets[1].position)
    }

    @Test
    fun personalRecordIsTheBestEstimatedOneRepMaxPerExercise() = runTest {
        workoutDao.workingSets.value = listOf(
            SetWithExercise("bench", "Bench Press", weight = 100.0, reps = 1, completedAt = 1),
            // 90 x 8 => e1RM 114, beats the heavier single
            SetWithExercise("bench", "Bench Press", weight = 90.0, reps = 8, completedAt = 2),
            SetWithExercise("squat", "Squat", weight = 140.0, reps = 3, completedAt = 3),
        )

        val records = repository.observePersonalRecords().first().associateBy { it.exerciseId }

        assertEquals(2, records.size)
        assertEquals(90.0, records.getValue("bench").weight)
        assertEquals(8, records.getValue("bench").reps)
        assertEquals(114.0, records.getValue("bench").estimated1RM)
        assertEquals(154.0, records.getValue("squat").estimated1RM)
    }

    @Test
    fun startingTwiceResumesTheSameActiveWorkout() = runTest {
        val first = repository.startWorkout(null)
        val second = repository.startWorkout(null)
        assertEquals(first, second)
        assertEquals(1, workoutDao.workouts.size)
    }

    @Test
    fun finishingSetsEndTimeAndClearsActiveWorkout() = runTest {
        repository.startWorkout(null)
        repository.finishWorkout()
        assertNull(workoutDao.getActive())
        assertEquals(1, workoutDao.workouts.size)
    }

    @Test
    fun loggedSetsGetIncreasingPositions() = runTest {
        repository.startWorkout(null)
        repository.addExercise("bench")
        val entryId = workoutDao.workoutExercises.values.single().id
        repository.logSet(entryId, 5, 100.0, com.kvrae.gainy.domain.model.SetType.NORMAL)
        repository.logSet(entryId, 5, 100.0, com.kvrae.gainy.domain.model.SetType.NORMAL)
        // One planned set comes with the added exercise; logged sets follow it.
        assertEquals(listOf(0, 1, 2), workoutDao.sets.values.map { it.position }.sorted())
    }
}
