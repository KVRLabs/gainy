package com.kvrae.gainy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kvrae.gainy.data.repository.AiRepositoryImpl
import com.kvrae.gainy.data.repository.WorkoutRepositoryImpl
import com.kvrae.gainy.presentation.GainyApp
import com.kvrae.gainy.presentation.chat.ChatViewModel
import com.kvrae.gainy.presentation.workout.WorkoutViewModel
import com.kvrae.gainy.ui.theme.GainyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val workoutRepository = WorkoutRepositoryImpl(applicationContext)
            // The API key is fetched from BuildConfig which is populated from local.properties
            val aiRepository = AiRepositoryImpl(apiKey = BuildConfig.GEMINI_API_KEY)
            
            val workoutViewModel = WorkoutViewModel(workoutRepository)
            val chatViewModel = ChatViewModel(aiRepository)
            
            GainyTheme {
                GainyApp(
                    viewModel = workoutViewModel,
                    chatViewModel = chatViewModel
                )
            }
        }
    }
}
