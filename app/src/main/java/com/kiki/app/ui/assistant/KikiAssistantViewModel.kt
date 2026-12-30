package com.kiki.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.ai.KikiAgentClient
import com.kiki.app.ai.KikiBackendRequest
import com.kiki.app.ai.KikiCommandExecutor
import com.kiki.app.ai.UndoPayload
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.local.UserSettings
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

data class KikiAssistantUiState(
    val messages: List<AiMessageEntity> = emptyList(),
    val inputText: String = "",
    val isThinking: Boolean = false,
    val isBackendConfigured: Boolean = false,
    val offlineCommandMode: Boolean = false,
    val errorMessage: String? = null
)

class KikiAssistantViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val client = KikiAgentClient()
    private val executor = KikiCommandExecutor(repository, reminderScheduler)
    private val json = Json { ignoreUnknownKeys = true }

    private val inputText = MutableStateFlow("")
    private val isThinking = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<KikiAssistantUiState> = combine(
        repository.observeAiMessages(),
        settingsDataStore.settingsFlow,
        inputText,
        isThinking,
        errorMessage
    ) { messages, settings, input, thinking, error ->
        KikiAssistantUiState(
            messages = messages,
            inputText = input,
            isThinking = thinking,
            isBackendConfigured = settings.aiBackendUrl.isNotBlank(),
            offlineCommandMode = settings.offlineCommandMode,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KikiAssistantUiState()
    )

    fun setInputText(text: String) {
        inputText.value = text
    }

    fun enableOfflineCommandMode() {
        viewModelScope.launch {
            settingsDataStore.updateOfflineCommandMode(true)
        }
    }

    fun sendMessage(
        overrideText: String? = null,
        onStartTimer: (minutes: Int, label: String) -> Unit,
        onPrepareHandwriting: (source: HandwritingSource, customText: String, heading: String?) -> Unit,
        onNavigateToHandwriting: () -> Unit,
        onNavigateToTimer: () -> Unit
    ) {
        val prompt = (overrideText ?: inputText.value).trim()
        if (prompt.isBlank() || isThinking.value) return

        viewModelScope.launch {
            inputText.value = ""
            errorMessage.value = null
            isThinking.value = true

            val settings: UserSettings = settingsDataStore.settingsFlow.first()
            if (settings.saveAiHistoryLocally) {
                repository.addAiMessage(AiMessageEntity(isUser = true, text = prompt))
            }

            val outcome = if (settings.aiBackendUrl.isNotBlank()) {
                val pending = repository.getAllTasksOnce()
                    .filter { !it.isCompleted }
                    .take(15)
                    .map { "${it.title} (${it.category.label})" }
                val req = KikiBackendRequest(
                    message = prompt,
                    todayDate = LocalDate.now().toString(),
                    pendingTasks = pending
                )
                val response = client.sendToBackend(settings.aiBackendUrl, settings.aiAuthToken, req)
                response.fold(
                    onSuccess = { backendResp ->
                        executor.executeFunctionCalls(
                            calls = backendResp.functionCalls,
                            baseReply = backendResp.reply,
                            notificationsEnabled = settings.notificationsEnabled,
                            leadMinutes = settings.reminderLeadMinutes,
                            onStartTimer = onStartTimer,
                            onPrepareHandwriting = onPrepareHandwriting
                        )
                    },
                    onFailure = { err ->
                        errorMessage.value = "Server AI unreachable (${err.localizedMessage})."
                        if (settings.offlineCommandMode) {
                            executor.executeOfflineCommand(
                                rawInput = prompt,
                                notificationsEnabled = settings.notificationsEnabled,
                                leadMinutes = settings.reminderLeadMinutes,
                                onStartTimer = onStartTimer,
                                onPrepareHandwriting = onPrepareHandwriting
                            )
                        } else {
                            null
                        }
                    }
                )
            } else if (settings.offlineCommandMode) {
                executor.executeOfflineCommand(
                    rawInput = prompt,
                    notificationsEnabled = settings.notificationsEnabled,
                    leadMinutes = settings.reminderLeadMinutes,
                    onStartTimer = onStartTimer,
                    onPrepareHandwriting = onPrepareHandwriting
                )
            } else {
                errorMessage.value = "Configure your server-side AI endpoint or enable Offline Command Mode."
                null
            }

            if (outcome != null && settings.saveAiHistoryLocally) {
                val undoJson = outcome.undoPayload?.let { json.encodeToString(it) }
                repository.addAiMessage(
                    AiMessageEntity(
                        isUser = false,
                        text = outcome.replyText,
                        actionTag = outcome.actionTag,
                        undoPayloadJson = undoJson
                    )
                )
            }

            isThinking.value = false

            if (outcome?.navigateToHandwriting == true) {
                onNavigateToHandwriting()
            } else if (outcome?.navigateToTimer == true) {
                onNavigateToTimer()
            }
        }
    }

    fun undoMessageAction(message: AiMessageEntity) {
        val raw = message.undoPayloadJson ?: return
        viewModelScope.launch {
            val payload = runCatching { json.decodeFromString<UndoPayload>(raw) }.getOrNull() ?: return@launch
            val resultText = executor.undoAction(payload)
            repository.markAiMessageUndone(message.id)
            repository.addAiMessage(
                AiMessageEntity(
                    isUser = false,
                    text = resultText,
                    actionTag = "undo"
                )
            )
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearAiHistory()
        }
    }

    class Factory(
        private val repository: KikiRepository,
        private val settingsDataStore: SettingsDataStore,
        private val reminderScheduler: ReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KikiAssistantViewModel(repository, settingsDataStore, reminderScheduler) as T
        }
    }
}
