package com.kvrae.gainy.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object RoutinesRoute
@Serializable data object WorkoutRoute
@Serializable data object ChatRoute
@Serializable data object ExercisesRoute
@Serializable data object HistoryRoute
@Serializable data object ProgressRoute
@Serializable data object BodyRoute
@Serializable data class WorkoutDetailRoute(val workoutId: String)
@Serializable data object SettingsRoute
@Serializable data class RoutineEditorRoute(val routineId: String? = null)
@Serializable data class ExerciseDetailRoute(val exerciseId: String)

/** Destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector,
) {
    HOME(HomeRoute, "Home", Icons.Filled.Home),
    ROUTINES(RoutinesRoute, "Routines", Icons.AutoMirrored.Filled.ListAlt),
    HISTORY(HistoryRoute, "History", Icons.Filled.History),
    PROGRESS(ProgressRoute, "Progress", Icons.Filled.Insights),
    EXERCISES(ExercisesRoute, "Exercises", Icons.Filled.FitnessCenter),
}
