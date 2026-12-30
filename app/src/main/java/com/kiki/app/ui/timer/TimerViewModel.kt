package com.kiki.app.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.TaskEntity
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
import java.time.LocalDate

enum class PomodoroPhase(val label: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short Break"),
    LONG_BREAK("Long Break")
}

data class CompletedSessionPrompt(
    val durationSeconds: Int,
    val label: String,
    val linkedTask: TaskEntity?
)

data class TimerUiState(
    val activeMode: TimerMode = TimerMode.POMODORO,
    val sessionLabel: String = "Deep Focus",
    val linkedTask: TaskEntity? = null,
    val pendingTasks: List<TaskEntity> = emptyList(),
    val isRunning: Boolean = false,
    val isFullScreen: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalTargetSeconds: Int = 25 * 60,
    val stopwatchSeconds: Int = 0,
    val laps: List<Int> = emptyList(),
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.FOCUS,
    val completedPomodoros: Int = 0,
    val customCountdownMinutes: Int = 45,
    val focusMinutesSetting: Int = 25,
    val shortBreakSetting: Int = 5,
    val longBreakSetting: Int = 15,
    val sessions: List<FocusSessionEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val completedPrompt: CompletedSessionPrompt? = null
)

class TimerViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val internalState = MutableStateFlow(TimerUiState())
    private var tickerJob: Job? = null
    private var initializedFromSettings = false

    val uiState: StateFlow<TimerUiState> = combine(
        internalState,
        repository.observeSessions(),
        repository.observeTasks(),
        settingsDataStore.settingsFlow
    ) { state, sessions, tasks, settings ->
        val todayEpoch = LocalDate.now().toEpochDay()
        val todayMins = sessions.filter { it.dateEpochDay == todayEpoch }.sumOf { it.durationSeconds } / 60
        val pending = tasks.filter { !it.isCompleted }

        val base = if (!initializedFromSettings && !state.isRunning) {
            initializedFromSettings = true
            val secs = settings.defaultFocusMinutes * 60
            state.copy(
                remainingSeconds = secs,
                totalTargetSeconds = secs
            )
        } else {
            state
        }

        base.copy(
            sessions = sessions,
            pendingTasks = pending,
            todayFocusMinutes = todayMins,
            focusMinutesSetting = settings.defaultFocusMinutes,
            shortBreakSetting = settings.shortBreakMinutes,
            longBreakSetting = settings.longBreakMinutes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimerUiState()
    )

    private fun phaseMinutes(phase: PomodoroPhase): Int {
        val s = uiState.value
        return when (phase) {
            PomodoroPhase.FOCUS -> s.focusMinutesSetting
            PomodoroPhase.SHORT_BREAK -> s.shortBreakSetting
            PomodoroPhase.LONG_BREAK -> s.longBreakSetting
        }
    }

    fun selectMode(mode: TimerMode) {
        pauseTimer()
        val current = internalState.value
        val target = when (mode) {
            TimerMode.POMODORO -> phaseMinutes(current.pomodoroPhase) * 60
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

    fun selectTask(task: TaskEntity?) {
        internalState.value = internalState.value.copy(
            linkedTask = task,
            sessionLabel = task?.title ?: "Deep Focus"
        )
    }

    fun updateSessionLabel(label: String) {
        internalState.value = internalState.value.copy(sessionLabel = label)
    }

    fun setFullScreen(enabled: Boolean) {
        internalState.value = internalState.value.copy(isFullScreen = enabled)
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

    fun startFocusForTask(task: TaskEntity) {
        val mins = task.estimatedMinutes.coerceIn(5, 180)
        pauseTimer()
        internalState.value = internalState.value.copy(
            activeMode = TimerMode.COUNTDOWN,
            linkedTask = task,
            sessionLabel = task.title,
            customCountdownMinutes = mins,
            remainingSeconds = mins * 60,
            totalTargetSeconds = mins * 60
        )
        startTimer()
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
        val mins = phaseMinutes(phase)
        internalState.value = internalState.value.copy(
            activeMode = TimerMode.POMODORO,
            pomodoroPhase = phase,
            remainingSeconds = mins * 60,
            totalTargetSeconds = mins * 60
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
        val wasFocusWork = s.activeMode == TimerMode.COUNTDOWN || s.pomodoroPhase == PomodoroPhase.FOCUS
        if (wasFocusWork) {
            repository.recordFocusSession(
                label = s.sessionLabel.ifBlank { s.activeMode.label },
                mode = s.activeMode,
                durationSeconds = s.totalTargetSeconds,
                taskId = s.linkedTask?.id
            )
        }
        if (settings.notificationsEnabled) {
            reminderScheduler.showImmediateTimerNotification(
                title = "Kiki Focus Complete",
                message = "${s.sessionLabel.ifBlank { s.activeMode.label }} finished!"
            )
        }

        val prompt = if (wasFocusWork) {
            CompletedSessionPrompt(
                durationSeconds = s.totalTargetSeconds,
                label = s.sessionLabel.ifBlank { s.activeMode.label },
                linkedTask = s.linkedTask
            )
        } else null

        if (s.activeMode == TimerMode.POMODORO) {
            val newCount = if (s.pomodoroPhase == PomodoroPhase.FOCUS) s.completedPomodoros + 1 else s.completedPomodoros
            val nextPhase = when (s.pomodoroPhase) {
                PomodoroPhase.FOCUS -> if (newCount % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
            }
            val nextSecs = phaseMinutes(nextPhase) * 60
            internalState.value = s.copy(
                isRunning = false,
                isFullScreen = false,
                pomodoroPhase = nextPhase,
                completedPomodoros = newCount,
                remainingSeconds = nextSecs,
                totalTargetSeconds = nextSecs,
                completedPrompt = prompt
            )
        } else {
            internalState.value = s.copy(
                isRunning = false,
                isFullScreen = false,
                remainingSeconds = s.totalTargetSeconds,
                completedPrompt = prompt
            )
        }
    }

    fun dismissCompletedPrompt(markTaskDone: Boolean) {
        val prompt = internalState.value.completedPrompt
        internalState.value = internalState.value.copy(completedPrompt = null)
        if (markTaskDone && prompt?.linkedTask != null && !prompt.linkedTask.isCompleted) {
            viewModelScope.launch {
                repository.toggleTaskCompletion(prompt.linkedTask)
            }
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
                val secs = phaseMinutes(s.pomodoroPhase) * 60
                internalState.value = s.copy(
                    remainingSeconds = secs,
                    totalTargetSeconds = secs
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
                durationSeconds = s.stopwatchSeconds,
                taskId = s.linkedTask?.id
            )
            resetTimer()
        }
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
