package com.kvrae.gainy.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.chat.ChatViewModel
import com.kvrae.gainy.presentation.workout.WorkoutViewModel
import com.kvrae.gainy.ui.theme.GainyTheme

/** Shared entry point used by both the Android activity and the iOS view controller. */
@Composable
fun App(container: AppContainer) {
    val workoutViewModel = viewModel { WorkoutViewModel(container.workoutRepository) }
    val chatViewModel = viewModel { ChatViewModel(container.aiRepository) }
    GainyTheme {
        GainyApp(viewModel = workoutViewModel, chatViewModel = chatViewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GainyApp(
    viewModel: WorkoutViewModel,
    chatViewModel: ChatViewModel
) {
    val navController = rememberNavController()
    val state = viewModel.uiState

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gainy Training") },
                actions = {
                    IconButton(onClick = { navController.navigate("chat") }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        NavigationHost(
            navController = navController,
            innerPadding = innerPadding,
            state = state,
            viewModel = viewModel,
            chatViewModel = chatViewModel
        )
    }
}
