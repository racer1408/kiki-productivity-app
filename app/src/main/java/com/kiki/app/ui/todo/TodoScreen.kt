package com.kiki.app.ui.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.SubtaskEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.model.TaskSortOrder
import com.kiki.app.data.model.TaskViewFilter
import com.kiki.app.ui.components.KikiCard
import com.kiki.app.ui.components.KikiEmptyState
import com.kiki.app.ui.components.KikiTagChip
import com.kiki.app.ui.components.categoryChipColors
import com.kiki.app.ui.components.priorityColors
import com.kiki.app.ui.theme.LocalKikiColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    onStartFocusForTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kiki = LocalKikiColors.current

    var quickTaskText by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var bulkMode by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }

    fun submitQuickTask() {
        val title = quickTaskText.trim()
        if (title.isNotEmpty()) {
            val targetDay = when (state.viewFilter) {
                TaskViewFilter.UPCOMING -> LocalDate.now().plusDays(1).toEpochDay()
                else -> LocalDate.now().toEpochDay()
            }
            viewModel.saveTask(
                existingId = null,
                title = title,
                description = "",
                categoryName = state.selectedCategory ?: "Personal",
                priority = state.selectedPriority ?: TaskPriority.MEDIUM,
                dueDateEpochDay = targetDay,
                reminderHour = null,
                reminderMinute = null,
                recurrence = RecurrenceType.NONE,
                isRoutine = false,
                estimatedMinutes = 30
            )
            quickTaskText = ""
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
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
                Icon(Icons.Rounded.Add, contentDescription = "New detailed task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Header + Filter/Sort/Bulk Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tasks", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${state.tasks.count { !it.isCompleted }} active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        bulkMode = !bulkMode
                        if (!bulkMode) viewModel.clearBulkSelection()
                    }) {
                        Icon(
                            Icons.Rounded.DoneAll,
                            contentDescription = "Bulk select",
                            tint = if (bulkMode) kiki.blush else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            Icons.Rounded.FilterList,
                            contentDescription = "Search & Filter",
                            tint = if (showFilters) kiki.lavender else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = "Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        TaskSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.label) },
                                onClick = {
                                    viewModel.setSortOrder(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Bulk Action Bar
            AnimatedVisibility(visible = bulkMode && state.bulkSelectedIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = viewModel::bulkCompleteSelected,
                        colors = ButtonDefaults.buttonColors(containerColor = kiki.sage),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Complete (${state.bulkSelectedIds.size})")
                    }
                    OutlinedButton(
                        onClick = viewModel::bulkDeleteSelected,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete (${state.bulkSelectedIds.size})")
                    }
                }
            }

            // Collapsible Search + Category/Priority Filters
            AnimatedVisibility(visible = showFilters) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text("Search tasks…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.categories.forEach { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat.name,
                                onClick = {
                                    viewModel.setCategoryFilter(
                                        if (state.selectedCategory == cat.name) null else cat.name
                                    )
                                },
                                label = { Text(cat.name) }
                            )
                        }
                        TaskPriority.entries.forEach { prio ->
                            FilterChip(
                                selected = state.selectedPriority == prio,
                                onClick = {
                                    viewModel.setPriorityFilter(
                                        if (state.selectedPriority == prio) null else prio
                                    )
                                },
                                label = { Text(prio.label) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Add Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickTaskText,
                    onValueChange = { quickTaskText = it },
                    placeholder = { Text("Add a task in seconds…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickTask() }),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp)
                )
                IconButton(
                    onClick = { submitQuickTask() },
                    enabled = quickTaskText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .background(kiki.blush, CircleShape)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Quick add", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Views: Today, Upcoming, All, Completed, Overdue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskViewFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.viewFilter == filter,
                        onClick = { viewModel.setViewFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.tasks.isEmpty()) {
                KikiEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No tasks in ${state.viewFilter.label}",
                    subtitle = "Type above to add a task or ask Kiki AI to organise your day."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.tasks, key = { it.id }) { task ->
                        val subtasks = state.subtasksByTask[task.id].orEmpty()
                        TaskCard(
                            task = task,
                            subtasks = subtasks,
                            bulkMode = bulkMode,
                            isBulkSelected = task.id in state.bulkSelectedIds,
                            allowManualReorder = state.sortOrder == TaskSortOrder.MANUAL && !task.isCompleted,
                            onToggleComplete = { viewModel.toggleComplete(task) },
                            onToggleBulk = { viewModel.toggleBulkSelect(task.id) },
                            onToggleSubtask = viewModel::toggleSubtask,
                            onStartFocus = { onStartFocusForTask(task) },
                            onMoveUp = { viewModel.moveTask(task, -1) },
                            onMoveDown = { viewModel.moveTask(task, 1) },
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
        val currentSubtasks = editingTask?.let { state.subtasksByTask[it.id].orEmpty() }.orEmpty()
        TaskEditorDialog(
            initialTask = editingTask,
            subtasks = currentSubtasks,
            categories = state.categories.map { it.name },
            onAddCategory = viewModel::addCategory,
            onAddSubtask = { title ->
                editingTask?.let { viewModel.addSubtask(it.id, title) }
            },
            onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, cat, prio, dueEpochDay, remH, remM, recurrence, isRoutine, estMins ->
                viewModel.saveTask(
                    existingId = editingTask?.id,
                    title = title,
                    description = desc,
                    categoryName = cat,
                    priority = prio,
                    dueDateEpochDay = dueEpochDay,
                    reminderHour = remH,
                    reminderMinute = remM,
                    recurrence = recurrence,
                    isRoutine = isRoutine,
                    estimatedMinutes = estMins
                )
                showTaskDialog = false
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    bulkMode: Boolean,
    isBulkSelected: Boolean,
    allowManualReorder: Boolean,
    onToggleComplete: () -> Unit,
    onToggleBulk: () -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onStartFocus: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val kiki = LocalKikiColors.current
    val (catBg, catFg) = categoryChipColors(task.categoryName)
    val (prioBg, prioFg) = priorityColors(task.priority)
    val today = LocalDate.now()
    val due = LocalDate.ofEpochDay(task.dueDateEpochDay)
    val dateText = when (due) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> due.format(DateTimeFormatter.ofPattern("MMM d"))
    }

    KikiCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.isCompleted) 0.68f else 1f),
        borderColor = if (isBulkSelected) kiki.blush else kiki.subtleBorder,
        onClick = if (bulkMode) onToggleBulk else onEdit
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (bulkMode) {
                    Checkbox(checked = isBulkSelected, onCheckedChange = { onToggleBulk() })
                } else {
                    IconButton(onClick = onToggleComplete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Complete",
                            tint = if (task.isCompleted) kiki.sage else kiki.blush,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KikiTagChip(task.categoryName, catBg, catFg)
                        KikiTagChip(task.priority.label, prioBg, prioFg)
                        KikiTagChip(dateText, kiki.babyBlueSoft, kiki.babyBlueOn)
                        if (task.recurrence != RecurrenceType.NONE) {
                            KikiTagChip(task.recurrence.label, kiki.sageSoft, kiki.sageOn)
                        }
                        if (task.streakCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = kiki.blush,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${task.streakCount}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = kiki.blush
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!task.isCompleted) {
                        IconButton(onClick = onStartFocus, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Start focus on task",
                                tint = kiki.lavender,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (allowManualReorder) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val doneCount = subtasks.count { it.isCompleted }
                LinearProgressIndicator(
                    progress = { doneCount.toFloat() / subtasks.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = kiki.sage,
                    trackColor = kiki.sageSoft
                )
                Spacer(modifier = Modifier.height(4.dp))
                subtasks.take(3).forEach { sub ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 28.dp, top = 2.dp)
                    ) {
                        IconButton(onClick = { onToggleSubtask(sub) }, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = if (sub.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (sub.isCompleted) kiki.sage else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    initialTask: TaskEntity?,
    subtasks: List<SubtaskEntity>,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        categoryName: String,
        priority: TaskPriority,
        dueDateEpochDay: Long,
        reminderHour: Int?,
        reminderMinute: Int?,
        recurrence: RecurrenceType,
        isRoutine: Boolean,
        estimatedMinutes: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var categoryName by remember { mutableStateOf(initialTask?.categoryName ?: categories.firstOrNull() ?: "Personal") }
    var priority by remember { mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM) }
    var dueDateEpochDay by remember { mutableStateOf(initialTask?.dueDateEpochDay ?: LocalDate.now().toEpochDay()) }
    var hasReminder by remember { mutableStateOf(initialTask?.reminderHour != null) }
    var reminderHour by remember { mutableStateOf(initialTask?.reminderHour ?: 9) }
    var reminderMinute by remember { mutableStateOf(initialTask?.reminderMinute ?: 0) }
    var recurrence by remember { mutableStateOf(initialTask?.recurrence ?: RecurrenceType.NONE) }
    var isRoutine by remember { mutableStateOf(initialTask?.isRoutine ?: false) }
    var estimatedMinutes by remember { mutableStateOf((initialTask?.estimatedMinutes ?: 30).toString()) }

    var newCategoryInput by remember { mutableStateOf("") }
    var newSubtaskInput by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "New Task" else "Edit Task") },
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
                        { Text("Please enter a title") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryName == cat,
                            onClick = { categoryName = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryInput,
                        onValueChange = { newCategoryInput = it },
                        placeholder = { Text("New category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newCategoryInput.isNotBlank()) {
                                onAddCategory(newCategoryInput)
                                categoryName = newCategoryInput.trim()
                                newCategoryInput = ""
                            }
                        }
                    ) { Text("Add") }
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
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

                OutlinedTextField(
                    value = estimatedMinutes,
                    onValueChange = { estimatedMinutes = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Estimated minutes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isRoutine, onCheckedChange = { isRoutine = it })
                    Text("Daily routine (track streak)")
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

                if (initialTask != null) {
                    Text("Subtasks", style = MaterialTheme.typography.labelLarge)
                    subtasks.forEach { sub ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = sub.isCompleted, onCheckedChange = { onToggleSubtask(sub) })
                            Text(sub.title, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteSubtask(sub) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskInput,
                            onValueChange = { newSubtaskInput = it },
                            placeholder = { Text("Add subtask…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (newSubtaskInput.isNotBlank()) {
                                    onAddSubtask(newSubtaskInput)
                                    newSubtaskInput = ""
                                }
                            }
                        ) { Text("Add") }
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
                            description,
                            categoryName,
                            priority,
                            dueDateEpochDay,
                            if (hasReminder) reminderHour else null,
                            if (hasReminder) reminderMinute else null,
                            recurrence,
                            isRoutine,
                            estimatedMinutes.toIntOrNull() ?: 30
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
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
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } }
        )
    }
}
