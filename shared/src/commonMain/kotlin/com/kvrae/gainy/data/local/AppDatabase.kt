package com.kvrae.gainy.data.local

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kvrae.gainy.data.local.dao.BodyMeasurementDao
import com.kvrae.gainy.data.local.dao.ExerciseDao
import com.kvrae.gainy.data.local.dao.RoutineDao
import com.kvrae.gainy.data.local.dao.WorkoutDao
import com.kvrae.gainy.data.local.entity.BodyMeasurementEntity
import com.kvrae.gainy.data.local.entity.ExerciseEntity
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutEntity
import com.kvrae.gainy.data.local.entity.WorkoutExerciseEntity
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        BodyMeasurementEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        // v2: routine targets, rest times, supersets, planned (uncompleted) sets and RPE.
        AutoMigration(from = 1, to = 2),
        // v3: body measurements.
        AutoMigration(from = 2, to = 3),
    ],
)
@TypeConverters(Converters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao

    companion object {
        const val FILE_NAME = "gainy.db"
    }
}

// Room generates the `actual` implementations for each platform.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/** Finishes a platform-specific builder with the shared driver and dispatcher. */
fun RoomDatabase.Builder<AppDatabase>.buildGainyDatabase(): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
