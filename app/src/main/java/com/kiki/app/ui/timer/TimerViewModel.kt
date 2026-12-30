package com.kiki.app.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.CountdownEventEntity
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.TimerMode
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class PomodoroPhase(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}

data class DateDiffResult(
    val totalDays: Long,
    val weeks: Long,
    val remainingDays: Long,
    val weekdays: Long
)

data class TimerUiState(
    val activeMode: TimerMode = TimerMode.POMODORO,
    val sessionLabel: String = "Study Session",
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalTargetSeconds: Int = 25 * 60,
    val stopwatchSeconds: Int = 0,
    val laps: List<Int> = emptyList(),
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.FOCUS,
    val completedPomodoros: Int = 0,
    val customCountdownMinutes: Int = 45,
    val sessions: List<FocusSessionEntity> = emptyList(),
    val events: List<CountdownEventEntity> = emptyList(),
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long = LocalDate.now().plusDays(14).toEpochDay()
) {
    val dateDiff: DateDiffResult
        get() {
            val d1 = LocalDate.ofEpochDay(minOf(startDateEpochDay, endDateEpochDay))
            val d2 = LocalDate.ofEpochDay(maxOf(startDateEpochDay, endDateEpochDay))
            val total = ChronoUnit.DAYS.between(d1, d2)
            var weekdays = 0L
            var cursor = d1
            while (cursor.isBefore(d2)) {
                if (cursor.dayOfWeek != DayOfWeek.SATURDAY && cursor.dayOfWeek != DayOfWeek.SUNDAY) {
                    weekdays++
                }
                cursor = cursor.plusDays(1)
            }
            return DateDiffResult(
                totalDays = total,
                weeks = total / 7,
                remainingDays = total % 7,
                weekdays = weekdays
            )
        }
}

class TimerViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val internalState = MutableStateFlow(TimerUiState())
    private var tickerJob: Job? = null

    val uiState: StateFlow<TimerUiState> = combine(
        internalState,
        repository.observeSessions(),
        repository.observeCountdownEvents()
    ) { state, sessions, events ->
        state.copy(sessions = sessions, events = events)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimerUiState()
    )

    fun selectMode(mode: TimerMode) {
        pauseTimer()
        val current = internalState.value
        val target = when (mode) {
            TimerMode.POMODORO -> current.pomodoroPhase.defaultMinutes * 60
            TimerMode.COUNTDOWN -> current.customCountdownMinutes * 60
            TimerMode.STOPWATCH -> 0
        }
        internalState.value = current.copy(
            activeMode = mode,
            isRunning = false,
            remainingSeconds = target,
            totalTargetSeconds = target.coerceAtLeast(1)
        )
    }

    fun updateSessionLabel(label: String) {
        internalState.value = internalState.value.copy(sessionLabel = label)
    }

    fun setCountdownMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 240)
        pauseTimer()
        internalState.value = internalState.value.copy(
            activeMode = TimerMode.COUNTDOWN,
            customCountdownMinutes = clamped,
            remainingSeconds = clamped * 60,
            totalTargetSeconds = clamped * 60
        )
    }

    fun startCountdownFromAgent(minutes: Int, label: String = "Kiki Focus") {
        val clamped = minutes.coerceIn(1, 240)
        pauseTimer()
        internalState.value = internalState.value.copy(
            activeMode = TimerMode.COUNTDOWN,
            sessionLabel = label,
            customCountdownMinutes = clamped,
            remainingSeconds = clamped * 60,
            totalTargetSeconds = clamped * 60
        )
        startTimer()
    }

    fun selectPomodoroPhase(phase: PomodoroPhase) {
        pauseTimer()
        internalState.value = internalState.value.copy(
            activeMode = TimerMode.POMODORO,
            pomodoroPhase = phase,
            remainingSeconds = phase.defaultMinutes * 60,
            totalTargetSeconds = phase.defaultMinutes * 60
        )
    }

    fun toggleStartPause() {
        if (internalState.value.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        if (tickerJob?.isActive == true) return
        internalState.value = internalState.value.copy(isRunning = true)
        tickerJob = viewModelScope.launch {
            while (internalState.value.isRunning) {
                delay(1_000L)
                val s = internalState.value
                when (s.activeMode) {
                    TimerMode.STOPWATCH -> {
                        internalState.value = s.copy(stopwatchSeconds = s.stopwatchSeconds + 1)
                    }
                    TimerMode.COUNTDOWN, TimerMode.POMODORO -> {
                        if (s.remainingSeconds > 1) {
                            internalState.value = s.copy(remainingSeconds = s.remainingSeconds - 1)
                        } else {
                            onTimerCompleted(s)
                            break
                        }
                    }
                }
            }
        }
    }

    private suspend fun onTimerCompleted(s: TimerUiState) {
        val settings = settingsDataStore.settingsFlow.first()
        if (s.activeMode == TimerMode.COUNTDOWN || s.pomodoroPhase == PomodoroPhase.FOCUS) {
            repository.recordFocusSession(
                label = s.sessionLabel.ifBlank { s.activeMode.label },
                mode = s.activeMode,
                durationSeconds = s.totalTargetSeconds
            )
        }
        if (settings.notificationsEnabled) {
            reminderScheduler.showImmediateTimerNotification(
                title = "Kiki Timer Complete",
                message = "${s.sessionLabel.ifBlank { s.activeMode.label }} finished!"
            )
        }

        if (s.activeMode == TimerMode.POMODORO) {
            val newCount = if (s.pomodoroPhase == PomodoroPhase.FOCUS) s.completedPomodoros + 1 else s.completedPomodoros
            val nextPhase = when (s.pomodoroPhase) {
                PomodoroPhase.FOCUS -> if (newCount % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
            }
            internalState.value = s.copy(
                isRunning = false,
                pomodoroPhase = nextPhase,
                completedPomodoros = newCount,
                remainingSeconds = nextPhase.defaultMinutes * 60,
                totalTargetSeconds = nextPhase.defaultMinutes * 60
            )
        } else {
            internalState.value = s.copy(
                isRunning = false,
                remainingSeconds = s.totalTargetSeconds
            )
        }
    }

    fun pauseTimer() {
        tickerJob?.cancel()
        tickerJob = null
        internalState.value = internalState.value.copy(isRunning = false)
    }

    fun resetTimer() {
        pauseTimer()
        val s = internalState.value
        when (s.activeMode) {
            TimerMode.STOPWATCH -> {
                internalState.value = s.copy(stopwatchSeconds = 0, laps = emptyList())
            }
            TimerMode.COUNTDOWN -> {
                internalState.value = s.copy(
                    remainingSeconds = s.customCountdownMinutes * 60,
                    totalTargetSeconds = s.customCountdownMinutes * 60
                )
            }
            TimerMode.POMODORO -> {
                internalState.value = s.copy(
                    remainingSeconds = s.pomodoroPhase.defaultMinutes * 60,
                    totalTargetSeconds = s.pomodoroPhase.defaultMinutes * 60
                )
            }
        }
    }

    fun addStopwatchLap() {
        val s = internalState.value
        if (s.activeMode == TimerMode.STOPWATCH && s.stopwatchSeconds > 0) {
            internalState.value = s.copy(laps = listOf(s.stopwatchSeconds) + s.laps)
        }
    }

    fun saveStopwatchSession() {
        val s = internalState.value
        if (s.stopwatchSeconds <= 0) return
        viewModelScope.launch {
            repository.recordFocusSession(
                label = s.sessionLabel.ifBlank { "Stopwatch Session" },
                mode = TimerMode.STOPWATCH,
                durationSeconds = s.stopwatchSeconds
            )
            resetTimer()
        }
    }

    fun addCountdownEvent(title: String, targetDateEpochDay: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val nextAccent = (internalState.value.events.size) % 4
            repository.addCountdownEvent(title, targetDateEpochDay, nextAccent)
        }
    }

    fun deleteCountdownEvent(event: CountdownEventEntity) {
        viewModelScope.launch {
            repository.deleteCountdownEvent(event)
        }
    }

    fun setStartDate(epochDay: Long) {
        internalState.value = internalState.value.copy(startDateEpochDay = epochDay)
    }

    fun setEndDate(epochDay: Long) {
        internalState.value = internalState.value.copy(endDateEpochDay = epochDay)
    }

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore,
        private val reminderScheduler: ReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerViewModel(repository, settingsDataStore, reminderScheduler) as T
        }
    }
}
