package com.kvrae.gainy.domain.model

/** A completed set from a finished workout. Weight in kilograms. */
data class LoggedSet(
    val exerciseId: String,
    val exerciseName: String,
    val primaryMuscles: List<String>,
    val workoutId: String,
    /** Start of the workout, epoch millis. */
    val date: Long,
    val weight: Double,
    val reps: Int,
    val type: SetType,
) {
    /** Counts toward records and volume: not a warm-up, and has load and reps. */
    val isWorking: Boolean get() = type != SetType.WARMUP && reps > 0 && weight > 0
    val volume: Double get() = weight * reps
}

enum class RecordType(val label: String) {
    HEAVIEST("Heaviest weight"),
    ONE_REP_MAX("Best est. 1RM"),
    SET_VOLUME("Best set volume"),
}

data class RecordValue(val value: Double, val weight: Double, val reps: Int, val date: Long, val workoutId: String)

data class RepRecord(val reps: Int, val weight: Double, val date: Long)

data class ExerciseRecords(
    val records: Map<RecordType, RecordValue>,
    /** Heaviest weight lifted for each exact rep count (1–12). */
    val repRecords: List<RepRecord>,
    val bestSessionVolume: Double,
    val totalSets: Int,
)

/** One finished workout's result for one exercise. */
data class ExerciseSessionPoint(
    val workoutId: String,
    val date: Long,
    val bestOneRepMax: Double,
    val topWeight: Double,
    val volume: Double,
    val sets: Int,
)

/** Working sets per primary muscle in the week starting [weekStart] (epoch days, Monday). */
data class WeeklyMuscleSets(val weekStartEpochDay: Long, val setsByMuscle: Map<String, Int>)
