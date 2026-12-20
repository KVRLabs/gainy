package com.kvrae.gainy.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.kvrae.gainy.presentation.chat.ChatScreen
import com.kvrae.gainy.presentation.dashboard.DashboardScreen
import com.kvrae.gainy.presentation.routines.RoutinesScreen
import com.kvrae.gainy.presentation.workout.WorkoutScreen

@androidx.compose.runtime.Composable
fun NavigationHost(
    navController: androidx.navigation.NavHostController,
    innerPadding: PaddingValues,
    state: com.kvrae.gainy.presentation.workout.WorkoutUiState,
    viewModel: com.kvrae.gainy.presentation.workout.WorkoutViewModel,
    chatViewModel: com.kvrae.gainy.presentation.chat.ChatViewModel
) {
    NavHost(
        navController = navController,
        startDestination = "dashboard",
        modifier = Modifier.padding(innerPadding)
    )
    {
        composable("dashboard") {
            DashboardScreen(
                state = state,
                onCreateTemplate = { navController.navigate("routines") },
                onOpenRoutines = { navController.navigate("routines") },
                onStartWorkout = { routine ->
                    viewModel.startWorkout(routine.id)
                    navController.navigate("workout")
                },
                onDeleteTemplate = { viewModel.deleteRoutine(it) }
            )
        }
        composable("routines") {
            RoutinesScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onCreateTemplate = { name, description, exercises ->
                    viewModel.createRoutine(name, description, exercises)
                    navController.popBackStack()
                },
                onDeleteTemplate = { viewModel.deleteRoutine(it) }
            )
        }
        composable("workout") {
            WorkoutScreen(
                state = state,
                onBack = { navController.popBackStack("dashboard", false) },
                onUpdateNotes = { viewModel.updateWorkoutNotes(it) },
                onUpdateExerciseNotes = { exerciseId, note ->
                    viewModel.updateExerciseNotes(exerciseId, note)
                },
                onLogSet = { exerciseId, reps, weight, isWarmup ->
                    viewModel.logSet(exerciseId, reps, weight, isWarmup)
                },
                onFinishWorkout = {
                    viewModel.finishWorkout()
                    navController.popBackStack("dashboard", false)
                },
                onClear = {
                    viewModel.discardWorkout()
                    navController.popBackStack("dashboard", false)
                }
            )
        }
        composable("chat") {
            ChatScreen(
                viewModel = chatViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}