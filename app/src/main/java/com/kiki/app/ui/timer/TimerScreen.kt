package com.kiki.app.ui.timer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.TimerMode
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiEmptyState
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Focus Timer", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${state.todayFocusMinutes} min focused today · ${state.sessions.size} total sessions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.setFullScreen(true) }) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Full-screen focus mode", tint = kiki.lavender)
                }
            }
        }

        // Main Timer Card
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        TimerMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.activeMode == mode,
                                onClick = { viewModel.selectMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, TimerMode.entries.size)
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.sessionLabel,
                        onValueChange = viewModel::updateSessionLabel,
                        label = { Text("Focus Subject / Task") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    if (state.pendingTasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.pendingTasks.take(8).forEach { task ->
                                FilterChip(
                                    selected = state.linkedTask?.id == task.id,
                                    onClick = {
                                        viewModel.selectTask(if (state.linkedTask?.id == task.id) null else task)
                                    },
                                    label = { Text(task.title, maxLines = 1) }
                                )
                            }
                        }
                    }

                    if (state.activeMode == TimerMode.POMODORO) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            PomodoroPhase.entries.forEach { phase ->
                                val mins = when (phase) {
                                    PomodoroPhase.FOCUS -> state.focusMinutesSetting
                                    PomodoroPhase.SHORT_BREAK -> state.shortBreakSetting
                                    PomodoroPhase.LONG_BREAK -> state.longBreakSetting
                                }
                                FilterChip(
                                    selected = state.pomodoroPhase == phase,
                                    onClick = { viewModel.selectPomodoroPhase(phase) },
                                    label = { Text("${phase.label} (${mins}m)") }
                                )
                            }
                        }
                    } else if (state.activeMode == TimerMode.COUNTDOWN) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(15, 25, 45, 60, 90).forEach { mins ->
                                FilterChip(
                                    selected = state.customCountdownMinutes == mins,
                                    onClick = { viewModel.setCountdownMinutes(mins) },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val progress = when (state.activeMode) {
                        TimerMode.STOPWATCH -> ((state.stopwatchSeconds % 60) / 60f)
                        else -> state.remainingSeconds.toFloat() / state.totalTargetSeconds.coerceAtLeast(1)
                    }
                    val animatedProgress by animateFloatAsState(targetValue = progress, label = "timer_ring")

                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ringBg = kiki.lavenderSoft
                        val ringFg = when (state.activeMode) {
                            TimerMode.POMODORO -> kiki.blush
                            TimerMode.COUNTDOWN -> kiki.lavender
                            TimerMode.STOPWATCH -> kiki.sage
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = ringBg,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringFg,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val displaySec = if (state.activeMode == TimerMode.STOPWATCH) {
                                state.stopwatchSeconds
                            } else {
                                state.remainingSeconds
                            }
                            Text(
                                text = formatSeconds(displaySec),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.activeMode == TimerMode.POMODORO) {
                                Text(
                                    text = "${state.pomodoroPhase.label} · ${state.completedPomodoros} done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = viewModel::resetTimer, shape = CircleShape) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                        }

                        Button(
                            onClick = viewModel::toggleStartPause,
                            colors = ButtonDefaults.buttonColors(containerColor = kiki.blush),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isRunning) "Pause" else "Start")
                        }

                        if (state.activeMode == TimerMode.STOPWATCH) {
                            OutlinedButton(onClick = viewModel::addStopwatchLap, shape = CircleShape) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Lap")
                            }
                            if (state.stopwatchSeconds > 0 && !state.isRunning) {
                                OutlinedButton(onClick = viewModel::saveStopwatchSession, shape = CircleShape) {
                                    Icon(Icons.Rounded.Save, contentDescription = "Save session")
                                }
                            }
                        }
                    }

                    if (state.activeMode == TimerMode.STOPWATCH && state.laps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.laps.forEachIndexed { idx, lapSec ->
                                KikiTagChip(
                                    text = "Lap ${state.laps.size - idx}: ${formatSeconds(lapSec)}",
                                    backgroundColor = kiki.sageSoft,
                                    contentColor = kiki.sageOn
                                )
                            }
                        }
                    }
                }
            }
        }

        // Session History
        item {
            Text("Session History", style = MaterialTheme.typography.titleLarge)
        }

        if (state.sessions.isEmpty()) {
            item {
                KikiEmptyState(
                    icon = Icons.Rounded.History,
                    title = "No focus sessions yet",
                    subtitle = "Complete a Pomodoro, Timer, or Stopwatch session to build your focus history."
                )
            }
        } else {
            items(state.sessions.take(15), key = { it.id }) { session ->
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${session.mode.label} · ${LocalDate.ofEpochDay(session.dateEpochDay).format(DateTimeFormatter.ofPattern("MMM d"))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        KikiTagChip(
                            text = formatDurationHuman(session.durationSeconds),
                            backgroundColor = kiki.sageSoft,
                            contentColor = kiki.sageOn
                        )
                    }
                }
            }
        }
    }

    // Full-Screen Distraction-Free Focus Mode
    if (state.isFullScreen) {
        Dialog(
            onDismissRequest = { viewModel.setFullScreen(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                kiki.lavenderSoft.copy(alpha = 0.55f),
                                kiki.blushSoft.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { viewModel.setFullScreen(false) },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(Icons.Rounded.CloseFullscreen, contentDescription = "Exit full screen")
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = state.sessionLabel.ifBlank { "Deep Focus" },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    val displaySec = if (state.activeMode == TimerMode.STOPWATCH) {
                        state.stopwatchSeconds
                    } else {
                        state.remainingSeconds
                    }
                    Text(
                        text = formatSeconds(displaySec),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = viewModel::toggleStartPause,
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.blush),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 16.dp)
                    ) {
                        Icon(if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.isRunning) "Pause" else "Resume")
                    }
                }
            }
        }
    }

    // Session Completion Dialog asking whether user completed their task
    val completed = state.completedPrompt
    if (completed != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletedPrompt(markTaskDone = false) },
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = kiki.sage, modifier = Modifier.size(36.dp)) },
            title = { Text("Focus Session Complete!") },
            text = {
                val base = "You focused for ${formatDurationHuman(completed.durationSeconds)} on \"${completed.label}\"."
                val ask = if (completed.linkedTask != null) "\n\nDid you complete this task?" else ""
                Text(base + ask)
            },
            confirmButton = {
                if (completed.linkedTask != null) {
                    Button(onClick = { viewModel.dismissCompletedPrompt(markTaskDone = true) }) {
                        Text("Yes, Mark Done")
                    }
                } else {
                    Button(onClick = { viewModel.dismissCompletedPrompt(markTaskDone = false) }) {
                        Text("Great!")
                    }
                }
            },
            dismissButton = {
                if (completed.linkedTask != null) {
                    TextButton(onClick = { viewModel.dismissCompletedPrompt(markTaskDone = false) }) {
                        Text("Still Working")
                    }
                }
            }
        )
    }
}

fun formatSeconds(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format("%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

fun formatDurationHuman(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return when {
        mins >= 60 -> "${mins / 60}h ${mins % 60}m"
        mins > 0 -> "${mins}m"
        else -> "${secs}s"
    }
}
