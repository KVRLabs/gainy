package com.kvrae.gainy.data

import com.kvrae.gainy.data.legacy.LegacyDataImporter
import com.kvrae.gainy.fakes.FakeExerciseRepository
import com.kvrae.gainy.fakes.FakeRoutineDao
import com.kvrae.gainy.fakes.FakeWorkoutDao
import com.kvrae.gainy.fakes.InMemoryStore
import com.kvrae.gainy.fakes.exercise
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LegacyDataImporterTest {
    private val store = InMemoryStore()
    private val exercises = FakeExerciseRepository().apply {
        this.exercises += exercise("fedb:Barbell_Squat", "Barbell Squat")
    }
    private val routineDao = FakeRoutineDao()
    private val workoutDao = FakeWorkoutDao()
    private val importer = LegacyDataImporter(store, exercises, routineDao, workoutDao)

    /** Same shape the pre-Room app wrote with org.json (endedAt 0 = not set). */
    private val legacyJson = """
        {
          "templates": [{
            "id": "t1", "name": "Leg day", "description": "", "createdAt": 1000,
            "exercises": [
              {"id": "te1", "name": "barbell squat", "muscleGroup": "General", "notes": ""},
              {"id": "te2", "name": "Sissy Squat Deluxe", "muscleGroup": "Quads", "notes": "slow"}
            ]
          }],
          "history": [{
            "id": "s1", "title": "Leg day", "startedAt": 5000, "endedAt": 0, "durationSeconds": 60, "notes": "",
            "exercises": [{
              "id": "e1", "name": "Barbell Squat", "notes": "",
              "sets": [
                {"id": "x1", "reps": 5, "weight": 60, "isWarmup": true, "rir": 0},
                {"id": "x2", "reps": 5, "weight": 100.5, "isWarmup": false, "rir": 2}
              ]
            }]
          }],
          "personalRecords": [
            {"id": "p1", "exerciseName": "Barbell Squat", "weight": 100.5, "reps": 5, "estimated1RM": 117, "date": 5000},
            {"id": "p2", "exerciseName": "Deadlift", "weight": 180, "reps": 1, "estimated1RM": 180, "date": 7000}
          ]
        }
    """.trimIndent()

    @Test
    fun importsRoutinesMatchingLibraryExercisesAndCreatingCustomOnes() = runTest {
        store.putString(LegacyDataImporter.LEGACY_KEY, legacyJson)
        importer.importIfNeeded()

        assertEquals("Leg day", routineDao.routines.getValue("t1").name)
        val routineExercises = routineDao.routineExercises.sortedBy { it.position }
        assertEquals("fedb:Barbell_Squat", routineExercises[0].exerciseId)
        val custom = exercises.exercises.first { it.name == "Sissy Squat Deluxe" }
        assertTrue(custom.isCustom)
        assertEquals(custom.id, routineExercises[1].exerciseId)
        assertEquals("slow", routineExercises[1].notes)
    }

    @Test
    fun importsHistoryWithWarmupsAndDerivedEndTime() = runTest {
        store.putString(LegacyDataImporter.LEGACY_KEY, legacyJson)
        importer.importIfNeeded()

        val session = workoutDao.workouts.getValue("s1")
        assertEquals(5000 + 60_000L, session.endedAt)
        assertEquals("WARMUP", workoutDao.sets.getValue("x1").type)
        assertNull(workoutDao.sets.getValue("x1").rir)
        assertEquals("NORMAL", workoutDao.sets.getValue("x2").type)
        assertEquals(100.5, workoutDao.sets.getValue("x2").weight)
        assertEquals(2, workoutDao.sets.getValue("x2").rir)
    }

    @Test
    fun keepsRecordsThatAreNotBackedByImportedSets() = runTest {
        store.putString(LegacyDataImporter.LEGACY_KEY, legacyJson)
        importer.importIfNeeded()

        // The squat PR is covered by set x2; only the deadlift needs the carry-over workout.
        val carryOver = workoutDao.workouts.getValue("legacy-prs")
        assertEquals(7000L, carryOver.endedAt)
        val carriedSets = workoutDao.sets.values.filter { it.id.startsWith("legacy-pr-") }
        assertEquals(listOf(180.0), carriedSets.map { it.weight })
    }

    @Test
    fun runsOnlyOnceAndKeepsTheOriginalBlob() = runTest {
        store.putString(LegacyDataImporter.LEGACY_KEY, legacyJson)
        importer.importIfNeeded()
        val workoutCount = workoutDao.workouts.size
        val setCount = workoutDao.sets.size

        importer.importIfNeeded()

        assertEquals(workoutCount, workoutDao.workouts.size)
        assertEquals(setCount, workoutDao.sets.size)
        assertEquals(legacyJson, store.getString(LegacyDataImporter.LEGACY_KEY))
    }

    @Test
    fun corruptOrMissingDataIsMarkedImportedWithoutCrashing() = runTest {
        store.putString(LegacyDataImporter.LEGACY_KEY, "{not json")
        importer.importIfNeeded()
        assertEquals("true", store.getString(LegacyDataImporter.IMPORTED_KEY))
        assertTrue(workoutDao.workouts.isEmpty())
    }
}
