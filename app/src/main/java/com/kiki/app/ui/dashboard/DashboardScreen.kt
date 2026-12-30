package com.kiki.app.ui.dashboard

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.ui.components.HandwrittenCheckbox
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.theme.CaveatFontFamily
import com.kiki.app.ui.theme.LocalKikiColors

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting Header (matching reference UI)
        item {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = state.todayFormatted,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.greeting}, ${state.userName}!",
                    style = MaterialTheme.typography.displaySmall,
                    color = kiki.blush
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "A little progress every day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Two Pastel Hero Cards Side-by-Side: My tasks + Focus time
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.blushSoft,
                    onClick = onOpenTodos
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Icon(
                            Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = kiki.blushOn,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "My tasks",
                            style = MaterialTheme.typography.titleMedium,
                            color = kiki.blushOn
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format("%02d", state.pendingTasks.size),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = kiki.blush
                        )
                        Text(
                            text = "Pending",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kiki.blushOn.copy(alpha = 0.75f)
                        )
                    }
                }

                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.lavenderSoft,
                    onClick = onOpenTimer
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = kiki.lavenderOn,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Focus time",
                            style = MaterialTheme.typography.titleMedium,
                            color = kiki.lavenderOn
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (activeTimerRunning) activeTimerFormatted else "25:00",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = kiki.lavender
                        )
                        Text(
                            text = if (activeTimerRunning) "Running now" else "Start studying",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kiki.lavenderOn.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        // Ask Kiki Card (Sage Green, matching reference UI)
        item {
            KikiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = kiki.sageSoft,
                onClick = { onOpenKikiAssistant(null) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(kiki.sage.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = kiki.sageOn)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ask Kiki",
                            style = MaterialTheme.typography.titleMedium,
                            color = kiki.sageOn
                        )
                        Text(
                            text = "Your personal AI assistant",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kiki.sageOn.copy(alpha = 0.75f)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = kiki.sageOn,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Handwritten Notes Card (Baby Blue)
        item {
            KikiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = kiki.babyBlueSoft,
                onClick = onOpenHandwriting
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(kiki.babyBlue.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = kiki.babyBlueOn)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Handwritten Notes",
                            style = MaterialTheme.typography.titleMedium,
                            color = kiki.babyBlueOn
                        )
                        Text(
                            text = "See your to-do list in handwriting",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kiki.babyBlueOn.copy(alpha = 0.75f)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = kiki.babyBlueOn,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Clean Today's Tasks Preview with Handwritten Checkboxes
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's List", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onOpenTodos) { Text("See all") }
                    }
                    if (state.pendingTasks.isEmpty()) {
                        Text(
                            text = "Nothing pending right now. Tap My tasks to add one!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.pendingTasks.take(4).forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HandwrittenCheckbox(
                                    checked = task.isCompleted,
                                    inkColor = kiki.blush,
                                    onClick = { viewModel.toggleTaskComplete(task) }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = task.title,
                                    fontFamily = CaveatFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
