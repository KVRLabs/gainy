package com.kvrae.gainy.domain.usecase

import com.kvrae.gainy.domain.model.ExerciseRecords
import com.kvrae.gainy.domain.model.ExerciseSessionPoint
import com.kvrae.gainy.domain.model.LoggedSet
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.RecordValue
import com.kvrae.gainy.domain.model.RepRecord
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.WeeklyMuscleSets
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Value of [set] for a record type. */
fun RecordType.valueOf(set: LoggedSet): Double = when (this) {
    RecordType.HEAVIEST -> set.weight
    RecordType.ONE_REP_MAX -> estimateOneRepMax(set.weight, set.reps)
    RecordType.SET_VOLUME -> set.volume
}

/** All-time records for one exercise's sets. The earliest set wins ties (that's when the record was set). */
fun exerciseRecords(sets: List<LoggedSet>): ExerciseRecords {
    val working = sets.filter { it.isWorking }.sortedBy { it.date }
    val records = RecordType.entries.mapNotNull { type ->
        var best: LoggedSet? = null
        for (set in working) if (best == null || type.valueOf(set) > type.valueOf(best)) best = set
        best?.let { type to RecordValue(type.valueOf(it), it.weight, it.reps, it.date, it.workoutId) }
    }.toMap()
    val repRecords = working
        .filter { it.reps in 1..12 }
        .groupBy { it.reps }
        .map { (reps, group) ->
            val best = group.maxWith(compareBy<LoggedSet> { it.weight }.thenByDescending { it.date })
            RepRecord(reps, best.weight, best.date)
        }
        .sortedBy { it.reps }
    return ExerciseRecords(
        records = records,
        repRecords = repRecords,
        bestSessionVolume = working.groupBy { it.workoutId }.values.maxOfOrNull { s -> s.sumOf { it.volume } } ?: 0.0,
        totalSets = working.size,
    )
}

/** One point per finished workout that included the exercise, oldest first. */
fun exerciseHistory(sets: List<LoggedSet>): List<ExerciseSessionPoint> =
    sets.filter { it.isWorking }
        .groupBy { it.workoutId }
        .map { (workoutId, group) ->
            ExerciseSessionPoint(
                workoutId = workoutId,
                date = group.first().date,
                bestOneRepMax = group.maxOf { estimateOneRepMax(it.weight, it.reps) },
                topWeight = group.maxOf { it.weight },
                volume = roundTenth(group.sumOf { it.volume }),
                sets = group.size,
            )
        }
        .sortedBy { it.date }

/**
 * Records set in each workout: for each exercise, the record types where that workout's best
 * beats every earlier workout. A first-ever session is not counted as a PR. One pass, oldest first.
 */
fun recordsByWorkout(allSets: List<LoggedSet>): Map<String, Map<String, Set<RecordType>>> {
    val bestSoFar = mutableMapOf<String, MutableMap<RecordType, Double>>()
    val result = mutableMapOf<String, Map<String, Set<RecordType>>>()
    allSets.filter { it.isWorking }
        .groupBy { it.workoutId }
        .values
        .sortedBy { it.first().date }
        .forEach { workoutSets ->
            val prs = mutableMapOf<String, Set<RecordType>>()
            workoutSets.groupBy { it.exerciseId }.forEach { (exerciseId, sets) ->
                val previous = bestSoFar[exerciseId]
                val sessionBest = RecordType.entries.associateWith { type -> sets.maxOf { type.valueOf(it) } }
                if (previous != null) {
                    val beaten = RecordType.entries.filter { sessionBest.getValue(it) > previous.getValue(it) }.toSet()
                    if (beaten.isNotEmpty()) prs[exerciseId] = beaten
                }
                val updated = previous ?: mutableMapOf()
                sessionBest.forEach { (type, value) -> updated[type] = maxOf(updated[type] ?: 0.0, value) }
                bestSoFar[exerciseId] = updated
            }
            if (prs.isNotEmpty()) result[workoutSets.first().workoutId] = prs
        }
    return result
}

/** Records set in [workoutId]; see [recordsByWorkout]. */
fun recordsSetIn(workoutId: String, allSets: List<LoggedSet>): Map<String, Set<RecordType>> =
    recordsByWorkout(allSets)[workoutId].orEmpty()

fun localDate(epochMillis: Long, timeZone: TimeZone): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).date

/** Monday of the week containing [date]. */
fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

/** Working sets per primary muscle for the last [weeks] weeks (including the current one), oldest first. */
fun weeklyMuscleSets(
    sets: List<LoggedSet>,
    weeks: Int,
    today: LocalDate,
    timeZone: TimeZone,
): List<WeeklyMuscleSets> {
    val currentWeek = weekStart(today)
    val starts = (weeks - 1 downTo 0).map { currentWeek.minus(it * 7, DateTimeUnit.DAY) }
    // Bodyweight sets (no load) still count as training a muscle.
    val byWeek = sets.filter { it.type != SetType.WARMUP && it.reps > 0 }
        .groupBy { weekStart(localDate(it.date, timeZone)) }
    return starts.map { start ->
        val counts = mutableMapOf<String, Int>()
        byWeek[start].orEmpty().forEach { set ->
            set.primaryMuscles.forEach { muscle -> counts[muscle] = (counts[muscle] ?: 0) + 1 }
        }
        WeeklyMuscleSets(start.toEpochDays(), counts)
    }
}

/**
 * Consecutive weeks (Monday start) with at least one workout. The current week counts once it
 * has a workout; until then the streak continues from last week.
 */
fun weeklyStreak(workoutDates: List<Long>, today: LocalDate, timeZone: TimeZone): Int {
    val weeks = workoutDates.map { weekStart(localDate(it, timeZone)) }.toSet()
    var week = weekStart(today)
    if (week !in weeks) week = week.minus(7, DateTimeUnit.DAY)
    var streak = 0
    while (week in weeks) {
        streak++
        week = week.minus(7, DateTimeUnit.DAY)
    }
    return streak
}
