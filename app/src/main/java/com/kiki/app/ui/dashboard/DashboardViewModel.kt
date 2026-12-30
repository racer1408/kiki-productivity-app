package com.kiki.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class DailyHistoryPoint(
    val date: LocalDate,
    val label: String,
    val completedTasks: Int,
    val focusMinutes: Int
)

data class DashboardUiState(
    val userName: String = "Kiki Friend",
    val greeting: String = "Good morning",
    val todayFormatted: String = "",
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0,
    val todayFocusMinutes: Int = 0,
    val pendingTasks: List<TaskEntity> = emptyList(),
    val upcomingReminders: List<TaskEntity> = emptyList(),
    val weeklyHistory: List<DailyHistoryPoint> = emptyList()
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
            else -> "Sweet dreams"
        }

        val todayTasks = tasks.filter { it.dueDateEpochDay == todayEpoch }
        val todayDone = todayTasks.count { it.isCompleted }
        val pending = tasks.filter { !it.isCompleted && it.dueDateEpochDay <= todayEpoch + 1 }.take(5)
        val reminders = tasks.filter {
            !it.isCompleted && it.reminderHour != null && it.reminderMinute != null && it.dueDateEpochDay >= todayEpoch
        }.sortedWith(compareBy({ it.dueDateEpochDay }, { it.reminderHour }, { it.reminderMinute })).take(4)

        val todayFocusMinutes = sessions
            .filter { it.dateEpochDay == todayEpoch }
            .sumOf { it.durationSeconds } / 60

        val dayFormatter = DateTimeFormatter.ofPattern("EEE")
        val history = (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val dEpoch = d.toEpochDay()
            val completedOnDay = tasks.count { task ->
                task.isCompleted && task.dueDateEpochDay == dEpoch
            }
            val minsOnDay = sessions.filter { it.dateEpochDay == dEpoch }.sumOf { it.durationSeconds } / 60
            DailyHistoryPoint(
                date = d,
                label = d.format(dayFormatter),
                completedTasks = completedOnDay,
                focusMinutes = minsOnDay
            )
        }

        DashboardUiState(
            userName = settings.userName,
            greeting = greeting,
            todayFormatted = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
            todayCompletedCount = todayDone,
            todayTotalCount = todayTasks.size,
            todayFocusMinutes = todayFocusMinutes,
            pendingTasks = pending,
            upcomingReminders = reminders,
            weeklyHistory = history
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
