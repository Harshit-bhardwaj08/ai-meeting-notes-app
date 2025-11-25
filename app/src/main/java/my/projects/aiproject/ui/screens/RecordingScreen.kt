package my.projects.aiproject.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import my.projects.aiproject.ui.theme.AIProjectTheme
import my.projects.aiproject.ui.viewmodels.RecordingViewModel
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingScreen(
    navigateBack: () -> Unit,
    navigateToSummary: (String) -> Unit
) {
    val context = LocalContext.current
    val viewModel: RecordingViewModel = viewModel(factory = RecordingViewModel.Factory(context))

    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val elapsedTime by viewModel.elapsedTime.collectAsStateWithLifecycle()
    val transcription by viewModel.displayTranscription.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val timeString = String.format(Locale.getDefault(), "%02d:%02d", elapsedTime / 60, elapsedTime % 60)
    val pulseAnim = rememberInfiniteTransition()
    val scale by pulseAnim.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse)
    )
    val colorAlpha by pulseAnim.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse)
    )
    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = colorAlpha)

    // Show error as a Snackbar
    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Record Meeting", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Elapsed Time
            Text(
                text = timeString,
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Transcription Display
            Surface(
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(8.dp)
            ) {
                Text(
                    text = transcription.ifBlank { "Transcription will appear here..." },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated Glowing Record Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(glowColor)
                ) {}
                IconButton(
                    onClick = {
                        if (recordingState is RecordingViewModel.RecordingState.Recording) {
                            viewModel.stopRecording()
                        } else {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context, android.Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                viewModel.startRecording()
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Microphone permission not granted!")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            if (recordingState is RecordingViewModel.RecordingState.Recording) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                ) {
                    Icon(
                        imageVector = if (recordingState is RecordingViewModel.RecordingState.Recording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Toggle Recording",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Progress indicator if transcribing
            if (recordingState is RecordingViewModel.RecordingState.Finished && transcription.isBlank()) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Summarize Button
            Button(
                onClick = {
                    viewModel.stopRecording()
                    if (transcription.isNotBlank()) {
                        navigateToSummary(transcription)
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("No speech detected. Please try recording again.")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = true,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Summarize, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Summarize")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview
@Composable
fun RecordingScreenPreview() {
    AIProjectTheme {
        RecordingScreen({}, {})
    }
}