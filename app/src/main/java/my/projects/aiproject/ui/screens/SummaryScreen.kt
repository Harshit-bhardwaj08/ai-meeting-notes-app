package my.projects.aiproject.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import my.projects.aiproject.MeetingNotesApplication
import my.projects.aiproject.ui.theme.AIProjectTheme
import my.projects.aiproject.ui.viewmodels.SummaryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    transcription: String,
    navigateBack: () -> Unit,
    navigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as MeetingNotesApplication
    
    // Create ViewModel with factory
    val viewModel: SummaryViewModel = viewModel(
        factory = SummaryViewModel.Factory(
            repository = application.repository,
            transcription = transcription,
            context = context
        )
    )
    
    val meetingTitle by viewModel.meetingTitle.collectAsStateWithLifecycle()
    val participants by viewModel.participants.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isGeneratingSummary by viewModel.isGeneratingSummary.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    
    // For showing snackbar messages
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Handle export state changes
    LaunchedEffect(exportState) {
        when (exportState) {
            is SummaryViewModel.ExportState.Success -> {
                snackbarHostState.showSnackbar(
                    message = "PDF exported successfully",
                    actionLabel = "Share",
                    duration = SnackbarDuration.Long
                ).let { result ->
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.sharePdf((exportState as SummaryViewModel.ExportState.Success).uri)
                    }
                    viewModel.resetExportState()
                }
            }
            is SummaryViewModel.ExportState.Error -> {
                snackbarHostState.showSnackbar(
                    message = (exportState as SummaryViewModel.ExportState.Error).message,
                    duration = SnackbarDuration.Short
                )
                viewModel.resetExportState()
            }
            else -> { /* No action needed */ }
        }
    }
    
    val scrollState = rememberScrollState()

    if (transcription.isBlank()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No transcription available. Please record your speech first.", color = MaterialTheme.colorScheme.error)
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meeting Summary") },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(scrollState)
                ) {
                    // Meeting Title
                    OutlinedTextField(
                        value = meetingTitle,
                        onValueChange = { viewModel.setMeetingTitle(it) },
                        label = { Text("Meeting Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Summary Section
                    Text(
                        text = "AI-Generated Summary",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth()
                        ) {
                            if (isGeneratingSummary) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(36.dp),
                                        strokeWidth = 3.dp
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Generating AI summary...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else {
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Transcription preview
                    Text(
                        text = "Transcription Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val previewText = if (transcription.length > 150) {
                                transcription.take(150) + "..."
                            } else {
                                transcription
                            }
                            
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            
                            if (transcription.length > 150) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${transcription.length} characters total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Participants
                    Text(
                        text = "Participants",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = participants,
                        onValueChange = { viewModel.setParticipants(it) },
                        label = { Text("Add participants") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.exportToPdf() },
                            modifier = Modifier.weight(1f),
                            enabled = exportState !is SummaryViewModel.ExportState.Exporting && !isGeneratingSummary
                        ) {
                            if (exportState is SummaryViewModel.ExportState.Exporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export PDF")
                        }

                        Button(
                            onClick = { viewModel.saveNote(navigateToHome) },
                            modifier = Modifier.weight(1f),
                            enabled = !isGeneratingSummary
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Note")
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SummaryScreenPreview() {
    AIProjectTheme {
        SummaryScreen(
            transcription = "This is a sample transcription of a meeting where we discussed project timelines and goals.",
            navigateBack = {},
            navigateToHome = {}
        )
    }
}