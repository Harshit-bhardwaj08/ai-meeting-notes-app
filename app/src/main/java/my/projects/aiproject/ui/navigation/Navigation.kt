package my.projects.aiproject.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import my.projects.aiproject.ui.screens.HomeScreen
import my.projects.aiproject.ui.screens.NoteDetailsScreen
import my.projects.aiproject.ui.screens.RecordingScreen
import my.projects.aiproject.ui.screens.SettingsScreen
import my.projects.aiproject.ui.screens.SummaryScreen

// Define navigation routes
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Recording : Screen("recording")
    object Summary : Screen("summary")
    object NoteDetails : Screen("note_details/{noteId}") {
        fun createRoute(noteId: Int) = "note_details/$noteId"
    }
    object Settings : Screen("settings")
}

@Composable
fun AppNavigation(
    navController: NavController,
    modifier: Modifier = Modifier,
    showSnackbar: (String) -> Unit = {}
) {
    // Shared state for transcription data
    var currentTranscription by rememberSaveable { mutableStateOf("") }

    NavHost(
        navController = navController as NavHostController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                navigateToRecording = { 
                    navController.navigate(Screen.Recording.route) 
                },
                navigateToNoteDetails = { noteId ->
                    navController.navigate(Screen.NoteDetails.createRoute(noteId))
                },
                navigateToSettings = { 
                    navController.navigate(Screen.Settings.route) 
                }
            )
        }

        composable(Screen.Recording.route) {
            RecordingScreen(
                navigateBack = { navController.popBackStack() },
                navigateToSummary = { transcription ->
                    if (transcription.isBlank()) {
                        showSnackbar("No speech detected. Please try recording again.")
                    } else {
                        // Save the transcription before navigating
                        currentTranscription = transcription
                        navController.navigate(Screen.Summary.route)
                    }
                }
            )
        }

        composable(Screen.Summary.route) {
            SummaryScreen(
                transcription = currentTranscription,
                navigateBack = { navController.popBackStack() },
                navigateToHome = {
                    // Clear the transcription data when returning to home
                    currentTranscription = ""
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.NoteDetails.route,
            arguments = listOf(
                navArgument("noteId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getInt("noteId") ?: 0
            NoteDetailsScreen(
                noteId = noteId,
                navigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                navigateBack = { navController.popBackStack() }
            )
        }
    }
}