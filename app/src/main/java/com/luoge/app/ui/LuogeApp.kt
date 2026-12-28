package com.luoge.app.ui

import androidx.compose.foundation.background
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.luoge.app.model.UndoKind
import com.luoge.app.ui.archive.ArchiveScreen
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

    fun popIfCurrent(expectedRoute: String) {
        if (
            navController.currentBackStackEntry?.destination?.route == expectedRoute &&
            navController.previousBackStackEntry != null
        ) {
            navController.popBackStack()
        }
    }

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
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable(Route.Home) {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenTask = { navController.navigate(Route.editor(it)) },
                    onOpenDailyTask = { navController.navigate(Route.dailyEditor(it)) },
                    onOpenArchive = {
                        navController.navigate(Route.Archive) { launchSingleTop = true }
                    },
                    onOpenShortcuts = {
                        navController.navigate(Route.Shortcuts) { launchSingleTop = true }
                    },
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
                    onBack = { popIfCurrent(Route.Editor) },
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
                    onBack = { popIfCurrent(Route.DailyEditor) },
                )
            }
            composable(Route.Archive) {
                ArchiveScreen(
                    viewModel = viewModel,
                    onBack = { popIfCurrent(Route.Archive) },
                )
            }
            composable(Route.Shortcuts) {
                ShortcutManagerScreen(
                    viewModel = viewModel,
                    onBack = { popIfCurrent(Route.Shortcuts) },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
