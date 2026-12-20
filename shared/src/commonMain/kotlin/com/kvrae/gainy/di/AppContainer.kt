package com.kvrae.gainy.di

import com.kvrae.gainy.data.remote.GeminiApi
import com.kvrae.gainy.data.repository.AiRepositoryImpl
import com.kvrae.gainy.data.repository.WorkoutRepositoryImpl
import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.repository.AiRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository

/** Manual dependency container, created once per platform entry point. */
class AppContainer(
    store: KeyValueStore,
    geminiApiKey: String
) {
    val workoutRepository: WorkoutRepository by lazy { WorkoutRepositoryImpl(store) }
    val aiRepository: AiRepository by lazy { AiRepositoryImpl(GeminiApi(apiKey = geminiApiKey)) }
}
