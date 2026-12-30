package com.kiki.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.local.UserSettings
import com.kiki.app.data.model.AccentPalette
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.data.model.WeekStartDay
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsDataStore.settingsFlow,
        statusMessage
    ) { settings, msg ->
        SettingsUiState(settings = settings, statusMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun updateUserName(name: String) {
        viewModelScope.launch {
            settingsDataStore.updateUserName(name)
            statusMessage.value = "Profile updated."
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
    }

    fun updateAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { settingsDataStore.updateAccentPalette(palette) }
    }

    fun updateFocusDurations(focusMinutes: Int, shortBreak: Int, longBreak: Int) {
        viewModelScope.launch {
            settingsDataStore.updateFocusDurations(focusMinutes, shortBreak, longBreak)
            statusMessage.value = "Focus durations saved."
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateNotificationsEnabled(enabled) }
    }

    fun updateReminderLeadMinutes(minutes: Int) {
        viewModelScope.launch { settingsDataStore.updateReminderLeadMinutes(minutes) }
    }

    fun updateWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch { settingsDataStore.updateWeekStartDay(day) }
    }

    fun updateShowSummaryOnHome(show: Boolean) {
        viewModelScope.launch { settingsDataStore.updateShowSummaryOnHome(show) }
    }

    fun updateAiBackendUrl(url: String) {
        viewModelScope.launch {
            settingsDataStore.updateAiBackendUrl(url)
            statusMessage.value = "AI backend URL saved."
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
            statusMessage.value = "Completed tasks cleared."
        }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            repository.clearAiHistory()
            statusMessage.value = "Kiki chat cleared."
        }
    }

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, settingsDataStore) as T
        }
    }
}
