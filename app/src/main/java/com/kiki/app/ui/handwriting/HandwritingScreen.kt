package com.kiki.app.ui.handwriting

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    var showMoreOptions by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.appendSpokenText(spoken)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Handwritten Notes", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Your to-do list & notes in real handwriting",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showMoreOptions = !showMoreOptions }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize style")
                }
            }
        }

        // Clean 1-row source selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
        }

        // Show custom text box only when Custom Text is chosen
        if (state.source == HandwritingSource.CUSTOM_TEXT) {
            item {
                OutlinedTextField(
                    value = state.customText,
                    onValueChange = viewModel::setCustomText,
                    label = { Text("Write or dictate your note") },
                    minLines = 3,
                    maxLines = 5,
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
                            Icon(Icons.Rounded.Mic, contentDescription = "Speak", tint = kiki.blush)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        // Show task picker only when Selected Tasks is chosen
        if (state.source == HandwritingSource.SELECTED_TASKS && state.allTasks.isNotEmpty()) {
            item {
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Select tasks (${state.selectedTaskIds.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        state.allTasks.take(10).forEach { task ->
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
        }

        // Live Handwritten Sheet Preview (Hero)
        item {
            val bmp = state.previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Handwritten notebook preview",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1240f / 1754f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, kiki.subtleBorder, RoundedCornerShape(18.dp))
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

        // Quick Font + Paper + Ink row
        item {
            KikiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HandwritingStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.style == style,
                                onClick = { viewModel.setStyle(style) },
                                label = { Text(style.label.substringBefore(" ")) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Paper swatches
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaperTemplate.entries.forEach { paper ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(paper.toPaperColor())
                                        .border(
                                            width = if (state.paper == paper) 2.5.dp else 1.dp,
                                            color = if (state.paper == paper) kiki.blush else kiki.subtleBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.setPaper(paper) }
                                )
                            }
                        }

                        // Ink swatches
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InkColor.entries.forEach { ink ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(ink.toComposeColor())
                                        .border(
                                            width = if (state.ink == ink) 2.5.dp else 1.dp,
                                            color = if (state.ink == ink) kiki.blush else kiki.subtleBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.setInk(ink) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showMoreOptions) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.customHeading,
                                onValueChange = viewModel::setHeading,
                                label = { Text("Notebook Heading") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CheckboxStyle.entries.forEach { box ->
                                    FilterChip(
                                        selected = state.checkboxStyle == box,
                                        onClick = { viewModel.setCheckboxStyle(box) },
                                        label = { Text(box.label) }
                                    )
                                }
                            }
                            Text("Size: ${state.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                            Slider(value = state.fontSizeSp, onValueChange = viewModel::setFontSize, valueRange = 14f..28f)
                            Text("Spacing: ${String.format("%.1f", state.lineSpacing)}x", style = MaterialTheme.typography.labelMedium)
                            Slider(value = state.lineSpacing, onValueChange = viewModel::setLineSpacing, valueRange = 1.2f..2.0f)
                        }
                    }
                }
            }
        }

        // Export & Share
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.exportPdf() },
                    enabled = !state.isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = kiki.blush),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }

                Button(
                    onClick = { viewModel.exportPng() },
                    enabled = !state.isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PNG")
                }

                OutlinedButton(
                    onClick = {
                        val existing = state.lastExport
                        if (existing != null) {
                            context.startActivity(
                                Intent.createChooser(HandwritingRenderer.buildShareIntent(existing), "Share")
                            )
                        } else {
                            viewModel.exportPdf { exported ->
                                context.startActivity(
                                    Intent.createChooser(HandwritingRenderer.buildShareIntent(exported), "Share")
                                )
                            }
                        }
                    },
                    enabled = !state.isExporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share")
                }
            }
            if (state.statusMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                KikiTagChip(
                    text = state.statusMessage!!,
                    backgroundColor = kiki.sageSoft,
                    contentColor = kiki.sageOn
                )
            }
        }
    }
}
