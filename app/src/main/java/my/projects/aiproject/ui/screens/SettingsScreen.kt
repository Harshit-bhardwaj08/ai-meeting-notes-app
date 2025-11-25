package my.projects.aiproject.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import my.projects.aiproject.MeetingNotesApplication
import my.projects.aiproject.ui.theme.AIProjectTheme
import my.projects.aiproject.util.PreferencesManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navigateBack: () -> Unit
) {
    val context = LocalContext.current
    val preferencesManager = remember { PreferencesManager(context) }
    val coroutineScope = rememberCoroutineScope()
    
    // Load settings from preferences
    var darkTheme by remember { mutableStateOf(preferencesManager.darkTheme) }
    var summarizationLevel by remember { mutableStateOf(preferencesManager.summarizationLevel) }
    var autoExport by remember { mutableStateOf(preferencesManager.autoExport) }
    var selectedLanguage by remember { mutableStateOf(preferencesManager.selectedLanguage) }
    
    // API key state
    var apiKey by remember { mutableStateOf(preferencesManager.huggingFaceApiKey) }
    var apiKeySaved by remember { mutableStateOf(false) }
    var isApiKeyVisible by remember { mutableStateOf(false) }
    
    // Pre-populate with the key we passed if it's empty
    LaunchedEffect(Unit) {
        // Check if API key is not set and we have a key to set
        if (apiKey.isEmpty()) {
            // User must provide their own Hugging Face API key here
            // preferencesManager.initializeWithApiKey("")
            // apiKey = preferencesManager.huggingFaceApiKey
        }
    }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {
            // App Preferences Section
            Text(
                text = "App Preferences",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // App theme
            ListItem(
                headlineContent = { Text("Dark Theme") },
                supportingContent = { Text("Enable dark mode for the app") },
                trailingContent = {
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { 
                            darkTheme = it 
                            coroutineScope.launch {
                                preferencesManager.darkTheme = it
                            }
                        }
                    )
                },
                leadingContent = {
                    Icon(
                        Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Divider()

            // Language
            ListItem(
                headlineContent = { Text("Language") },
                supportingContent = { Text("Select recognition language") },
                trailingContent = { 
                    TextButton(onClick = { /* Show dialog to select language */ }) {
                        Text(selectedLanguage)
                    }
                },
                leadingContent = {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // AI Settings Section
            Text(
                text = "AI Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            // Hugging Face API Key
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Hugging Face API Key",
                    style = MaterialTheme.typography.titleMedium
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { 
                            apiKey = it
                            apiKeySaved = false
                        },
                        label = { Text("API Key") },
                        visualTransformation = if (isApiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.weight(1f),
                        trailingIcon = {
                            IconButton(onClick = { isApiKeyVisible = !isApiKeyVisible }) {
                                Icon(
                                    if (isApiKeyVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle visibility"
                                )
                            }
                        }
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                preferencesManager.huggingFaceApiKey = apiKey
                                apiKeySaved = true
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
                
                if (apiKeySaved) {
                    Text(
                        text = "API key saved successfully!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "Required for online AI summarization",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Divider()

            // Summarization level
            ListItem(
                headlineContent = { Text("Summarization Level") },
                supportingContent = { Text("Control how concise the AI summaries are") },
                trailingContent = {
                    Row {
                        // Level slider/buttons
                        TextButton(
                            onClick = { 
                                if (summarizationLevel > 1) {
                                    summarizationLevel--
                                    coroutineScope.launch {
                                        preferencesManager.summarizationLevel = summarizationLevel
                                    }
                                }
                            },
                            enabled = summarizationLevel > 1
                        ) {
                            Text("-")
                        }
                        Text(
                            text = when (summarizationLevel) {
                                1 -> "Detailed"
                                2 -> "Balanced"
                                else -> "Concise"
                            },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        TextButton(
                            onClick = { 
                                if (summarizationLevel < 3) {
                                    summarizationLevel++
                                    coroutineScope.launch {
                                        preferencesManager.summarizationLevel = summarizationLevel
                                    }
                                }
                            },
                            enabled = summarizationLevel < 3
                        ) {
                            Text("+")
                        }
                    }
                },
                leadingContent = {
                    Icon(
                        Icons.Default.Summarize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Export Options Section
            Text(
                text = "Export Options",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Auto export
            ListItem(
                headlineContent = { Text("Auto Export to PDF") },
                supportingContent = { Text("Automatically create PDF after saving notes") },
                trailingContent = {
                    Switch(
                        checked = autoExport,
                        onCheckedChange = { 
                            autoExport = it 
                            coroutineScope.launch {
                                preferencesManager.autoExport = it
                            }
                        }
                    )
                },
                leadingContent = {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Storage and Data Section
            Text(
                text = "Storage and Data",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Clear cache button
            ListItem(
                headlineContent = { Text("Clear Cache") },
                supportingContent = { Text("Remove temporary files and cache") },
                trailingContent = {
                    TextButton(onClick = { /* Clear cache logic */ }) {
                        Text("Clear")
                    }
                },
                leadingContent = {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Divider()

            // Export database
            ListItem(
                headlineContent = { Text("Export Database") },
                supportingContent = { Text("Backup all your notes") },
                trailingContent = {
                    TextButton(onClick = { /* Export database logic */ }) {
                        Text("Export")
                    }
                },
                leadingContent = {
                    Icon(
                        Icons.Default.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // About Section
            Text(
                text = "About",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // App version
            ListItem(
                headlineContent = { Text("App Version") },
                supportingContent = { Text("1.0.0") },
                leadingContent = {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Divider()

            // Developers
            ListItem(
                headlineContent = { Text("Developers") },
                supportingContent = {
                    Text("Vansh Harkirat Singh, Bhavninder Singh, Prateek Singh, Harshit")
                },
                leadingContent = {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    AIProjectTheme {
        SettingsScreen(
            navigateBack = {}
        )
    }
}