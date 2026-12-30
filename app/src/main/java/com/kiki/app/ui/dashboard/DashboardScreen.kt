package com.kiki.app.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiGradientBanner
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.components.categoryColors
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    activeTimerRunning: Boolean,
    activeTimerFormatted: String,
    onOpenTodos: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenHandwriting: () -> Unit,
    onOpenKikiAssistant: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current
    val animatedProgress by animateFloatAsState(targetValue = state.progressFraction, label = "dash_progress")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting & Daily Progress Banner
        item {
            KikiGradientBanner(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.todayFormatted,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.greeting}, ${state.userName}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.todayTotalCount == 0) {
                                "Your day is open. Plan gently with Kiki."
                            } else {
                                "${state.todayCompletedCount} of ${state.todayTotalCount} tasks complete · ${state.todayFocusMinutes}m focused"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = kiki.creamCard.copy(alpha = 0.7f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = kiki.blush,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Kiki AI Shortcut Card
        item {
            KikiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = kiki.lavenderSoft.copy(alpha = 0.55f),
                onClick = { onOpenKikiAssistant(null) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(kiki.lavender, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ask Kiki Assistant", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "\"Make my to-do list for today\" or \"Convert to handwritten notes\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Action Row: Focus Timer + Handwritten Planner
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.babyBlueSoft.copy(alpha = 0.6f),
                    onClick = onOpenTimer
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = kiki.babyBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (activeTimerRunning) "Timer: $activeTimerFormatted" else "Focus Timer",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (activeTimerRunning) "Running now" else "Start 25m Pomodoro",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.sageSoft.copy(alpha = 0.6f),
                    onClick = onOpenHandwriting
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = kiki.sage)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Handwritten", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Planner & PDF/PNG",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Pending Tasks
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pending Tasks", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onOpenTodos) { Text("View all") }
                    }
                    if (state.pendingTasks.isEmpty()) {
                        Text(
                            text = "You're all caught up! Add a task or ask Kiki to plan your day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.pendingTasks.forEach { task ->
                            val (bg, fg) = categoryColors(task.category)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleTaskComplete(task) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Complete task",
                                        tint = kiki.blush,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                KikiTagChip(task.category.label, bg, fg)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Reminders
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = kiki.lavender)
                        Text("Upcoming Reminders", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.upcomingReminders.isEmpty()) {
                        Text(
                            text = "No scheduled reminders yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.upcomingReminders.forEach { task ->
                            val dateStr = LocalDate.ofEpochDay(task.dueDateEpochDay)
                                .format(DateTimeFormatter.ofPattern("MMM d"))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(task.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text(
                                    text = "$dateStr · ${String.format("%02d:%02d", task.reminderHour, task.reminderMinute)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = kiki.lavender
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Productivity History
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("7-Day Productivity History", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Completed tasks & focus minutes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxScore = state.weeklyHistory.maxOfOrNull {
                        it.completedTasks * 15 + it.focusMinutes
                    }?.coerceAtLeast(30) ?: 30

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.weeklyHistory.forEach { point ->
                            val score = point.completedTasks * 15 + point.focusMinutes
                            val fraction = (score.toFloat() / maxScore).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${point.completedTasks}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height((68 * fraction).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            if (point.date == LocalDate.now()) kiki.blush else kiki.lavenderSoft
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = point.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
