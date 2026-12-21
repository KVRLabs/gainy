package com.kvrae.gainy

import android.app.Application
import com.kvrae.gainy.data.local.createDatabase
import com.kvrae.gainy.data.storage.SharedPreferencesStore
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.timer.AndroidRestTimerNotifier

class GainyApplication : Application() {
    /** One container (and one database) per process, shared across activity recreation. */
    val container: AppContainer by lazy {
        AppContainer(
            database = createDatabase(this),
            store = SharedPreferencesStore(this),
            // Populated from local.properties.
            geminiApiKey = BuildConfig.GEMINI_API_KEY,
            restTimerNotifier = AndroidRestTimerNotifier(this),
        )
    }
}
