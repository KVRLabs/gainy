package com.kvrae.gainy.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exercises", indices = [Index("name")])
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val equipment: String?,
    val level: String?,
    val mechanic: String?,
    val force: String?,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val instructions: List<String>,
    val isCustom: Boolean,
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
        ),
    ],
    indices = [Index("routineId"), Index("exerciseId")],
)
data class RoutineExerciseEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val exerciseId: String,
    val position: Int,
    val notes: String,
    @ColumnInfo(defaultValue = "3") val targetSets: Int = 3,
    val targetReps: Int? = null,
    /** Always stored in kilograms. */
    val targetWeight: Double? = null,
    @ColumnInfo(defaultValue = "90") val restSeconds: Int = 90,
    /** Exercises sharing a non-null group are performed as a superset. */
    val supersetGroup: Int? = null,
)

/** A workout is "active" while [endedAt] is null; at most one is active at a time. */
@Entity(
    tableName = "workouts",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("routineId"), Index("endedAt")],
)
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val routineId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val durationSeconds: Long,
    val notes: String,
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
        ),
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseId: String,
    val position: Int,
    val notes: String,
    @ColumnInfo(defaultValue = "90") val restSeconds: Int = 90,
    val supersetGroup: Int? = null,
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutExerciseId")],
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val workoutExerciseId: String,
    val position: Int,
    val reps: Int,
    /** Always stored in kilograms. */
    val weight: Double,
    /** Name of [com.kvrae.gainy.domain.model.SetType]. */
    val type: String,
    val rir: Int?,
    /** When the set was checked off; 0 while it is only planned. */
    val completedAt: Long,
    /** Planned sets (pre-filled when a workout starts) are not completed until checked off. */
    @ColumnInfo(defaultValue = "1") val isCompleted: Boolean = true,
    val rpe: Double? = null,
)

@Entity(tableName = "body_measurements", indices = [Index("type", "date")])
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    /** Name of [com.kvrae.gainy.domain.model.MeasurementType]. */
    val type: String,
    /** Kilograms for body weight, percent for body fat, centimeters for lengths. */
    val value: Double,
    val date: Long,
)
