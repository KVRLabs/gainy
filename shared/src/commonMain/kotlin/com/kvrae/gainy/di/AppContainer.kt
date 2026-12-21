package com.kvrae.gainy.di

import com.kvrae.gainy.data.legacy.LegacyDataImporter
import com.kvrae.gainy.data.local.AppDatabase
import com.kvrae.gainy.data.remote.GeminiApi
import com.kvrae.gainy.data.repository.AiRepositoryImpl
import com.kvrae.gainy.data.repository.BodyMeasurementRepositoryImpl
import com.kvrae.gainy.data.repository.ExerciseRepositoryImpl
import com.kvrae.gainy.data.repository.RoutineRepositoryImpl
import com.kvrae.gainy.data.repository.SettingsRepositoryImpl
import com.kvrae.gainy.data.repository.WorkoutRepositoryImpl
import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.data.timer.NoOpRestTimerNotifier
import com.kvrae.gainy.data.timer.RestTimer
import com.kvrae.gainy.data.timer.RestTimerNotifier
import com.kvrae.gainy.domain.repository.AiRepository
import com.kvrae.gainy.domain.repository.BodyMeasurementRepository
import com.kvrae.gainy.domain.repository.ExerciseRepository
import com.kvrae.gainy.domain.repository.RoutineRepository
import com.kvrae.gainy.domain.repository.SettingsRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manual dependency container. Create exactly one per process (Application on Android,
 * a top-level singleton on iOS) so there is a single database instance.
 */
class AppContainer(
    database: AppDatabase,
    store: KeyValueStore,
    geminiApiKey: String,
    restTimerNotifier: RestTimerNotifier = NoOpRestTimerNotifier,
) {
    val exerciseRepository: ExerciseRepository = ExerciseRepositoryImpl(database.exerciseDao())
    val routineRepository: RoutineRepository = RoutineRepositoryImpl(database.routineDao())
    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(store)
    val bodyMeasurementRepository: BodyMeasurementRepository =
        BodyMeasurementRepositoryImpl(database.bodyMeasurementDao())
    val restTimer = RestTimer(store, restTimerNotifier)
    val workoutRepository: WorkoutRepository = WorkoutRepositoryImpl(
        workoutDao = database.workoutDao(),
        routineDao = database.routineDao(),
        defaultRestSeconds = { settingsRepository.settings.value.defaultRestSeconds },
    )
    val aiRepository: AiRepository by lazy { AiRepositoryImpl(GeminiApi(apiKey = geminiApiKey)) }

    private val _isReady = MutableStateFlow(false)

    /** True once the exercise library is seeded and legacy data imported. */
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val legacyImporter = LegacyDataImporter(
        store = store,
        exercises = exerciseRepository,
        routineDao = database.routineDao(),
        workoutDao = database.workoutDao(),
    )

    init {
        CoroutineScope(SupervisorJob()).launch {
            try {
                exerciseRepository.ensureSeeded()
                legacyImporter.importIfNeeded()
            } catch (e: Exception) {
                // Don't block the app; the next launch retries both steps.
                println("Gainy: startup data initialization failed: $e")
            } finally {
                _isReady.value = true
            }
        }
    }
}
