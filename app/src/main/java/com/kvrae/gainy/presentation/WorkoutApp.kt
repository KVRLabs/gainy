package com.kvrae.gainy.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kvrae.gainy.presentation.dashboard.DashboardScreen
import com.kvrae.gainy.presentation.routines.RoutinesScreen
import com.kvrae.gainy.presentation.workout.WorkoutScreen
import com.kvrae.gainy.presentation.workout.WorkoutViewModel
import com.kvrae.gainy.presentation.chat.ChatScreen
import com.kvrae.gainy.presentation.chat.ChatViewModel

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
