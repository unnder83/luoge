package com.luoge.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.luoge.app.model.UndoKind
import com.luoge.app.ui.archive.ArchiveScreen
import com.luoge.app.ui.components.TopLevelBottomBar
import com.luoge.app.ui.components.TopLevelTab
import com.luoge.app.ui.editor.DailyEditorScreen
import com.luoge.app.ui.editor.EditorScreen
import com.luoge.app.ui.home.HomeScreen
import com.luoge.app.ui.shortcuts.ShortcutManagerScreen
import com.luoge.app.ui.theme.Background
import com.luoge.app.ui.theme.BackgroundTop
import com.luoge.app.ui.theme.Success
import com.luoge.app.ui.theme.Surface2
import com.luoge.app.ui.theme.TextPrimary

private object Route {
    const val Home = "home"
    const val Editor = "editor/{taskId}"
    const val DailyEditor = "daily-editor/{taskId}"
    const val Archive = "archive"
    const val Shortcuts = "shortcuts"

    fun editor(taskId: Long) = "editor/$taskId"

    fun dailyEditor(taskId: Long) = "daily-editor/$taskId"
}

@Composable
fun LuogeApp(viewModel: LuogeViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelBar = currentRoute == Route.Home || currentRoute == Route.Archive

    LaunchedEffect(feedback?.token) {
        val current = feedback ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = current.message,
            actionLabel = if (current.undoKind != null) "撤销" else null,
            duration = if (current.undoKind != null) SnackbarDuration.Short else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoFeedback(current.token)
        } else {
            viewModel.clearFeedback(current.token)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(BackgroundTop, Background, Background),
                        center = Offset(0f, 0f),
                        radius = 1_500f,
                    ),
                ),
        )

        NavHost(
            navController = navController,
            startDestination = Route.Home,
            modifier = Modifier.padding(bottom = if (showTopLevelBar) 54.dp else 0.dp),
        ) {
            composable(Route.Home) {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenTask = { navController.navigate(Route.editor(it)) },
                    onOpenDailyTask = { navController.navigate(Route.dailyEditor(it)) },
                    onOpenShortcuts = { navController.navigate(Route.Shortcuts) },
                )
            }
            composable(
                route = Route.Editor,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType }),
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: return@composable
                EditorScreen(
                    taskId = taskId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Route.DailyEditor,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType }),
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: return@composable
                DailyEditorScreen(
                    taskId = taskId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Route.Archive) {
                ArchiveScreen(
                    viewModel = viewModel,
                    onBack = null,
                )
            }
            composable(Route.Shortcuts) {
                ShortcutManagerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }

        if (showTopLevelBar) {
            TopLevelBottomBar(
                selected = if (currentRoute == Route.Archive) {
                    TopLevelTab.Archive
                } else {
                    TopLevelTab.Home
                },
                onSelect = { tab ->
                    val route = when (tab) {
                        TopLevelTab.Home -> Route.Home
                        TopLevelTab.Archive -> Route.Archive
                    }
                    navController.navigate(route) {
                        popUpTo(Route.Home)
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = if (showTopLevelBar) 62.dp else 8.dp,
                ),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Surface2,
                contentColor = TextPrimary,
                actionColor = Success,
                actionContentColor = Success,
                dismissActionContentColor = Color.Transparent,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            )
        }
    }
}
