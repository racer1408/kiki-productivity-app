package com.kiki.app.ui.analytics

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import com.kiki.app.ui.timer.formatDurationHuman
import java.time.LocalDate

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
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
            Text("Insights", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Your weekly completion rate, focus time & trends",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.blushSoft.copy(alpha = 0.7f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${state.tasksCompletedToday}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Done today", style = MaterialTheme.typography.bodySmall)
                    }
                }
                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.lavenderSoft.copy(alpha = 0.7f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${state.weeklyCompletionRatePercent}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Weekly rate", style = MaterialTheme.typography.bodySmall)
                    }
                }
                KikiCard(
                    modifier = Modifier.weight(1f),
                    containerColor = kiki.sageSoft.copy(alpha = 0.7f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${state.weeklyFocusMinutes}m", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Focus 7d", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // 7-Day Activity Bar Chart
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Daily Activity (Last 7 Days)", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxScore = state.dailyBars.maxOfOrNull {
                        it.completedTasks * 20 + it.focusMinutes
                    }?.coerceAtLeast(30) ?: 30

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.dailyBars.forEach { bar ->
                            val score = bar.completedTasks * 20 + bar.focusMinutes
                            val fraction = (score.toFloat() / maxScore).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${bar.completedTasks}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height((74 * fraction).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(if (bar.date == LocalDate.now()) kiki.blush else kiki.lavender)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(bar.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Recent Completed Tasks", style = MaterialTheme.typography.titleLarge)
        }

        if (state.recentCompletedTasks.isEmpty()) {
            item {
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Complete tasks to see your completion history here.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.recentCompletedTasks, key = { "done_${it.id}" }) { task ->
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        KikiTagChip(task.categoryName, kiki.sageSoft, kiki.sageOn)
                    }
                }
            }
        }

        item {
            Text("Recent Focus Sessions", style = MaterialTheme.typography.titleLarge)
        }

        items(state.recentFocusSessions, key = { "focus_${it.id}" }) { session ->
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(session.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    KikiTagChip(
                        formatDurationHuman(session.durationSeconds),
                        kiki.lavenderSoft,
                        kiki.lavenderOn
                    )
                }
            }
        }
    }
}
