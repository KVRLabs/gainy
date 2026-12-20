package com.kvrae.gainy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kvrae.gainy.data.storage.SharedPreferencesStore
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The API key comes from BuildConfig, populated from local.properties.
        val container = AppContainer(
            store = SharedPreferencesStore(applicationContext),
            geminiApiKey = BuildConfig.GEMINI_API_KEY
        )
        setContent {
            App(container)
        }
    }
}
