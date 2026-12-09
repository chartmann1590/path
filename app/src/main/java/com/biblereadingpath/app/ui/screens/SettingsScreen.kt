package com.biblereadingpath.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.biblereadingpath.app.data.BibleTranslations
import com.biblereadingpath.app.data.remote.OnDeviceLlmService
import com.biblereadingpath.app.data.repository.AiProvider
import com.biblereadingpath.app.ui.theme.ReaderTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToAbout: () -> Unit = {},
    onNavigateToOnboarding: () -> Unit = {},
    onNavigateToFeedback: () -> Unit = {},
    onNavigateToMoreApps: () -> Unit = {}
) {
    val context = LocalContext.current
    val aiProvider by viewModel.aiProvider.collectAsState()
    val ollamaUrl by viewModel.ollamaUrlInput.collectAsState()
    val ollamaModel by viewModel.ollamaModel.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val isLoadingModels by viewModel.isLoadingModels.collectAsState()
    val modelFetchError by viewModel.modelFetchError.collectAsState()
    val urlValidationError by viewModel.urlValidationError.collectAsState()
    val gemmaModel by viewModel.gemmaModel.collectAsState()
    val gemmaModelPath by viewModel.gemmaModelPath.collectAsState()
    val gemmaDownloadProgress by viewModel.gemmaDownloadProgress.collectAsState()
    val isDownloadingGemma by viewModel.isDownloadingGemma.collectAsState()
    val gemmaStatusMessage by viewModel.gemmaStatusMessage.collectAsState()

    val voices by viewModel.ttsVoices.collectAsState()
    val currentVoiceName by viewModel.currentVoice.collectAsState()

    val remindersEnabled by viewModel.remindersEnabled.collectAsState()
    val reminderStartHour by viewModel.reminderStartHour.collectAsState()
    val reminderEndHour by viewModel.reminderEndHour.collectAsState()

    val backupStatus by viewModel.backupStatus.collectAsState()
    val restoreStatus by viewModel.restoreStatus.collectAsState()

    val currentTranslation by viewModel.currentTranslation.collectAsState()
    val readerTheme by viewModel.readerTheme.collectAsState()

    var showPermissionDialog by remember { mutableStateOf(false) }
    var showBackupInstructions by remember { mutableStateOf(false) }

    // Permission launcher for Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setRemindersEnabled(true)
        } else {
            showPermissionDialog = true
        }
    }

    // Backup file picker
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.createBackup(it) }
    }

    // Restore file picker
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.restoreBackup(it) }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Pre-Android 13 doesn't need runtime permission
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Notification Permission Required") },
            text = { Text("To receive study reminders, please enable notifications in your device settings.") },
            confirmButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showBackupInstructions) {
        AlertDialog(
            onDismissRequest = { showBackupInstructions = false },
            title = { Text("Backup & Restore Instructions") },
            text = {
                Column(modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Text("ðŸ“¤ Create Backup:", fontWeight = FontWeight.Bold)
                    Text("â€¢ Tap 'Create Backup' below")
                    Text("â€¢ Choose where to save the file")
                    Text("â€¢ Your progress, notes, favorites, and streak will be saved")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ðŸ“¥ Restore Backup:", fontWeight = FontWeight.Bold)
                    Text("â€¢ Tap 'Restore Backup' below")
                    Text("â€¢ Select your backup file (path_backup_*.json)")
                    Text("â€¢ Your data will be imported")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ðŸ’¡ Tips:", fontWeight = FontWeight.Bold)
                    Text("â€¢ Save backup files to cloud storage (Google Drive, Dropbox)")
                    Text("â€¢ Create backups regularly")
                    Text("â€¢ Transfer files to new devices before restoring")
                    Text("â€¢ Restoring will merge with existing data, not replace it")
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupInstructions = false }) {
                    Text("Got it")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        
        if (modelFetchError != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Text(
                    text = modelFetchError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        
        if (urlValidationError != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Text(
                    text = urlValidationError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Text(
            text = "AI Insights",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Choose remote Ollama or private on-device Gemma 4.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AiProviderRow(
                title = "Off",
                description = "Hide AI actions and skip generation.",
                selected = aiProvider == AiProvider.OFF.name,
                onClick = { viewModel.setAiProvider(AiProvider.OFF.name) }
            )
            AiProviderRow(
                title = "Remote Ollama",
                description = "Use your self-hosted Ollama server.",
                selected = aiProvider == AiProvider.OLLAMA.name,
                onClick = { viewModel.setAiProvider(AiProvider.OLLAMA.name) }
            )
            AiProviderRow(
                title = "On-device Gemma 4",
                description = "Download Gemma 4 and run AI locally with LiteRT-LM.",
                selected = aiProvider == AiProvider.GEMMA_ON_DEVICE.name,
                onClick = {
                    viewModel.setAiProvider(AiProvider.GEMMA_ON_DEVICE.name)
                    viewModel.refreshGemmaStatus()
                }
            )
        }
        
        if (aiProvider == AiProvider.OLLAMA.name) {
            OutlinedTextField(
                value = ollamaUrl,
                onValueChange = { viewModel.setOllamaUrl(it) },
                label = { Text("Ollama URL (e.g. http://192.168.1.5:11434)") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                singleLine = true,
                isError = urlValidationError != null,
                supportingText = if (urlValidationError != null) {
                    { Text(urlValidationError!!, color = MaterialTheme.colorScheme.error) }
                } else null,
                trailingIcon = {
                    IconButton(
                        onClick = { viewModel.fetchModels() },
                        modifier = Modifier.semantics { contentDescription = "Refresh available AI models" }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Models")
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            var expanded by remember { mutableStateOf(false) }
            
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = ollamaModel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Model Name") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    if (isLoadingModels) {
                        DropdownMenuItem(
                            text = { Text("Loading...") },
                            onClick = { }
                        )
                    } else if (availableModels.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No models found. Check URL.") },
                            onClick = { viewModel.fetchModels() }
                        )
                    } else {
                        availableModels.forEach { model ->
                            DropdownMenuItem(
                                text = { Text(model) },
                                onClick = { 
                                    viewModel.setOllamaModel(model)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (aiProvider == AiProvider.GEMMA_ON_DEVICE.name) {
            var gemmaExpanded by remember { mutableStateOf(false) }
            val selectedModel = OnDeviceLlmService.GemmaModel.fromId(gemmaModel)
            val isDownloaded = gemmaModelPath != null

            Spacer(modifier = Modifier.height(12.dp))

            ExposedDropdownMenuBox(
                expanded = gemmaExpanded,
                onExpandedChange = { gemmaExpanded = !gemmaExpanded },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = "${selectedModel.displayName} (${selectedModel.approximateSize})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Gemma 4 model") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gemmaExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = gemmaExpanded,
                    onDismissRequest = { gemmaExpanded = false }
                ) {
                    OnDeviceLlmService.GemmaModel.entries.forEach { model ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(model.displayName)
                                    Text(
                                        text = model.approximateSize,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                viewModel.setGemmaModel(model.id)
                                gemmaExpanded = false
                            }
                        )
                    }
                }
            }

            if (gemmaStatusMessage != null) {
                Text(
                    text = gemmaStatusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (isDownloadingGemma) {
                LinearProgressIndicator(
                    progress = gemmaDownloadProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.downloadSelectedGemmaModel() },
                    enabled = !isDownloadingGemma,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isDownloaded) "Re-download" else "Download")
                }
                OutlinedButton(
                    onClick = { viewModel.initializeSelectedGemmaModel() },
                    enabled = isDownloaded && !isDownloadingGemma,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test")
                }
                IconButton(
                    onClick = { viewModel.deleteSelectedGemmaModel() },
                    enabled = isDownloaded && !isDownloadingGemma
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete downloaded Gemma model")
                }
            }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))
        
        Text(
            text = "Voice & Audio",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        if (voices.isEmpty()) {
            Text("Loading voices...", style = MaterialTheme.typography.bodyMedium)
        } else {
            // Simple list of voices - expanding this could be better but list is fine for v1
            var expanded by remember { mutableStateOf(false) }
            
            ListItem(
                headlineContent = { Text("Reader Voice") },
                supportingContent = { Text(currentVoiceName ?: "Default") },
                modifier = Modifier.clickable { expanded = !expanded }
            )
            
            if (expanded) {
                Card(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                    LazyColumn {
                        items(voices) { voice ->
                            ListItem(
                                headlineContent = { Text(voice.name) },
                                leadingContent = {
                                    RadioButton(
                                        selected = voice.name == currentVoiceName,
                                        onClick = { viewModel.setVoice(voice) }
                                    )
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = { viewModel.previewVoice(voice) },
                                        modifier = Modifier.semantics { contentDescription = "Preview voice ${voice.name}" }
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Preview")
                                    }
                                },
                                modifier = Modifier.clickable { viewModel.setVoice(voice) }
                            )
                        }
                    }
                }
            }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Reminders",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ListItem(
            headlineContent = { Text("Study Reminders") },
            supportingContent = { Text("Get random daily reminders to study") },
            trailingContent = {
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            // Check if we have permission
                            if (hasNotificationPermission()) {
                                viewModel.setRemindersEnabled(true)
                            } else {
                                // Request permission
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setRemindersEnabled(true)
                                }
                            }
                        } else {
                            viewModel.setRemindersEnabled(false)
                        }
                    }
                )
            }
        )

        if (remindersEnabled) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = "Active hours: ${reminderStartHour}:00 - ${reminderEndHour}:00",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "Start Hour: $reminderStartHour:00",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = reminderStartHour.toFloat(),
                    onValueChange = { viewModel.setReminderStartHour(it.toInt()) },
                    valueRange = 0f..23f,
                    steps = 22
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "End Hour: $reminderEndHour:00",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = reminderEndHour.toFloat(),
                    onValueChange = { viewModel.setReminderEndHour(it.toInt()) },
                    valueRange = 0f..23f,
                    steps = 22
                )
                Text(
                    text = "You'll receive one random reminder per day during these hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Backup & Restore",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            TextButton(onClick = { showBackupInstructions = true }) {
                Text("How it works")
            }
        }

        Text(
            text = "Save your progress to move between devices",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { createBackupLauncher.launch(viewModel.getBackupFilename()) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share backup", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create Backup")
            }
            OutlinedButton(
                onClick = { restoreBackupLauncher.launch(arrayOf("application/json")) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Download, contentDescription = "Restore backup", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restore Backup")
            }
        }

        if (backupStatus != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (backupStatus!!.contains("success", ignoreCase = true))
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = backupStatus!!,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (restoreStatus != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (restoreStatus!!.contains("completed", ignoreCase = true))
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = restoreStatus!!,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Bible Translation",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        var translationExpanded by remember { mutableStateOf(false) }
        val currentTranslationObj = BibleTranslations.getTranslationById(currentTranslation)
            ?: BibleTranslations.getDefault()
        
        ExposedDropdownMenuBox(
            expanded = translationExpanded,
            onExpandedChange = { translationExpanded = !translationExpanded },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = currentTranslationObj.displayName,
                onValueChange = {},
                readOnly = true,
                label = { Text("Translation") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = translationExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = translationExpanded,
                onDismissRequest = { translationExpanded = false }
            ) {
                BibleTranslations.AVAILABLE_TRANSLATIONS.forEach { translation ->
                    DropdownMenuItem(
                        text = { 
                            Column {
                                Text(translation.displayName)
                                if (translation.description != null) {
                                    Text(
                                        text = translation.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        onClick = { 
                            viewModel.setTranslation(translation.id)
                            translationExpanded = false
                        }
                    )
                }
            }
        }



        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Reader Theme",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Choose the reading background that is most comfortable",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReaderTheme.entries.forEach { theme ->
                OutlinedCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setReaderTheme(theme.name) },
                    colors = CardDefaults.cardColors(
                        containerColor = theme.backgroundColor
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = theme.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textColor,
                            fontWeight = if (readerTheme.equals(theme.name, ignoreCase = true)) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }


        Divider(modifier = Modifier.padding(vertical = 16.dp))

        ListItem(
            headlineContent = { Text("Show Tutorial") },
            supportingContent = { Text("Replay the app tutorial") },
            modifier = Modifier.clickable {
                viewModel.resetTutorial()
                onNavigateToOnboarding()
            }
        )

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        ListItem(
            headlineContent = { Text("About") },
            supportingContent = { Text("App information and GitHub repository") },
            modifier = Modifier.clickable {
                onNavigateToAbout()
            }
        )

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        ListItem(
            headlineContent = { Text("More apps from this developer") },
            supportingContent = { Text("Check out our other privacy-first apps") },
            modifier = Modifier.clickable {
                onNavigateToMoreApps()
            }
        )

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        ListItem(
            headlineContent = { Text("Support & Feedback") },
            supportingContent = { Text("Report a problem or send feedback to developers") },
            modifier = Modifier.clickable {
                onNavigateToFeedback()
            }
        )

        val privacyContext = androidx.compose.ui.platform.LocalContext.current
        if (com.biblereadingpath.app.ui.components.AdConsent.isPrivacyOptionsRequired(privacyContext)) {
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            ListItem(
                headlineContent = { Text("Ad privacy choices") },
                supportingContent = { Text("Change your ad consent choices") },
                modifier = Modifier.clickable {
                    (privacyContext as? android.app.Activity)?.let {
                        com.biblereadingpath.app.ui.components.AdConsent.showPrivacyOptions(it)
                    }
                }
            )
        }
    }
}

@Composable
private fun AiProviderRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        leadingContent = {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
        },
        modifier = Modifier.clickable { onClick() }
    )
}

