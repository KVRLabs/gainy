package com.kvrae.gainy.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object RoutinesRoute
@Serializable data object WorkoutRoute
@Serializable data object ChatRoute

/** Destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector,
) {
    HOME(HomeRoute, "Home", Icons.Filled.Home),
    ROUTINES(RoutinesRoute, "Routines", Icons.AutoMirrored.Filled.ListAlt),
}
