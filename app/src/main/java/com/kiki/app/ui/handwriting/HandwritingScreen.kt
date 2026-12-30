package com.kiki.app.ui.handwriting

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.CheckboxStyle
import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.toComposeColor
import com.kiki.app.data.model.toPaperColor
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.util.Locale

@Composable
fun HandwritingScreen(
    viewModel: HandwritingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val kiki = LocalKikiColors.current
    var speechError by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.appendSpokenText(spoken)
                speechError = null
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
            Text("My Handwritten Planner", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Convert your saved tasks or dictated notes into realistic notebook pages",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Source selector
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Source", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HandwritingSource.entries.forEach { src ->
                            FilterChip(
                                selected = state.source == src,
                                onClick = { viewModel.setSource(src) },
                                label = { Text(src.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.customHeading,
                        onValueChange = viewModel::setHeading,
                        label = { Text("Page Heading") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (state.source == HandwritingSource.SELECTED_TASKS) {
                        Text(
                            text = "Tap tasks below to include (${state.selectedTaskIds.size} selected):",
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (state.allTasks.isEmpty()) {
                            Text(
                                text = "No tasks saved yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.allTasks.take(12).forEach { task ->
                                    val selected = task.id in state.selectedTaskIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { viewModel.toggleTaskId(task.id) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (selected) kiki.lavender else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(task.title, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    // Custom text & Speech-to-text
                    OutlinedTextField(
                        value = state.customText,
                        onValueChange = viewModel::setCustomText,
                        label = {
                            Text(
                                if (state.source == HandwritingSource.CUSTOM_TEXT) "Write or dictate your note"
                                else "Extra handwritten note (optional)"
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your handwritten note…")
                                    }
                                    runCatching { speechLauncher.launch(intent) }
                                        .onFailure {
                                            speechError = "Speech recognition service is not available on this device."
                                        }
                                }
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Dictate text", tint = kiki.blush)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (speechError != null) {
                        Text(
                            text = speechError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Live Preview
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Notebook Preview", style = MaterialTheme.typography.titleMedium)
                        if (state.source != HandwritingSource.CUSTOM_TEXT) {
                            KikiTagChip(
                                text = "${state.filteredTasks.size} tasks",
                                backgroundColor = kiki.lavenderSoft,
                                contentColor = kiki.lavenderOn
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val bmp = state.previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Handwritten page preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1240f / 1754f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, kiki.subtleBorder, RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }

        // Style & Paper Controls
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Handwriting Font", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HandwritingStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.style == style,
                                onClick = { viewModel.setStyle(style) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    Text("Paper Template", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperTemplate.entries.forEach { paper ->
                            FilterChip(
                                selected = state.paper == paper,
                                onClick = { viewModel.setPaper(paper) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(paper.toPaperColor(), CircleShape)
                                            .border(1.dp, kiki.subtleBorder, CircleShape)
                                    )
                                },
                                label = { Text(paper.label) }
                            )
                        }
                    }

                    Text("Ink Color", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InkColor.entries.forEach { ink ->
                            val selected = state.ink == ink
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ink.toComposeColor())
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) kiki.blush else kiki.subtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.setInk(ink) }
                            )
                        }
                    }

                    Text("Checkbox Style", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheckboxStyle.entries.forEach { box ->
                            FilterChip(
                                selected = state.checkboxStyle == box,
                                onClick = { viewModel.setCheckboxStyle(box) },
                                label = { Text("${box.uncheckedSymbol} ${box.label}") }
                            )
                        }
                    }

                    Text("Font Size: ${state.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.fontSizeSp,
                        onValueChange = viewModel::setFontSize,
                        valueRange = 14f..30f
                    )

                    Text("Line Spacing: ${String.format("%.2f", state.lineSpacing)}x", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.lineSpacing,
                        onValueChange = viewModel::setLineSpacing,
                        valueRange = 1.15f..2.1f
                    )

                    Text("Margins: ${state.marginDp.toInt()}dp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.marginDp,
                        onValueChange = viewModel::setMargin,
                        valueRange = 16f..56f
                    )
                }
            }
        }

        // Export & Share
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.exportPdf() },
                        enabled = !state.isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.blush),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF")
                    }

                    Button(
                        onClick = { viewModel.exportPng() },
                        enabled = !state.isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PNG")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val existing = state.lastExport
                        if (existing != null) {
                            val shareIntent = HandwritingRenderer.buildShareIntent(existing)
                            context.startActivity(Intent.createChooser(shareIntent, "Share Handwritten Planner"))
                        } else {
                            viewModel.exportPdf { exported ->
                                val shareIntent = HandwritingRenderer.buildShareIntent(exported)
                                context.startActivity(Intent.createChooser(shareIntent, "Share Handwritten Planner"))
                            }
                        }
                    },
                    enabled = !state.isExporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Handwritten Note")
                }

                if (state.statusMessage != null) {
                    KikiTagChip(
                        text = state.statusMessage!!,
                        backgroundColor = kiki.sageSoft,
                        contentColor = kiki.sageOn
                    )
                }
            }
        }
    }
}
