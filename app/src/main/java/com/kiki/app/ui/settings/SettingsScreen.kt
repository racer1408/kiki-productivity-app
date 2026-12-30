package com.kiki.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.AccentPalette
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.data.model.WeekStartDay
import com.kiki.app.data.model.primaryColor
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
    val kiki = LocalKikiColors.current

    var userNameInput by remember { mutableStateOf(settings.userName) }
    var aiUrlInput by remember { mutableStateOf(settings.aiBackendUrl) }

    LaunchedEffect(settings.userName, settings.aiBackendUrl) {
        userNameInput = settings.userName
        aiUrlInput = settings.aiBackendUrl
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            if (state.statusMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                KikiTagChip(state.statusMessage!!, kiki.sageSoft, kiki.sageOn)
            }
        }

        // Profile, Theme & Accent Colour
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Profile & Appearance", style = MaterialTheme.typography.titleLarge)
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
                    ) { Text("Save Name") }

                    Text("Theme", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) { Text(mode.label, maxLines = 1) }
                        }
                    }

                    Text("Accent Colour", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = settings.accentPalette == palette
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryColor(kiki.isDark))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else kiki.subtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.updateAccentPalette(palette) }
                            )
                        }
                    }
                }
            }
        }

        // Focus & Break Durations
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Focus & Breaks", style = MaterialTheme.typography.titleLarge)
                    Text("Default Focus Duration", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = settings.defaultFocusMinutes == mins,
                                onClick = {
                                    viewModel.updateFocusDurations(mins, settings.shortBreakMinutes, settings.longBreakMinutes)
                                },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    Text("Short Break Duration", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10).forEach { mins ->
                            FilterChip(
                                selected = settings.shortBreakMinutes == mins,
                                onClick = {
                                    viewModel.updateFocusDurations(settings.defaultFocusMinutes, mins, settings.longBreakMinutes)
                                },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                }
            }
        }

        // Preferences (Reminders, Start of Week, Dashboard Summary)
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Preferences", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Task & Timer Reminders", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = viewModel::updateNotificationsEnabled
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Summary on Home", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = settings.showProductivitySummaryOnHome,
                            onCheckedChange = viewModel::updateShowSummaryOnHome
                        )
                    }
                    Text("Start of Week", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeekStartDay.entries.forEach { day ->
                            FilterChip(
                                selected = settings.weekStartDay == day,
                                onClick = { viewModel.updateWeekStartDay(day) },
                                label = { Text(day.label) }
                            )
                        }
                    }
                }
            }
        }

        // Kiki Gemini Backend URL
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kiki Gemini AI", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = aiUrlInput,
                        onValueChange = { aiUrlInput = it },
                        label = { Text("Server Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { viewModel.updateAiBackendUrl(aiUrlInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                        shape = RoundedCornerShape(50)
                    ) { Text("Save AI Endpoint") }
                }
            }
        }

        // Cleanup
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::clearCompletedTasks,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) { Text("Clear Done Tasks") }
                    OutlinedButton(
                        onClick = viewModel::clearAiHistory,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) { Text("Clear AI Chat") }
                }
            }
        }
    }
}
