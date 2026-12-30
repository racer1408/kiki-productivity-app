package com.kiki.app.ui.planner

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.ScheduleSlotEntity
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiEmptyState
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.format.DateTimeFormatter

@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel,
    onAskKikiToOrganise: (dayOffset: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current
    var editingSlot by remember { mutableStateOf<ScheduleSlotEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily Planner", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onAskKikiToOrganise(state.selectedDayOffset) },
                    colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.slots.isEmpty()) "Organise" else "Regenerate")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.selectedDayOffset == 0,
                    onClick = { viewModel.selectDayOffset(0) },
                    label = { Text("Today") }
                )
                FilterChip(
                    selected = state.selectedDayOffset == 1,
                    onClick = { viewModel.selectDayOffset(1) },
                    label = { Text("Tomorrow") }
                )
            }
        }

        if (state.statusMessage != null) {
            item {
                KikiTagChip(
                    text = state.statusMessage!!,
                    backgroundColor = kiki.sageSoft,
                    contentColor = kiki.sageOn
                )
            }
        }

        if (state.slots.isEmpty()) {
            item {
                KikiEmptyState(
                    icon = Icons.Rounded.EventNote,
                    title = "No schedule yet",
                    subtitle = "Tap Organise to let Kiki AI build an editable schedule from your pending tasks and priorities.",
                    action = {
                        Button(
                            onClick = { onAskKikiToOrganise(state.selectedDayOffset) },
                            colors = ButtonDefaults.buttonColors(containerColor = kiki.blush)
                        ) {
                            Text("Organise with Kiki AI")
                        }
                    }
                )
            }
        } else {
            items(state.slots, key = { it.id }) { slot ->
                KikiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(74.dp)) {
                            Text(slot.startTime, style = MaterialTheme.typography.titleMedium, color = kiki.blush)
                            Text(
                                slot.endTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.title, style = MaterialTheme.typography.titleMedium)
                            if (slot.notes.isNotBlank()) {
                                Text(
                                    slot.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            KikiTagChip(slot.categoryName, kiki.lavenderSoft, kiki.lavenderOn)
                        }
                        IconButton(onClick = { editingSlot = slot }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit slot")
                        }
                        IconButton(onClick = { viewModel.deleteSlot(slot) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete slot")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = viewModel::acceptSchedule,
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.sage),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept & Save")
                    }
                    OutlinedButton(
                        onClick = viewModel::clearSchedule,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
    }

    val slotToEdit = editingSlot
    if (slotToEdit != null) {
        var title by remember(slotToEdit.id) { mutableStateOf(slotToEdit.title) }
        var start by remember(slotToEdit.id) { mutableStateOf(slotToEdit.startTime) }
        var end by remember(slotToEdit.id) { mutableStateOf(slotToEdit.endTime) }
        var notes by remember(slotToEdit.id) { mutableStateOf(slotToEdit.notes) }

        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text("Edit Time Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text("Start") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text("End") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSlot(
                        slotToEdit.copy(
                            title = title.trim().ifBlank { slotToEdit.title },
                            startTime = start.trim().ifBlank { slotToEdit.startTime },
                            endTime = end.trim().ifBlank { slotToEdit.endTime },
                            notes = notes.trim()
                        )
                    )
                    editingSlot = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSlot = null }) { Text("Cancel") } }
        )
    }
}
