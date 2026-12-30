package com.kiki.app.ui.analytics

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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DailyActivityBar(
    val date: LocalDate,
    val label: String,
    val completedTasks: Int,
    val focusMinutes: Int
)

data class AnalyticsUiState(
    val tasksCompletedToday: Int = 0,
    val weeklyCompletionRatePercent: Int = 0,
    val weeklyFocusMinutes: Int = 0,
    val dailyBars: List<DailyActivityBar> = emptyList(),
    val recentCompletedTasks: List<TaskEntity> = emptyList(),
    val recentFocusSessions: List<FocusSessionEntity> = emptyList()
)

class AnalyticsViewModel(
    repository: KikiRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repository.observeTasks(),
        repository.observeSessions(),
        settingsDataStore.settingsFlow
    ) { tasks, sessions, _ ->
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val weekStartEpoch = today.minusDays(6).toEpochDay()

        val completedToday = tasks.count { it.isCompleted && it.dueDateEpochDay == todayEpoch }
        val weekTasks = tasks.filter { it.dueDateEpochDay in weekStartEpoch..todayEpoch }
        val weekCompleted = weekTasks.count { it.isCompleted }
        val completionRate = if (weekTasks.isEmpty()) 0 else ((weekCompleted * 100f) / weekTasks.size).toInt()
        val weekFocusMins = sessions.filter { it.dateEpochDay in weekStartEpoch..todayEpoch }
            .sumOf { it.durationSeconds } / 60

        val dayFmt = DateTimeFormatter.ofPattern("EEE")
        val bars = (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val dEpoch = d.toEpochDay()
            DailyActivityBar(
                date = d,
                label = d.format(dayFmt),
                completedTasks = tasks.count { it.isCompleted && it.dueDateEpochDay == dEpoch },
                focusMinutes = sessions.filter { it.dateEpochDay == dEpoch }.sumOf { it.durationSeconds } / 60
            )
        }

        AnalyticsUiState(
            tasksCompletedToday = completedToday,
            weeklyCompletionRatePercent = completionRate,
            weeklyFocusMinutes = weekFocusMins,
            dailyBars = bars,
            recentCompletedTasks = tasks.filter { it.isCompleted }.take(10),
            recentFocusSessions = sessions.take(10)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState()
    )

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnalyticsViewModel(repository, settingsDataStore) as T
        }
    }
}
