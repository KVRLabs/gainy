package com.kvrae.gainy.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.exercises.ExerciseDetailScreen
import com.kvrae.gainy.presentation.exercises.ExercisesScreen
import com.kvrae.gainy.presentation.exercises.ExercisesViewModel
import com.kvrae.gainy.presentation.navigation.ExerciseDetailRoute
import com.kvrae.gainy.presentation.navigation.ExercisesRoute
import com.kvrae.gainy.presentation.chat.ChatScreen
import com.kvrae.gainy.presentation.chat.ChatViewModel
import com.kvrae.gainy.presentation.dashboard.DashboardScreen
import com.kvrae.gainy.presentation.navigation.ChatRoute
import com.kvrae.gainy.presentation.navigation.HomeRoute
import com.kvrae.gainy.presentation.navigation.RoutinesRoute
import com.kvrae.gainy.presentation.navigation.WorkoutRoute
import com.kvrae.gainy.presentation.routines.RoutinesScreen
import com.kvrae.gainy.presentation.workout.WorkoutScreen
import com.kvrae.gainy.presentation.workout.WorkoutUiState
import com.kvrae.gainy.presentation.workout.WorkoutViewModel

@Composable
fun NavigationHost(
    navController: NavHostController,
    innerPadding: PaddingValues,
    state: WorkoutUiState,
    viewModel: WorkoutViewModel,
    chatViewModel: ChatViewModel,
    container: AppContainer,
) {
    val openWorkout = { navController.navigate(WorkoutRoute) { launchSingleTop = true } }

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = Modifier.padding(innerPadding),
    ) {
        composable<HomeRoute> {
            DashboardScreen(
                state = state,
                onCreateTemplate = { navController.navigate(RoutinesRoute) },
                onOpenRoutines = { navController.navigate(RoutinesRoute) },
                onStartWorkout = { routine ->
                    viewModel.startWorkout(routine.id)
                    openWorkout()
                },
                onStartEmptyWorkout = {
                    viewModel.startWorkout(null)
                    openWorkout()
                },
                onResumeWorkout = openWorkout,
                onDeleteTemplate = { viewModel.deleteRoutine(it) },
            )
        }
        composable<RoutinesRoute> {
            RoutinesScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onCreateTemplate = { name, description, exercises ->
                    viewModel.createRoutine(name, description, exercises)
                },
                onDeleteTemplate = { viewModel.deleteRoutine(it) },
            )
        }
        composable<WorkoutRoute> {
            WorkoutScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onUpdateNotes = { viewModel.updateWorkoutNotes(it) },
                onUpdateExerciseNotes = { exerciseId, note ->
                    viewModel.updateExerciseNotes(exerciseId, note)
                },
                onLogSet = { exerciseId, reps, weight, isWarmup ->
                    viewModel.logSet(exerciseId, reps, weight, isWarmup)
                },
                onFinishWorkout = {
                    viewModel.finishWorkout()
                    navController.popBackStack()
                },
                onClear = {
                    viewModel.discardWorkout()
                    navController.popBackStack()
                },
            )
        }
        composable<ExercisesRoute> {
            val exercisesViewModel = viewModel { ExercisesViewModel(container.exerciseRepository) }
            ExercisesScreen(
                viewModel = exercisesViewModel,
                onExerciseClick = { navController.navigate(ExerciseDetailRoute(it.id)) },
            )
        }
        composable<ExerciseDetailRoute> { entry ->
            ExerciseDetailScreen(
                exerciseId = entry.toRoute<ExerciseDetailRoute>().exerciseId,
                repository = container.exerciseRepository,
                onBack = { navController.popBackStack() },
            )
        }
        composable<ChatRoute> {
            ChatScreen(
                viewModel = chatViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
