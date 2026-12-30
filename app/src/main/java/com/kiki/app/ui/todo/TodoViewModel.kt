package com.kiki.app.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.CategoryEntity
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.SubtaskEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.model.TaskSortOrder
import com.kiki.app.data.model.TaskViewFilter
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodoUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val subtasksByTask: Map<Long, List<SubtaskEntity>> = emptyMap(),
    val categories: List<CategoryEntity> = emptyList(),
    val viewFilter: TaskViewFilter = TaskViewFilter.TODAY,
    val sortOrder: TaskSortOrder = TaskSortOrder.MANUAL,
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val selectedPriority: TaskPriority? = null,
    val bulkSelectedIds: Set<Long> = emptySet()
)

class TodoViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val viewFilter = MutableStateFlow(TaskViewFilter.TODAY)
    private val sortOrder = MutableStateFlow(TaskSortOrder.MANUAL)
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val selectedPriority = MutableStateFlow<TaskPriority?>(null)
    private val bulkSelectedIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTasks(),
        repository.observeSubtasks(),
        repository.observeCategories(),
        viewFilter,
        sortOrder,
        searchQuery,
        selectedCategory,
        selectedPriority,
        bulkSelectedIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTasks = values[0] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val allSubtasks = values[1] as List<SubtaskEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = values[2] as List<CategoryEntity>
        val filter = values[3] as TaskViewFilter
        val sort = values[4] as TaskSortOrder
        val query = values[5] as String
        val cat = values[6] as String?
        val prio = values[7] as TaskPriority?
        @Suppress("UNCHECKED_CAST")
        val bulkIds = values[8] as Set<Long>

        val todayEpoch = LocalDate.now().toEpochDay()

        val filtered = allTasks.filter { task ->
            val matchesView = when (filter) {
                TaskViewFilter.TODAY -> !task.isCompleted && task.dueDateEpochDay == todayEpoch
                TaskViewFilter.UPCOMING -> !task.isCompleted && task.dueDateEpochDay > todayEpoch
                TaskViewFilter.ALL -> true
                TaskViewFilter.COMPLETED -> task.isCompleted
                TaskViewFilter.OVERDUE -> !task.isCompleted && task.dueDateEpochDay < todayEpoch
            }
            val matchesQuery = query.isBlank() ||
                task.title.contains(query, ignoreCase = true) ||
                task.description.contains(query, ignoreCase = true) ||
                task.categoryName.contains(query, ignoreCase = true)
            val matchesCat = cat == null || task.categoryName.equals(cat, ignoreCase = true)
            val matchesPrio = prio == null || task.priority == prio

            matchesView && matchesQuery && matchesCat && matchesPrio
        }

        val sorted = when (sort) {
            TaskSortOrder.MANUAL -> filtered.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }.thenBy { it.sortOrder }.thenByDescending { it.id }
            )
            TaskSortOrder.PRIORITY -> filtered.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }.thenBy { it.priority.sortOrder }.thenBy { it.dueDateEpochDay }
            )
            TaskSortOrder.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskEntity> { it.isCompleted }.thenBy { it.dueDateEpochDay }.thenBy { it.priority.sortOrder }
            )
        }

        TodoUiState(
            tasks = sorted,
            subtasksByTask = allSubtasks.groupBy { it.taskId },
            categories = categories,
            viewFilter = filter,
            sortOrder = sort,
            searchQuery = query,
            selectedCategory = cat,
            selectedPriority = prio,
            bulkSelectedIds = bulkIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState()
    )

    fun setViewFilter(filter: TaskViewFilter) {
        viewFilter.value = filter
    }

    fun setSortOrder(order: TaskSortOrder) {
        sortOrder.value = order
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        selectedCategory.value = category
    }

    fun setPriorityFilter(priority: TaskPriority?) {
        selectedPriority.value = priority
    }

    fun toggleBulkSelect(taskId: Long) {
        val next = bulkSelectedIds.value.toMutableSet()
        if (!next.add(taskId)) next.remove(taskId)
        bulkSelectedIds.value = next
    }

    fun clearBulkSelection() {
        bulkSelectedIds.value = emptySet()
    }

    fun bulkCompleteSelected() {
        val ids = bulkSelectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { id ->
                val task = repository.getTaskById(id)
                if (task != null && !task.isCompleted) {
                    repository.toggleTaskCompletion(task)
                    reminderScheduler.cancelTaskReminder(id)
                }
            }
            bulkSelectedIds.value = emptySet()
        }
    }

    fun bulkDeleteSelected() {
        val ids = bulkSelectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { reminderScheduler.cancelTaskReminder(it) }
            repository.deleteTasksByIds(ids)
            bulkSelectedIds.value = emptySet()
        }
    }

    fun addCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(name.trim(), uiState.value.categories.size % 4)
        }
    }

    fun saveTask(
        existingId: Long?,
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
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val existing = existingId?.let { repository.getTaskById(it) }
            val nextSort = existing?.sortOrder ?: (uiState.value.tasks.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0)
            val task = (existing ?: TaskEntity(
                title = title.trim(),
                dueDateEpochDay = dueDateEpochDay
            )).copy(
                title = title.trim(),
                description = description.trim(),
                categoryName = categoryName.ifBlank { "Personal" },
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                recurrence = recurrence,
                isRoutine = isRoutine,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 360),
                sortOrder = nextSort
            )
            val savedId = repository.upsertTask(task)
            val savedTask = task.copy(id = if (task.id == 0L) savedId else task.id)
            val settings = settingsDataStore.settingsFlow.first()
            reminderScheduler.scheduleTaskReminder(
                task = savedTask,
                leadMinutes = settings.reminderLeadMinutes,
                notificationsEnabled = settings.notificationsEnabled
            )
        }
    }

    fun toggleComplete(task: TaskEntity) {
        viewModelScope.launch {
            val updated = repository.toggleTaskCompletion(task)
            if (updated.isCompleted) {
                reminderScheduler.cancelTaskReminder(updated.id)
            } else {
                val settings = settingsDataStore.settingsFlow.first()
                reminderScheduler.scheduleTaskReminder(
                    task = updated,
                    leadMinutes = settings.reminderLeadMinutes,
                    notificationsEnabled = settings.notificationsEnabled
                )
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            reminderScheduler.cancelTaskReminder(task.id)
            repository.deleteTask(task)
        }
    }

    fun moveTask(task: TaskEntity, direction: Int) {
        val list = uiState.value.tasks.filter { !it.isCompleted }.toMutableList()
        val index = list.indexOfFirst { it.id == task.id }
        val targetIndex = index + direction
        if (index < 0 || targetIndex !in list.indices) return
        val swapped = list[targetIndex]
        list[targetIndex] = task
        list[index] = swapped
        viewModelScope.launch {
            val updated = list.mapIndexed { idx, item -> item.copy(sortOrder = idx) }
            repository.updateTasks(updated)
        }
    }

    fun addSubtask(taskId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addSubtask(taskId, title)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            repository.toggleSubtask(subtask)
        }
    }

    fun deleteSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            repository.deleteSubtask(subtask)
        }
    }

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore,
        private val reminderScheduler: ReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TodoViewModel(repository, settingsDataStore, reminderScheduler) as T
        }
    }
}
