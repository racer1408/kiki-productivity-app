package com.kiki.app.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val context = LocalContext.current
    val kiki = LocalKikiColors.current

    var userNameInput by remember { mutableStateOf(settings.userName) }
    var aiUrlInput by remember { mutableStateOf(settings.aiBackendUrl) }
    var aiTokenInput by remember { mutableStateOf(settings.aiAuthToken) }

    LaunchedEffect(settings.userName, settings.aiBackendUrl, settings.aiAuthToken) {
        userNameInput = settings.userName
        aiUrlInput = settings.aiBackendUrl
        aiTokenInput = settings.aiAuthToken
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!raw.isNullOrBlank()) {
                viewModel.importBackup(raw)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Personalize Kiki, notifications, handwriting & backups",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.statusMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                KikiTagChip(
                    text = state.statusMessage!!,
                    backgroundColor = kiki.sageSoft,
                    contentColor = kiki.sageOn
                )
            }
        }

        // Profile & Theme
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profile & Theme", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = userNameInput,
                        onValueChange = { userNameInput = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { viewModel.updateUserName(userNameInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.blush),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Save Name")
                    }

                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Task & Timer Reminders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Schedule local notifications for tasks and timers",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = viewModel::updateNotificationsEnabled
                        )
                    }
                    Text("Reminder Lead Time", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = settings.reminderLeadMinutes == mins,
                                onClick = { viewModel.updateReminderLeadMinutes(mins) },
                                label = { Text(if (mins == 0) "On time" else "${mins}m before") }
                            )
                        }
                    }
                }
            }
        }

        // Handwriting Preferences
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Handwriting Defaults", style = MaterialTheme.typography.titleLarge)
                    Text("Default Font", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HandwritingStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.handwritingStyle == style,
                                onClick = {
                                    viewModel.updateHandwritingDefaults(
                                        style,
                                        settings.paperTemplate,
                                        settings.inkColor,
                                        settings.checkboxStyle,
                                        settings.fontSizeSp,
                                        settings.lineSpacingMultiplier,
                                        settings.marginDp
                                    )
                                },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    Text("Default Paper", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperTemplate.entries.forEach { paper ->
                            FilterChip(
                                selected = settings.paperTemplate == paper,
                                onClick = {
                                    viewModel.updateHandwritingDefaults(
                                        settings.handwritingStyle,
                                        paper,
                                        settings.inkColor,
                                        settings.checkboxStyle,
                                        settings.fontSizeSp,
                                        settings.lineSpacingMultiplier,
                                        settings.marginDp
                                    )
                                },
                                label = { Text(paper.label) }
                            )
                        }
                    }
                    Text("Default Ink", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InkColor.entries.forEach { ink ->
                            FilterChip(
                                selected = settings.inkColor == ink,
                                onClick = {
                                    viewModel.updateHandwritingDefaults(
                                        settings.handwritingStyle,
                                        settings.paperTemplate,
                                        ink,
                                        settings.checkboxStyle,
                                        settings.fontSizeSp,
                                        settings.lineSpacingMultiplier,
                                        settings.marginDp
                                    )
                                },
                                label = { Text(ink.label) }
                            )
                        }
                    }
                }
            }
        }

        // Kiki AI Server Configuration
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kiki AI Backend", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Connect a server-side Gemini function-calling endpoint. Never put API keys inside the APK.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = aiUrlInput,
                        onValueChange = { aiUrlInput = it },
                        label = { Text("Server Endpoint URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = aiTokenInput,
                        onValueChange = { aiTokenInput = it },
                        label = { Text("Optional Bearer Token") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { viewModel.updateAiConfig(aiUrlInput, aiTokenInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Save AI Config")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Command Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Run local natural-language commands without a server",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.offlineCommandMode,
                            onCheckedChange = viewModel::updateOfflineCommandMode
                        )
                    }
                }
            }
        }

        // Data Backup & Privacy
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup & Privacy", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.exportBackup { intent ->
                                    context.startActivity(Intent.createChooser(intent, "Save Kiki Backup"))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = kiki.sage),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Import JSON")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Save AI Chat Locally", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Keep Kiki assistant history on this device only",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.saveAiHistoryLocally,
                            onCheckedChange = viewModel::updateSaveAiHistory
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::clearCompletedTasks,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Done Tasks")
                        }
                        OutlinedButton(
                            onClick = viewModel::clearAiHistory,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear AI Chat")
                        }
                    }
                }
            }
        }
    }
}
