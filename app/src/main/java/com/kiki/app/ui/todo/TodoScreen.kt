package com.kiki.app.ui.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.TaskCategory
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.model.TaskViewFilter
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiEmptyState
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.components.categoryColors
import com.kiki.app.ui.components.priorityColors
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    onOpenHandwritingWithSelection: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showTaskDialog = true
                },
                containerColor = kiki.blush,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "My To-Do List",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${state.tasks.count { !it.isCompleted }} pending · ${state.tasks.count { it.isCompleted }} done",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.selectedTaskIds.isNotEmpty()) {
                    Button(
                        onClick = {
                            onOpenHandwritingWithSelection(state.selectedTaskIds)
                            viewModel.clearSelection()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.lavender),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Handwrite (${state.selectedTaskIds.size})")
                    }
                } else {
                    OutlinedButton(
                        onClick = { onOpenHandwritingWithSelection(emptySet()) },
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Planner")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // View filter segmented row
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TaskViewFilter.entries.forEachIndexed { index, filter ->
                    SegmentedButton(
                        selected = state.viewFilter == filter,
                        onClick = { viewModel.setViewFilter(filter) },
                        shape = SegmentedButtonDefaults.itemShape(index, TaskViewFilter.entries.size)
                    ) {
                        Text(filter.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search tasks, subjects, notes…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category & status filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.showCompleted,
                    onClick = viewModel::toggleShowCompleted,
                    label = { Text(if (state.showCompleted) "Showing Done" else "Hide Done") }
                )
                TaskCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = {
                            viewModel.setCategoryFilter(
                                if (state.selectedCategory == category) null else category
                            )
                        },
                        label = { Text(category.label) }
                    )
                }
                TaskPriority.entries.forEach { priority ->
                    FilterChip(
                        selected = state.selectedPriority == priority,
                        onClick = {
                            viewModel.setPriorityFilter(
                                if (state.selectedPriority == priority) null else priority
                            )
                        },
                        label = { Text("${priority.label} Priority") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.tasks.isEmpty()) {
                KikiEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No tasks in this view",
                    subtitle = "Tap + to add a task, or ask Kiki AI to build your daily study plan.",
                    action = {
                        Button(
                            onClick = {
                                editingTask = null
                                showTaskDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = kiki.blush)
                        ) {
                            Text("Create First Task")
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.tasks, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            isSelectedForHandwriting = task.id in state.selectedTaskIds,
                            onToggleComplete = { viewModel.toggleComplete(task) },
                            onToggleSelect = { viewModel.toggleTaskSelection(task.id) },
                            onEdit = {
                                editingTask = task
                                showTaskDialog = true
                            },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initialTask = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, category, priority, dueEpochDay, remH, remM, recurrence ->
                viewModel.saveTask(
                    existingId = editingTask?.id,
                    title = title,
                    notes = notes,
                    category = category,
                    priority = priority,
                    dueDateEpochDay = dueEpochDay,
                    reminderHour = remH,
                    reminderMinute = remM,
                    recurrence = recurrence
                )
                showTaskDialog = false
            }
        )
    }
}

@Composable
private fun TaskRowCard(
    task: TaskEntity,
    isSelectedForHandwriting: Boolean,
    onToggleComplete: () -> Unit,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val kiki = LocalKikiColors.current
    val (catBg, catFg) = categoryColors(task.category)
    val (prioBg, prioFg) = priorityColors(task.priority)
    val dateText = remember(task.dueDateEpochDay) {
        val date = LocalDate.ofEpochDay(task.dueDateEpochDay)
        val today = LocalDate.now()
        when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("MMM d"))
        }
    }

    KikiCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.isCompleted) 0.72f else 1f),
        borderColor = if (isSelectedForHandwriting) kiki.lavender else kiki.subtleBorder,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Toggle complete",
                    tint = if (task.isCompleted) kiki.sage else kiki.blush,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (task.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    KikiTagChip(task.category.label, catBg, catFg)
                    KikiTagChip(task.priority.label, prioBg, prioFg)
                    KikiTagChip(dateText, kiki.babyBlueSoft, kiki.babyBlueOn)
                    if (task.reminderHour != null && task.reminderMinute != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(kiki.lavenderSoft, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = kiki.lavenderOn,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format("%02d:%02d", task.reminderHour, task.reminderMinute),
                                style = MaterialTheme.typography.labelSmall,
                                color = kiki.lavenderOn
                            )
                        }
                    }
                    if (task.recurrence != RecurrenceType.NONE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(kiki.sageSoft, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = kiki.sageOn,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = task.recurrence.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = kiki.sageOn
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Checkbox(
                    checked = isSelectedForHandwriting,
                    onCheckedChange = { onToggleSelect() }
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    initialTask: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        dueDateEpochDay: Long,
        reminderHour: Int?,
        reminderMinute: Int?,
        recurrence: RecurrenceType
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var category by remember { mutableStateOf(initialTask?.category ?: TaskCategory.STUDY) }
    var priority by remember { mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM) }
    var dueDateEpochDay by remember {
        mutableStateOf(initialTask?.dueDateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var hasReminder by remember { mutableStateOf(initialTask?.reminderHour != null) }
    var reminderHour by remember { mutableStateOf(initialTask?.reminderHour ?: 9) }
    var reminderMinute by remember { mutableStateOf(initialTask?.reminderMinute ?: 0) }
    var recurrence by remember { mutableStateOf(initialTask?.recurrence ?: RecurrenceType.NONE) }
    var titleError by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialTask == null) "New Task" else "Edit Task")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Task title") },
                    isError = titleError,
                    supportingText = if (titleError) {
                        { Text("Please enter a task title") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Details") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { prio ->
                        FilterChip(
                            selected = priority == prio,
                            onClick = { priority = prio },
                            label = { Text(prio.label) }
                        )
                    }
                }

                Text("Due Date", style = MaterialTheme.typography.labelLarge)
                val today = LocalDate.now()
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = dueDateEpochDay == today.toEpochDay(),
                        onClick = { dueDateEpochDay = today.toEpochDay() },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = dueDateEpochDay == today.plusDays(1).toEpochDay(),
                        onClick = { dueDateEpochDay = today.plusDays(1).toEpochDay() },
                        label = { Text("Tomorrow") }
                    )
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text(LocalDate.ofEpochDay(dueDateEpochDay).format(DateTimeFormatter.ofPattern("MMM d")))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasReminder, onCheckedChange = { hasReminder = it })
                        Text("Reminder")
                    }
                    AnimatedVisibility(visible = hasReminder) {
                        OutlinedButton(onClick = { showTimePicker = true }) {
                            Text(String.format("%02d:%02d", reminderHour, reminderMinute))
                        }
                    }
                }

                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecurrenceType.entries.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(rec.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
                    } else {
                        onSave(
                            title,
                            notes,
                            category,
                            priority,
                            dueDateEpochDay,
                            if (hasReminder) reminderHour else null,
                            if (hasReminder) reminderMinute else null,
                            recurrence
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(dueDateEpochDay)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        dueDateEpochDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderHour = timeState.hour
                    reminderMinute = timeState.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}
