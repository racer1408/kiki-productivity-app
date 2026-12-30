package com.kiki.app.ui.assistant

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.util.Locale

private val QUICK_PROMPTS = listOf(
    "Kiki, make my to-do list for today. Science two lectures, Maths question practice and SST revision.",
    "Show my pending tasks",
    "Start a 45-minute timer",
    "Create tomorrow's reminders",
    "Convert my to-do list into handwritten notes.",
    "Summarise today's productivity"
)

@Composable
fun KikiAssistantScreen(
    viewModel: KikiAssistantViewModel,
    onOpenSettings: () -> Unit,
    onStartTimer: (minutes: Int, label: String) -> Unit,
    onPrepareHandwriting: (source: HandwritingSource, customText: String, heading: String?) -> Unit,
    onNavigateToHandwriting: () -> Unit,
    onNavigateToTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.setInputText(spoken)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KikiOrbAvatar(size = 42.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Kiki AI", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = when {
                            state.isBackendConfigured -> "Server AI connected"
                            state.offlineCommandMode -> "Offline Command Mode"
                            else -> "Setup required"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "AI Settings")
                }
                if (state.messages.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearChat) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Configuration screen if no server AI credentials/URL and not in offline command mode
        if (!state.isBackendConfigured && !state.offlineCommandMode) {
            KikiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = kiki.lavenderSoft.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KikiOrbAvatar(size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Connect Kiki's AI Brain", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "API keys are never stored inside the APK.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Configure your secure server-side AI endpoint in Settings to unlock full conversational Gemini function calling, or enable Offline Command Mode to run natural-language task, timer, and handwriting commands locally.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Configure Server")
                        }
                        OutlinedButton(
                            onClick = viewModel::enableOfflineCommandMode,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Offline Mode")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (state.errorMessage != null) {
            KikiTagChip(
                text = state.errorMessage!!,
                backgroundColor = kiki.blushSoft,
                contentColor = kiki.blushOn
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Chat list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KikiOrbAvatar(size = 86.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "How can I help you today?",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try a quick command below or type your own.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onUndo = { viewModel.undoMessageAction(msg) },
                    onEditPrompt = { viewModel.setInputText(msg.text) }
                )
            }

            if (state.isThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kiki is executing…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Quick prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEach { prompt ->
                AssistChip(
                    onClick = {
                        viewModel.sendMessage(
                            overrideText = prompt,
                            onStartTimer = onStartTimer,
                            onPrepareHandwriting = onPrepareHandwriting,
                            onNavigateToHandwriting = onNavigateToHandwriting,
                            onNavigateToTimer = onNavigateToTimer
                        )
                    },
                    label = {
                        Text(
                            text = if (prompt.length > 34) prompt.take(32) + "…" else prompt,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.inputText,
                onValueChange = viewModel::setInputText,
                placeholder = { Text("Ask Kiki to plan, time, or write…") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            }
                            runCatching { speechLauncher.launch(intent) }
                        }
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = kiki.lavender)
                    }
                }
            )

            IconButton(
                onClick = {
                    viewModel.sendMessage(
                        onStartTimer = onStartTimer,
                        onPrepareHandwriting = onPrepareHandwriting,
                        onNavigateToHandwriting = onNavigateToHandwriting,
                        onNavigateToTimer = onNavigateToTimer
                    )
                },
                enabled = state.inputText.isNotBlank() && !state.isThinking,
                modifier = Modifier
                    .size(48.dp)
                    .background(kiki.blush, CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun KikiOrbAvatar(size: androidx.compose.ui.unit.Dp) {
    val kiki = LocalKikiColors.current
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(pulse)
            .background(
                Brush.linearGradient(listOf(kiki.blush, kiki.lavender, kiki.babyBlue)),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = "Kiki Orb",
            tint = Color.White,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
private fun ChatBubble(
    message: AiMessageEntity,
    onUndo: () -> Unit,
    onEditPrompt: () -> Unit
) {
    val kiki = LocalKikiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            color = if (message.isUser) kiki.blushSoft else kiki.creamCard,
            tonalElevation = 1.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (message.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onEditPrompt, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else if (message.undoPayloadJson != null && !message.isUndone) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KikiTagChip(
                            text = "Executed",
                            backgroundColor = kiki.sageSoft,
                            contentColor = kiki.sageOn
                        )
                        TextButton(
                            onClick = onUndo,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else if (message.isUndone) {
                    Spacer(modifier = Modifier.height(4.dp))
                    KikiTagChip(
                        text = "Undone",
                        backgroundColor = kiki.lavenderSoft,
                        contentColor = kiki.lavenderOn
                    )
                }
            }
        }
    }
}
