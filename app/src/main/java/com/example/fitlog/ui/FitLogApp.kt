package com.example.fitlog.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fitlog.ui.catalog.CatalogScreen
import com.example.fitlog.ui.catalog.ExerciseDetailScreen
import com.example.fitlog.ui.catalog.ExerciseDetailViewModel
import com.example.fitlog.ui.history.HistoryScreen
import com.example.fitlog.ui.history.SessionDetailScreen
import com.example.fitlog.ui.history.SessionDetailViewModel
import com.example.fitlog.ui.home.HomeScreen
import com.example.fitlog.ui.home.PresetRoutine
import com.example.fitlog.ui.logger.ActiveWorkoutScreen
import com.example.fitlog.ui.navigation.FitLogRoutes
import com.example.fitlog.ui.navigation.TopLevelDestination

@Composable
fun FitLogApp(
    windowSize: WindowWidthSizeClass,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val useNavigationRail = windowSize != WindowWidthSizeClass.Compact

    // State Hoisting (Lesson 5): giữ tạm thông tin Preset / Custom Routine chọn ở Home
    // để truyền sang Logger (hỗ trợ cả 4 lịch mẫu cố định lẫn Routine cá nhân do người dùng tạo).
    var pendingPresetId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPresetTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPresetSubtitle by rememberSaveable { mutableStateOf("") }
    var pendingPresetExerciseIds by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    var pendingPresetExerciseNames by rememberSaveable { mutableStateOf(ArrayList<String>()) }

    val pendingPreset = if (pendingPresetId != null && pendingPresetTitle != null) {
        PresetRoutine(
            id = pendingPresetId!!,
            title = pendingPresetTitle!!,
            subtitle = pendingPresetSubtitle,
            exerciseIds = pendingPresetExerciseIds,
            exerciseNames = pendingPresetExerciseNames
        )
    } else {
        null
    }

    val clearPendingPreset = {
        pendingPresetId = null
        pendingPresetTitle = null
        pendingPresetSubtitle = ""
        pendingPresetExerciseIds = ArrayList()
        pendingPresetExerciseNames = ArrayList()
    }

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (!useNavigationRail) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(destination) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Mark the Scaffold padding as consumed so screens using imePadding()
                // only add the part of the keyboard that is not already covered.
                .consumeWindowInsets(innerPadding)
        ) {
            if (useNavigationRail) {
                NavigationRail {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(destination) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.HOME.route,
                modifier = Modifier.weight(1f)
            ) {
                composable(TopLevelDestination.HOME.route) {
                    HomeScreen(
                        onStartEmptyWorkout = {
                            clearPendingPreset()
                            navigateToTopLevel(TopLevelDestination.LOGGER)
                        },
                        onStartPresetRoutine = { routine ->
                            pendingPresetId = routine.id
                            pendingPresetTitle = routine.title
                            pendingPresetSubtitle = routine.subtitle
                            pendingPresetExerciseIds = ArrayList(routine.exerciseIds)
                            pendingPresetExerciseNames = ArrayList(routine.exerciseNames)
                            navigateToTopLevel(TopLevelDestination.LOGGER)
                        }
                    )
                }
                composable(TopLevelDestination.CATALOG.route) {
                    CatalogScreen(
                        onExerciseClick = { exercise ->
                            navController.navigate(FitLogRoutes.exerciseDetail(exercise.id))
                        }
                    )
                }
                composable(
                    route = FitLogRoutes.EXERCISE_DETAIL,
                    arguments = listOf(
                        navArgument(ExerciseDetailViewModel.EXERCISE_ID_ARG) {
                            type = NavType.StringType
                        }
                    )
                ) {
                    ExerciseDetailScreen(onBack = { navController.popBackStack() })
                }
                composable(TopLevelDestination.LOGGER.route) {
                    ActiveWorkoutScreen(
                        onWorkoutSaved = {
                            navigateToTopLevel(TopLevelDestination.HISTORY)
                        },
                        pendingPreset = pendingPreset,
                        onPresetConsumed = clearPendingPreset
                    )
                }
                composable(TopLevelDestination.HISTORY.route) {
                    HistoryScreen(
                        onSessionClick = { sessionId ->
                            navController.navigate(FitLogRoutes.sessionDetail(sessionId))
                        }
                    )
                }
                composable(
                    route = FitLogRoutes.SESSION_DETAIL,
                    arguments = listOf(
                        navArgument(SessionDetailViewModel.SESSION_ID_ARG) { type = NavType.LongType }
                    )
                ) {
                    SessionDetailScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
