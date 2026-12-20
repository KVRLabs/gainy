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

class WorkoutRepositoryImplTest {
    private val workoutDao = FakeWorkoutDao()
    private val repository = WorkoutRepositoryImpl(workoutDao, FakeRoutineDao())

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
        assertEquals(listOf(0, 1), workoutDao.sets.values.map { it.position }.sorted())
    }
}
