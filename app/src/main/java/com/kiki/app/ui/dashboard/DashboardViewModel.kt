package com.kiki.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class DashboardUiState(
    val userName: String = "Friend",
    val greeting: String = "Good morning",
    val todayFormatted: String = "",
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0,
    val tasksRemainingCount: Int = 0,
    val overdueCount: Int = 0,
    val todayFocusMinutes: Int = 0,
    val todayPriorities: List<TaskEntity> = emptyList(),
    val upcomingDeadlines: List<TaskEntity> = emptyList(),
    val showProductivitySummary: Boolean = true
) {
    val progressFraction: Float
        get() = if (todayTotalCount == 0) 0f else todayCompletedCount.toFloat() / todayTotalCount.toFloat()
}

class DashboardViewModel(
    private val repository: KikiRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeTasks(),
        repository.observeSessions(),
        settingsDataStore.settingsFlow
    ) { tasks, sessions, settings ->
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val hour = LocalTime.now().hour
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }

        val todayTasks = tasks.filter { it.dueDateEpochDay == todayEpoch }
        val todayDone = todayTasks.count { it.isCompleted }
        val remainingToday = todayTasks.count { !it.isCompleted }
        val overdue = tasks.count { !it.isCompleted && it.dueDateEpochDay < todayEpoch }

        val priorities = tasks
            .filter { !it.isCompleted && it.dueDateEpochDay <= todayEpoch }
            .sortedWith(compareBy<TaskEntity> { it.priority.sortOrder }.thenBy { it.dueDateEpochDay })
            .take(4)

        val upcoming = tasks
            .filter { !it.isCompleted && it.dueDateEpochDay in (todayEpoch + 1)..(todayEpoch + 7) }
            .sortedBy { it.dueDateEpochDay }
            .take(4)

        val todayFocusMinutes = sessions
            .filter { it.dateEpochDay == todayEpoch }
            .sumOf { it.durationSeconds } / 60

        DashboardUiState(
            userName = settings.userName,
            greeting = greeting,
            todayFormatted = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
            todayCompletedCount = todayDone,
            todayTotalCount = todayTasks.size,
            tasksRemainingCount = remainingToday,
            overdueCount = overdue,
            todayFocusMinutes = todayFocusMinutes,
            todayPriorities = priorities,
            upcomingDeadlines = upcoming,
            showProductivitySummary = settings.showProductivitySummaryOnHome
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            todayFormatted = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
        )
    )

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    fun quickAddTask(title: String, priority: TaskPriority = TaskPriority.MEDIUM) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.upsertTask(
                TaskEntity(
                    title = title.trim(),
                    priority = priority,
                    dueDateEpochDay = LocalDate.now().toEpochDay()
                )
            )
        }
    }

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, settingsDataStore) as T
        }
    }
}
