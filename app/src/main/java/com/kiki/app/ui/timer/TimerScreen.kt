package com.kiki.app.ui.timer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.TimerMode
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiEmptyState
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current

    var showEventDialog by remember { mutableStateOf(false) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Focus & Time",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Pomodoro, custom countdown, stopwatch & day counters",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Mode switcher + circular timer card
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

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.sessionLabel,
                        onValueChange = viewModel::updateSessionLabel,
                        label = { Text("Session Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    if (state.activeMode == TimerMode.POMODORO) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            PomodoroPhase.entries.forEach { phase ->
                                FilterChip(
                                    selected = state.pomodoroPhase == phase,
                                    onClick = { viewModel.selectPomodoroPhase(phase) },
                                    label = { Text("${phase.label} (${phase.defaultMinutes}m)") }
                                )
                            }
                        }
                    } else if (state.activeMode == TimerMode.COUNTDOWN) {
                        Spacer(modifier = Modifier.height(10.dp))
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
                                    text = "${state.pomodoroPhase.label} · ${state.completedPomodoros} cycles",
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

        // Day Counter Between Dates
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Day Counter Between Dates", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    val fmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickingStartDate = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalDate.ofEpochDay(state.startDateEpochDay).format(fmt))
                        }
                        OutlinedButton(
                            onClick = { pickingEndDate = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalDate.ofEpochDay(state.endDateEpochDay).format(fmt))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val diff = state.dateDiff
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KikiTagChip("${diff.totalDays} days", kiki.blushSoft, kiki.blushOn)
                        KikiTagChip("${diff.weeks}w ${diff.remainingDays}d", kiki.lavenderSoft, kiki.lavenderOn)
                        KikiTagChip("${diff.weekdays} weekdays", kiki.babyBlueSoft, kiki.babyBlueOn)
                    }
                }
            }
        }

        // Event Countdowns
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Event Countdowns", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = { showEventDialog = true },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Event")
                }
            }
        }

        if (state.events.isEmpty()) {
            item {
                KikiEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "No event countdowns yet",
                    subtitle = "Add exams, birthdays, or milestones to track days remaining."
                )
            }
        } else {
            items(state.events, key = { "ev_${it.id}" }) { event ->
                val today = LocalDate.now()
                val target = LocalDate.ofEpochDay(event.targetDateEpochDay)
                val daysLeft = ChronoUnit.DAYS.between(today, target)
                val badgeColors = when (event.accentIndex % 4) {
                    0 -> kiki.blushSoft to kiki.blushOn
                    1 -> kiki.lavenderSoft to kiki.lavenderOn
                    2 -> kiki.babyBlueSoft to kiki.babyBlueOn
                    else -> kiki.sageSoft to kiki.sageOn
                }
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = target.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        KikiTagChip(
                            text = when {
                                daysLeft > 0 -> "$daysLeft days left"
                                daysLeft == 0L -> "Today!"
                                else -> "${-daysLeft}d ago"
                            },
                            backgroundColor = badgeColors.first,
                            contentColor = badgeColors.second
                        )
                        IconButton(onClick = { viewModel.deleteCountdownEvent(event) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete event")
                        }
                    }
                }
            }
        }

        // Timer History
        item {
            Text("Recent Focus History", style = MaterialTheme.typography.titleLarge)
        }

        if (state.sessions.isEmpty()) {
            item {
                KikiEmptyState(
                    icon = Icons.Rounded.History,
                    title = "No focus sessions recorded",
                    subtitle = "Complete a Pomodoro, Countdown, or Stopwatch session to see your history."
                )
            }
        } else {
            items(state.sessions.take(15), key = { "sess_${it.id}" }) { session ->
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

    if (showEventDialog) {
        AddCountdownEventDialog(
            onDismiss = { showEventDialog = false },
            onSave = { title, epochDay ->
                viewModel.addCountdownEvent(title, epochDay)
                showEventDialog = false
            }
        )
    }

    if (pickingStartDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(state.startDateEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        viewModel.setStartDate(
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        )
                    }
                    pickingStartDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStartDate = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }

    if (pickingEndDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(state.endDateEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        viewModel.setEndDate(
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        )
                    }
                    pickingEndDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEndDate = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCountdownEventDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetEpochDay by remember { mutableStateOf(LocalDate.now().plusDays(7).toEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Event Countdown") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Date: ${LocalDate.ofEpochDay(targetEpochDay).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) onSave(title, targetEpochDay)
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(targetEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        targetEpochDay = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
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
