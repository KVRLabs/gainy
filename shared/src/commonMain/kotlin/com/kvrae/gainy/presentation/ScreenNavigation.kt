package com.kvrae.gainy.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kvrae.gainy.presentation.workout.SetActions
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.exercises.ExerciseDetailScreen
import com.kvrae.gainy.presentation.exercises.ExerciseDetailViewModel
import com.kvrae.gainy.presentation.exercises.ExercisesScreen
import com.kvrae.gainy.presentation.exercises.ExercisesViewModel
import com.kvrae.gainy.presentation.navigation.ExerciseDetailRoute
import com.kvrae.gainy.presentation.navigation.ExercisesRoute
import com.kvrae.gainy.presentation.chat.ChatScreen
import com.kvrae.gainy.presentation.chat.ChatViewModel
import com.kvrae.gainy.presentation.dashboard.DashboardScreen
import com.kvrae.gainy.presentation.navigation.ChatRoute
import com.kvrae.gainy.presentation.history.HistoryScreen
import com.kvrae.gainy.presentation.history.WorkoutDetailScreen
import com.kvrae.gainy.presentation.history.WorkoutDetailViewModel
import com.kvrae.gainy.presentation.navigation.WorkoutDetailRoute
import com.kvrae.gainy.presentation.navigation.HistoryRoute
import com.kvrae.gainy.presentation.body.BodyScreen
import com.kvrae.gainy.presentation.body.BodyViewModel
import com.kvrae.gainy.presentation.navigation.BodyRoute
import com.kvrae.gainy.presentation.navigation.HomeRoute
import com.kvrae.gainy.presentation.navigation.ProgressRoute
import com.kvrae.gainy.presentation.progress.ProgressScreen
import com.kvrae.gainy.presentation.progress.ProgressViewModel
import com.kvrae.gainy.presentation.navigation.RoutineEditorRoute
import com.kvrae.gainy.presentation.navigation.RoutinesRoute
import com.kvrae.gainy.presentation.navigation.SettingsRoute
import com.kvrae.gainy.presentation.settings.SettingsScreen
import com.kvrae.gainy.presentation.routines.RoutineEditorScreen
import com.kvrae.gainy.presentation.routines.RoutineEditorViewModel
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
    platformSettings: @Composable () -> Unit = {},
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
                onCreateTemplate = { navController.navigate(RoutineEditorRoute()) },
                onEditRoutine = { navController.navigate(RoutineEditorRoute(it.id)) },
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
                onNewRoutine = { navController.navigate(RoutineEditorRoute()) },
                onEditRoutine = { navController.navigate(RoutineEditorRoute(it.id)) },
                onStartWorkout = { routine ->
                    viewModel.startWorkout(routine.id)
                    openWorkout()
                },
                onDeleteRoutine = { viewModel.deleteRoutine(it) },
            )
        }
        composable<RoutineEditorRoute> { entry ->
            val routineId = entry.toRoute<RoutineEditorRoute>().routineId
            val editorViewModel = viewModel { RoutineEditorViewModel(routineId, container.routineRepository, container.settingsRepository) }
            val pickerViewModel = viewModel { ExercisesViewModel(container.exerciseRepository) }
            RoutineEditorScreen(
                viewModel = editorViewModel,
                pickerViewModel = pickerViewModel,
                onDone = { navController.popBackStack() },
            )
        }
        composable<WorkoutRoute> {
            val pickerViewModel = viewModel { ExercisesViewModel(container.exerciseRepository) }
            WorkoutScreen(
                state = state,
                pickerViewModel = pickerViewModel,
                restTimer = container.restTimer,
                onBack = { navController.popBackStack() },
                onUpdateNotes = { viewModel.updateWorkoutNotes(it) },
                onUpdateExerciseNotes = { exerciseId, note ->
                    viewModel.updateExerciseNotes(exerciseId, note)
                },
                setActions = remember(viewModel) {
                    SetActions(
                        onValuesChange = viewModel::updateSet,
                        onTypeChange = viewModel::setSetType,
                        onRpeChange = viewModel::setSetRpe,
                        onToggleCompleted = viewModel::toggleSetCompleted,
                        onDelete = viewModel::deleteSet,
                    )
                },
                onAddSet = { viewModel.addSet(it) },
                onRestChange = { id, seconds -> viewModel.setRestSeconds(id, seconds) },
                onSupersetWithNext = { viewModel.supersetWithNext(it) },
                onRemoveFromSuperset = { viewModel.removeFromSuperset(it) },
                onAddExercise = { viewModel.addExercise(it.id) },
                onRemoveExercise = { viewModel.removeExercise(it) },
                onFinishWorkout = {
                    viewModel.finishWorkout()
                    navController.popBackStack()
                },
                onDiscardWorkout = {
                    viewModel.discardWorkout()
                    navController.popBackStack()
                },
            )
        }
        composable<HistoryRoute> {
            HistoryScreen(
                history = state.history,
                prsByWorkout = state.prsByWorkout,
                onOpenWorkout = { navController.navigate(WorkoutDetailRoute(it.id)) },
                onDeleteWorkout = { viewModel.deleteWorkout(it) },
            )
        }
        composable<ProgressRoute> {
            val progressViewModel = viewModel {
                ProgressViewModel(container.workoutRepository, container.bodyMeasurementRepository)
            }
            ProgressScreen(viewModel = progressViewModel, onOpenBody = { navController.navigate(BodyRoute) })
        }
        composable<BodyRoute> {
            val bodyViewModel = viewModel { BodyViewModel(container.bodyMeasurementRepository) }
            BodyScreen(viewModel = bodyViewModel, onBack = { navController.popBackStack() })
        }
        composable<WorkoutDetailRoute> { entry ->
            val workoutId = entry.toRoute<WorkoutDetailRoute>().workoutId
            val detailViewModel = viewModel { WorkoutDetailViewModel(workoutId, container.workoutRepository) }
            WorkoutDetailScreen(viewModel = detailViewModel, onBack = { navController.popBackStack() })
        }
        composable<ExercisesRoute> {
            val exercisesViewModel = viewModel { ExercisesViewModel(container.exerciseRepository) }
            ExercisesScreen(
                viewModel = exercisesViewModel,
                onExerciseClick = { navController.navigate(ExerciseDetailRoute(it.id)) },
            )
        }
        composable<ExerciseDetailRoute> { entry ->
            val exerciseId = entry.toRoute<ExerciseDetailRoute>().exerciseId
            val detailViewModel = viewModel {
                ExerciseDetailViewModel(exerciseId, container.exerciseRepository, container.workoutRepository)
            }
            ExerciseDetailScreen(viewModel = detailViewModel, onBack = { navController.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(
                repository = container.settingsRepository,
                onBack = { navController.popBackStack() },
                extraContent = platformSettings,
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
