package com.kiki.app.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.TaskCategory
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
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
    val viewFilter: TaskViewFilter = TaskViewFilter.TODAY,
    val searchQuery: String = "",
    val selectedCategory: TaskCategory? = null,
    val selectedPriority: TaskPriority? = null,
    val showCompleted: Boolean = true,
    val selectedTaskIds: Set<Long> = emptySet()
)

class TodoViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val viewFilter = MutableStateFlow(TaskViewFilter.TODAY)
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<TaskCategory?>(null)
    private val selectedPriority = MutableStateFlow<TaskPriority?>(null)
    private val showCompleted = MutableStateFlow(true)
    private val selectedTaskIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTasks(),
        viewFilter,
        searchQuery,
        selectedCategory,
        selectedPriority,
        showCompleted,
        selectedTaskIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTasks = values[0] as List<TaskEntity>
        val filter = values[1] as TaskViewFilter
        val query = values[2] as String
        val cat = values[3] as TaskCategory?
        val prio = values[4] as TaskPriority?
        val includeCompleted = values[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val selectedIds = values[6] as Set<Long>

        val todayEpoch = LocalDate.now().toEpochDay()
        val tomorrowEpoch = todayEpoch + 1
        val weekEndEpoch = todayEpoch + 6

        val filtered = allTasks.filter { task ->
            val matchesTime = when (filter) {
                TaskViewFilter.TODAY -> task.dueDateEpochDay <= todayEpoch
                TaskViewFilter.TOMORROW -> task.dueDateEpochDay == tomorrowEpoch
                TaskViewFilter.WEEK -> task.dueDateEpochDay in todayEpoch..weekEndEpoch
                TaskViewFilter.ALL -> true
            }
            val matchesQuery = query.isBlank() ||
                task.title.contains(query, ignoreCase = true) ||
                task.notes.contains(query, ignoreCase = true) ||
                task.category.label.contains(query, ignoreCase = true)
            val matchesCat = cat == null || task.category == cat
            val matchesPrio = prio == null || task.priority == prio
            val matchesCompleted = includeCompleted || !task.isCompleted

            matchesTime && matchesQuery && matchesCat && matchesPrio && matchesCompleted
        }

        TodoUiState(
            tasks = filtered,
            viewFilter = filter,
            searchQuery = query,
            selectedCategory = cat,
            selectedPriority = prio,
            showCompleted = includeCompleted,
            selectedTaskIds = selectedIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState()
    )

    fun setViewFilter(filter: TaskViewFilter) {
        viewFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategoryFilter(category: TaskCategory?) {
        selectedCategory.value = category
    }

    fun setPriorityFilter(priority: TaskPriority?) {
        selectedPriority.value = priority
    }

    fun toggleShowCompleted() {
        showCompleted.value = !showCompleted.value
    }

    fun toggleTaskSelection(taskId: Long) {
        val current = selectedTaskIds.value.toMutableSet()
        if (!current.add(taskId)) {
            current.remove(taskId)
        }
        selectedTaskIds.value = current
    }

    fun clearSelection() {
        selectedTaskIds.value = emptySet()
    }

    fun saveTask(
        existingId: Long?,
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        dueDateEpochDay: Long,
        reminderHour: Int?,
        reminderMinute: Int?,
        recurrence: RecurrenceType
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val existing = existingId?.let { repository.getTaskById(it) }
            val task = (existing ?: TaskEntity(
                title = title.trim(),
                dueDateEpochDay = dueDateEpochDay
            )).copy(
                title = title.trim(),
                notes = notes.trim(),
                category = category,
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                recurrence = recurrence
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
