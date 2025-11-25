package my.projects.aiproject

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import my.projects.aiproject.ui.components.BottomNavigationBar
import my.projects.aiproject.ui.navigation.AppNavigation
import my.projects.aiproject.ui.theme.AIProjectTheme

class MainActivity : ComponentActivity() {
    private val requiredPermissions: Array<String>
        get() {
            val permissions = mutableListOf(
                Manifest.permission.RECORD_AUDIO
            )
            // Only request storage permissions on Android 10 and below
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            return permissions.toTypedArray()
        }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (!allGranted) {
            showPermissionDeniedSnackbar()
        }
    }

    private fun checkAndRequestPermissions() {
        val toRequest = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (toRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(toRequest)
        }
    }

    private fun showPermissionDeniedSnackbar() {
        // Show a dialog guiding the user to app settings
        AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("Speech input and file write/read will be unavailable without the required permissions. Please enable them in app settings.")
            .setPositiveButton("Open Settings") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            // 1) Ask for mic + storage permissions
            checkAndRequestPermissions()

            // 2) Enable edge-to-edge content
            enableEdgeToEdge()

            // 3) Compose UI
            setContent {
                AIProjectTheme {
                    val snackbarHostState = remember { SnackbarHostState() }
                    val scope = rememberCoroutineScope()

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainContent(
                            snackbarHostState = snackbarHostState,
                            showSnackbar = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // Global error handler for startup
            AlertDialog.Builder(this)
                .setTitle("Startup Error")
                .setMessage("An error occurred during app startup: ${e.localizedMessage}")
                .setPositiveButton("OK", null)
                .show()
        }
    }
}

@Composable
fun MainContent(
    snackbarHostState: SnackbarHostState,
    showSnackbar: (String) -> Unit
) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { BottomNavigationBar(navController = navController) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        AppNavigation(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
            showSnackbar = showSnackbar
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MainContentPreview() {
    AIProjectTheme {
        MainContent(
            snackbarHostState = remember { SnackbarHostState() },
            showSnackbar = {}
        )
    }
}
