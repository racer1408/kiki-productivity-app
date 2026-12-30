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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.util.Locale

private val QUICK_PROMPTS = listOf(
    "Kiki, organise my day." to "Organise my day",
    "Add Maths practice to my tasks for today." to "Add Maths today",
    "Start a 45-minute focus session." to "45m focus",
    "Show my overdue tasks." to "Overdue tasks",
    "How productive was I this week?" to "Weekly stats"
)

@Composable
fun KikiAssistantScreen(
    viewModel: KikiAssistantViewModel,
    onStartTimer: (minutes: Int, label: String) -> Unit,
    onPauseTimer: () -> Unit,
    onNavigateToPlanner: () -> Unit,
    onNavigateToTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current
    val listState = rememberLazyListState()
    var urlInput by remember(state.backendUrl) { mutableStateOf(state.backendUrl) }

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
        // Frosted Header Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            shape = RoundedCornerShape(22.dp),
            color = kiki.creamCard.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, kiki.subtleBorder.copy(alpha = 0.7f)),
            shadowElevation = if (kiki.isDark) 0.dp else 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KikiOrbAvatar(size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Kiki AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (state.isBackendConfigured) kiki.sage else kiki.blush, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isBackendConfigured) "Gemini Connected" else "Setup Needed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (state.messages.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearChat) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                    }
                }
            }
        }

        if (!state.isBackendConfigured) {
            Spacer(modifier = Modifier.height(14.dp))
            KikiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = kiki.lavenderSoft.copy(alpha = 0.65f)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connect Kiki Gemini Backend", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Kiki uses the Google Gemini API on a secure server (GEMINI_API_KEY stays on the server, never in the app). Enter your backend URL below to activate AI commands and scheduling.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Backend URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { viewModel.saveBackendUrl(urlInput) },
                        enabled = urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Connect Gemini Backend")
                    }
                }
            }
        }

        // Chat Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KikiOrbAvatar(size = 104.dp)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Make today count.",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ask Kiki to add tasks, reschedule your day, start a focus timer, or build a daily schedule.",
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = kiki.lavender
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kiki is thinking…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Pastel Suggestion Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEachIndexed { idx, (fullPrompt, shortLabel) ->
                val pillBg = when (idx % 3) {
                    0 -> kiki.blushSoft
                    1 -> kiki.lavenderSoft
                    else -> kiki.sageSoft
                }
                val pillFg = when (idx % 3) {
                    0 -> kiki.blushOn
                    1 -> kiki.lavenderOn
                    else -> kiki.sageOn
                }
                Surface(
                    onClick = {
                        viewModel.sendMessage(
                            overrideText = fullPrompt,
                            onStartTimer = onStartTimer,
                            onPauseTimer = onPauseTimer,
                            onNavigateToPlanner = onNavigateToPlanner,
                            onNavigateToTimer = onNavigateToTimer
                        )
                    },
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    border = BorderStroke(1.dp, kiki.subtleBorder.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = shortLabel,
                        color = pillFg,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Floating Pill Composer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(28.dp),
            color = kiki.creamCard,
            border = BorderStroke(1.dp, kiki.subtleBorder),
            shadowElevation = if (kiki.isDark) 0.dp else 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.inputText.isEmpty()) {
                        Text(
                            text = "Ask Kiki anything…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    BasicTextField(
                        value = state.inputText,
                        onValueChange = viewModel::setInputText,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(kiki.blush),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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

                val canSend = state.inputText.isNotBlank() && !state.isThinking
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (canSend) listOf(kiki.blush, kiki.lavender) else listOf(kiki.blushSoft, kiki.lavenderSoft)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            viewModel.sendMessage(
                                onStartTimer = onStartTimer,
                                onPauseTimer = onPauseTimer,
                                onNavigateToPlanner = onNavigateToPlanner,
                                onNavigateToTimer = onNavigateToTimer
                            )
                        },
                        enabled = canSend
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KikiOrbAvatar(size: Dp) {
    val kiki = LocalKikiColors.current
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(pulse),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(colors = listOf(kiki.lavender.copy(alpha = 0.35f), Color.Transparent)),
                radius = radius
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF6B8D8), Color(0xFFB39DFF), Color(0xFF9ACCF8)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = radius * 0.84f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(this.size.width * 0.34f, this.size.height * 0.30f),
                    radius = radius * 0.42f
                ),
                radius = radius * 0.84f
            )
            val eyeW = radius * 0.14f
            val eyeH = radius * 0.24f
            val eyeY = center.y - eyeH * 0.45f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - radius * 0.28f - eyeW / 2f, eyeY),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW, eyeW)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x + radius * 0.28f - eyeW / 2f, eyeY),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW, eyeW)
            )
        }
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
        if (message.isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp))
                    .background(Brush.linearGradient(listOf(kiki.blush, kiki.lavender)))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(text = message.text, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 22.dp),
                color = if (message.isError) kiki.blushSoft else kiki.creamCard,
                border = BorderStroke(1.dp, kiki.subtleBorder.copy(alpha = 0.7f)),
                shadowElevation = if (kiki.isDark) 0.dp else 2.dp,
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                    if (message.undoPayloadJson != null && !message.isUndone) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KikiTagChip("Done", kiki.sageSoft, kiki.sageOn)
                            TextButton(onClick = onUndo, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Undo", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else if (message.isUndone) {
                        Spacer(modifier = Modifier.height(4.dp))
                        KikiTagChip("Undone", kiki.lavenderSoft, kiki.lavenderOn)
                    }
                }
            }
        }
    }
}
