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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.util.Locale

private val QUICK_PROMPTS = listOf(
    "Make today's to-do list: Science two lectures, Maths practice and SST revision" to "Make today's list",
    "Show my pending tasks" to "Pending tasks",
    "Start a 45-minute timer" to "45m timer",
    "Convert my to-do list into handwritten notes." to "Handwrite my list",
    "Summarise today's productivity" to "Today's summary"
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
        // Minimal Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KikiOrbAvatar(size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Kiki Assistant", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (state.isBackendConfigured) "Cloud AI" else "Ready to help",
                        style = MaterialTheme.typography.labelSmall,
                        color = kiki.sage
                    )
                }
            }
            if (state.messages.isNotEmpty()) {
                IconButton(onClick = viewModel::clearChat) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                }
            }
        }

        // Chat Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KikiOrbAvatar(size = 92.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Hello! How can I help you today?",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ask me to add tasks, start a focus timer, or turn your to-do list into handwritten notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onUndo = { viewModel.undoMessageAction(msg) }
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
                        Text("Kiki is working…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Clean 1-row quick suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEach { (fullPrompt, shortLabel) ->
                AssistChip(
                    onClick = {
                        viewModel.sendMessage(
                            overrideText = fullPrompt,
                            onStartTimer = onStartTimer,
                            onPrepareHandwriting = onPrepareHandwriting,
                            onNavigateToHandwriting = onNavigateToHandwriting,
                            onNavigateToTimer = onNavigateToTimer
                        )
                    },
                    label = { Text(shortLabel) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Input Bar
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
                placeholder = { Text("Ask Kiki anything…") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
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
            contentDescription = "Kiki",
            tint = Color.White,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

@Composable
private fun ChatBubble(
    message: AiMessageEntity,
    onUndo: () -> Unit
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
            color = if (message.isUser) kiki.lavenderSoft else kiki.creamCard,
            tonalElevation = 1.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (!message.isUser && message.undoPayloadJson != null && !message.isUndone) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KikiTagChip(
                            text = "Done",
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
                } else if (!message.isUser && message.isUndone) {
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
