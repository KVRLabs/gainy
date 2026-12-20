package com.kvrae.gainy.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kvrae.gainy.presentation.navigation.ChatRoute
import com.kvrae.gainy.presentation.navigation.SettingsRoute
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import androidx.compose.runtime.CompositionLocalProvider
import com.kvrae.gainy.presentation.navigation.TopLevelDestination
import com.kvrae.gainy.di.AppContainer
import com.kvrae.gainy.presentation.chat.ChatViewModel
import com.kvrae.gainy.presentation.workout.WorkoutViewModel
import com.kvrae.gainy.ui.theme.GainyTheme

/** Shared entry point used by both the Android activity and the iOS view controller. */
@Composable
fun App(container: AppContainer, platformSettings: @Composable () -> Unit = {}) {
    GainyTheme {
        val isReady by container.isReady.collectAsStateWithLifecycle()
        if (!isReady) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@GainyTheme
        }
        val workoutViewModel = viewModel {
            WorkoutViewModel(container.workoutRepository, container.routineRepository, container.restTimer)
        }
        val chatViewModel = viewModel { ChatViewModel(container.aiRepository) }
        val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
        CompositionLocalProvider(LocalWeightUnit provides settings.weightUnit) {
            GainyApp(
                viewModel = workoutViewModel,
                chatViewModel = chatViewModel,
                container = container,
                platformSettings = platformSettings
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GainyApp(
    viewModel: WorkoutViewModel,
    chatViewModel: ChatViewModel,
    container: AppContainer,
    platformSettings: @Composable () -> Unit = {}
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelDestination.entries.firstOrNull { tab ->
        destination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
    }

    Scaffold(
        topBar = {
            // Tabs get the app bar; full-screen flows (workout, chat) draw their own header.
            if (currentTab != null) {
                TopAppBar(
                    title = { Text(currentTab.label) },
                    actions = {
                        IconButton(onClick = { navController.navigate(ChatRoute) }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant")
                        }
                        IconButton(onClick = { navController.navigate(SettingsRoute) }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        },
        bottomBar = {
            if (currentTab != null) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavigationHost(
            navController = navController,
            innerPadding = innerPadding,
            state = state,
            viewModel = viewModel,
            chatViewModel = chatViewModel,
            container = container,
            platformSettings = platformSettings
        )
    }
}
