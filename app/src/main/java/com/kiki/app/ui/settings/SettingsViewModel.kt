package com.kiki.app.ui.settings

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.local.UserSettings
import com.kiki.app.data.model.CheckboxStyle
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.ThemeMode
import com.kiki.app.data.repository.KikiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val application: Application,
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
        viewModelScope.launch { settingsDataStore.updateUserName(name) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateNotificationsEnabled(enabled) }
    }

    fun updateReminderLeadMinutes(minutes: Int) {
        viewModelScope.launch { settingsDataStore.updateReminderLeadMinutes(minutes) }
    }

    fun updateHandwritingDefaults(
        style: HandwritingStyle,
        paper: PaperTemplate,
        ink: InkColor,
        checkbox: CheckboxStyle,
        fontSizeSp: Float,
        lineSpacing: Float,
        marginDp: Float
    ) {
        viewModelScope.launch {
            settingsDataStore.updateHandwritingDefaults(
                style, paper, ink, checkbox, fontSizeSp, lineSpacing, marginDp
            )
            statusMessage.value = "Handwriting defaults saved."
        }
    }

    fun updateAiConfig(url: String, token: String) {
        viewModelScope.launch {
            settingsDataStore.updateAiConfig(url, token)
            statusMessage.value = if (url.isBlank()) "AI endpoint cleared." else "AI endpoint saved."
        }
    }

    fun updateOfflineCommandMode(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateOfflineCommandMode(enabled) }
    }

    fun updateSaveAiHistory(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateSaveAiHistory(enabled) }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            repository.clearAiHistory()
            statusMessage.value = "AI conversation history cleared."
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
            statusMessage.value = "Completed tasks removed."
        }
    }

    fun exportBackup(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            val jsonText = repository.exportBackupJson()
            val backupsDir = File(application.filesDir, "backups").apply { mkdirs() }
            val file = File(backupsDir, "kiki_backup_${System.currentTimeMillis()}.json")
            withContext(Dispatchers.IO) { file.writeText(jsonText) }
            val uri = FileProvider.getUriForFile(application, "${application.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            statusMessage.value = "Backup exported (${file.name})."
            onShareIntent(intent)
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            statusMessage.value = result.fold(
                onSuccess = { count -> "Imported $count items from backup." },
                onFailure = { err -> "Import failed: ${err.localizedMessage}" }
            )
        }
    }

    class Factory(
        private val application: Application,
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(application, repository, settingsDataStore) as T
        }
    }
}
