package com.kvrae.gainy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.kvrae.gainy.data.local.entity.RoutineEntity
import com.kvrae.gainy.data.local.entity.RoutineExerciseEntity
import com.kvrae.gainy.data.local.entity.RoutineWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY createdAt DESC")
    abstract fun observeAll(): Flow<List<RoutineWithExercises>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    abstract suspend fun getById(id: String): RoutineWithExercises?

    @Upsert
    abstract suspend fun upsert(routine: RoutineEntity)

    @Insert
    abstract suspend fun insertExercises(exercises: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    abstract suspend fun deleteExercises(routineId: String)

    @Query("DELETE FROM routines WHERE id = :id")
    abstract suspend fun delete(id: String)

    /** Saves the routine and replaces its exercise list atomically. */
    @Transaction
    open suspend fun save(routine: RoutineEntity, exercises: List<RoutineExerciseEntity>) {
        upsert(routine)
        deleteExercises(routine.id)
        insertExercises(exercises)
    }
}
