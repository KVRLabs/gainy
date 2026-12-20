package com.kvrae.gainy.domain

import com.kvrae.gainy.domain.model.LoggedSet
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.usecase.exerciseHistory
import com.kvrae.gainy.domain.usecase.exerciseRecords
import com.kvrae.gainy.domain.usecase.recordsSetIn
import com.kvrae.gainy.domain.usecase.weeklyMuscleSets
import com.kvrae.gainy.domain.usecase.weeklyStreak
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgressTest {
    private val utc = TimeZone.UTC

    private fun day(date: String): Long = LocalDate.parse(date).atStartOfDayIn(utc).toEpochMilliseconds()

    private fun set(
        workout: String,
        date: String,
        weight: Double,
        reps: Int,
        type: SetType = SetType.NORMAL,
        exercise: String = "bench",
        muscles: List<String> = listOf("chest"),
    ) = LoggedSet(exercise, exercise, muscles, workout, day(date), weight, reps, type)

    @Test
    fun recordsIgnoreWarmupsAndKeepTheFirstTimeARecordWasSet() {
        val sets = listOf(
            set("w1", "2026-01-05", 120.0, 3, SetType.WARMUP),
            set("w1", "2026-01-05", 100.0, 5),
            set("w2", "2026-01-12", 100.0, 5),
            set("w2", "2026-01-12", 80.0, 12),
        )
        val records = exerciseRecords(sets).records
        assertEquals(100.0, records.getValue(RecordType.HEAVIEST).value)
        assertEquals("w1", records.getValue(RecordType.HEAVIEST).workoutId)
        assertEquals(960.0, records.getValue(RecordType.SET_VOLUME).value)
        assertEquals(117.0, records.getValue(RecordType.ONE_REP_MAX).value)
    }

    @Test
    fun repRecordsKeepTheHeaviestWeightPerRepCount() {
        val sets = listOf(
            set("w1", "2026-01-05", 100.0, 5),
            set("w2", "2026-01-12", 102.5, 5),
            set("w2", "2026-01-12", 110.0, 1),
        )
        val reps = exerciseRecords(sets).repRecords
        assertEquals(listOf(1 to 110.0, 5 to 102.5), reps.map { it.reps to it.weight })
    }

    @Test
    fun historyHasOnePointPerWorkout() {
        val sets = listOf(
            set("w2", "2026-01-12", 100.0, 5),
            set("w1", "2026-01-05", 90.0, 5),
            set("w1", "2026-01-05", 95.0, 3),
        )
        val history = exerciseHistory(sets)
        assertEquals(listOf("w1", "w2"), history.map { it.workoutId })
        assertEquals(95.0, history[0].topWeight)
        assertEquals(735.0, history[0].volume)
        assertEquals(2, history[0].sets)
    }

    @Test
    fun prsAreOnlyCountedAgainstEarlierWorkouts() {
        val sets = listOf(
            set("w1", "2026-01-05", 100.0, 5),
            set("w2", "2026-01-12", 105.0, 3),
            set("w2", "2026-01-12", 50.0, 5, exercise = "row", muscles = listOf("lats")),
        )
        val prs = recordsSetIn("w2", sets)
        // Heavier, but est. 1RM (115) and set volume (315) are below w1's (117, 500).
        assertEquals(mapOf("bench" to setOf(RecordType.HEAVIEST)), prs)
        // A first-ever session is not a PR.
        assertTrue(recordsSetIn("w1", sets).isEmpty())
    }

    @Test
    fun weeklySetsCountPrimaryMusclesIncludingBodyweightButNotWarmups() {
        val sets = listOf(
            set("w1", "2026-01-05", 100.0, 5),
            set("w1", "2026-01-05", 60.0, 5, SetType.WARMUP),
            set("w1", "2026-01-07", 0.0, 10, exercise = "pullup", muscles = listOf("lats")),
            set("w2", "2026-01-13", 100.0, 5),
        )
        val weeks = weeklyMuscleSets(sets, weeks = 2, today = LocalDate.parse("2026-01-14"), timeZone = utc)
        assertEquals(listOf(mapOf("chest" to 1, "lats" to 1), mapOf("chest" to 1)), weeks.map { it.setsByMuscle })
        assertEquals(LocalDate.parse("2026-01-05").toEpochDays(), weeks[0].weekStartEpochDay)
    }

    @Test
    fun streakCountsConsecutiveWeeksAndToleratesAnEmptyCurrentWeek() {
        val dates = listOf("2026-01-05", "2026-01-14", "2026-01-21").map(::day)
        // Wednesday of the week after the last workout: current week empty, streak still 3.
        assertEquals(3, weeklyStreak(dates, LocalDate.parse("2026-01-28"), utc))
        // A missed week breaks it.
        assertEquals(0, weeklyStreak(dates, LocalDate.parse("2026-02-04"), utc))
    }
}

class RecordsByWorkoutTest {
    private fun set(workout: String, date: Long, weight: Double, reps: Int) =
        LoggedSet("bench", "Bench", listOf("chest"), workout, date, weight, reps, SetType.NORMAL)

    @Test
    fun eachWorkoutIsComparedWithEverythingBeforeIt() {
        val sets = listOf(
            set("w3", 3, 110.0, 1),
            set("w1", 1, 100.0, 5),
            set("w2", 2, 102.5, 5),
        )
        val prs = com.kvrae.gainy.domain.usecase.recordsByWorkout(sets)
        assertEquals(null, prs["w1"])
        assertEquals(RecordType.entries.toSet(), prs.getValue("w2").getValue("bench"))
        assertEquals(setOf(RecordType.HEAVIEST), prs.getValue("w3").getValue("bench"))
    }
}
