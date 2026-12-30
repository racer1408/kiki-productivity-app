package com.kiki.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kiki.app.ai.KikiAgentClient
import com.kiki.app.ai.KikiBackendRequest
import com.kiki.app.ai.KikiCommandExecutor
import com.kiki.app.ai.TaskSummaryDto
import com.kiki.app.ai.UndoPayload
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.model.AiMessageEntity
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
    val backendUrl: String = "",
    val errorMessage: String? = null
)

class KikiAssistantViewModel(
    private val repository: KikiRepository,
    private val settingsDataStore: SettingsDataStore,
    reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val client = KikiAgentClient()
    private val executor = KikiCommandExecutor(repository, reminderScheduler)
    private val json = Json { ignoreUnknownKeys = true }

    private val inputText = MutableStateFlow("")
    private val isThinking = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private var previousInteractionId: String? = null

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
            backendUrl = settings.aiBackendUrl,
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

    fun saveBackendUrl(url: String) {
        viewModelScope.launch {
            settingsDataStore.updateAiBackendUrl(url)
            errorMessage.value = null
        }
    }

    fun sendMessage(
        overrideText: String? = null,
        onStartTimer: (minutes: Int, label: String) -> Unit,
        onPauseTimer: () -> Unit,
        onNavigateToPlanner: () -> Unit,
        onNavigateToTimer: () -> Unit
    ) {
        val prompt = (overrideText ?: inputText.value).trim()
        if (prompt.isBlank() || isThinking.value) return

        viewModelScope.launch {
            val settings = settingsDataStore.settingsFlow.first()
            if (settings.aiBackendUrl.isBlank()) {
                errorMessage.value = "Kiki AI backend is not configured. Enter your backend URL below."
                return@launch
            }

            inputText.value = ""
            errorMessage.value = null
            isThinking.value = true

            repository.addAiMessage(AiMessageEntity(isUser = true, text = prompt))

            val todayEpoch = LocalDate.now().toEpochDay()
            val allTasks = repository.getAllTasksOnce()
            val focusToday = repository.getAllSessionsOnce()
                .filter { it.dateEpochDay == todayEpoch }
                .sumOf { it.durationSeconds } / 60

            val taskDtos = allTasks.take(30).map { t ->
                TaskSummaryDto(
                    id = t.id,
                    title = t.title,
                    categoryName = t.categoryName,
                    priority = t.priority.name,
                    dueDate = LocalDate.ofEpochDay(t.dueDateEpochDay).toString(),
                    isCompleted = t.isCompleted,
                    estimatedMinutes = t.estimatedMinutes
                )
            }

            val req = KikiBackendRequest(
                message = prompt,
                todayDate = LocalDate.now().toString(),
                tasks = taskDtos,
                focusMinutesToday = focusToday,
                previousInteractionId = previousInteractionId
            )

            val response = client.sendToBackend(settings.aiBackendUrl, req)
            response.fold(
                onSuccess = { backendResp ->
                    if (!backendResp.interactionId.isNullOrBlank()) {
                        previousInteractionId = backendResp.interactionId
                    }
                    val outcome = executor.executeFunctionCalls(
                        calls = backendResp.functionCalls,
                        baseReply = backendResp.reply,
                        notificationsEnabled = settings.notificationsEnabled,
                        leadMinutes = settings.reminderLeadMinutes,
                        onStartTimer = onStartTimer,
                        onPauseTimer = onPauseTimer
                    )
                    val undoJson = outcome.undoPayload?.let { json.encodeToString(it) }
                    repository.addAiMessage(
                        AiMessageEntity(
                            isUser = false,
                            text = outcome.replyText,
                            actionTag = outcome.actionTag,
                            undoPayloadJson = undoJson
                        )
                    )
                    isThinking.value = false
                    if (outcome.navigateToPlanner) onNavigateToPlanner()
                    else if (outcome.navigateToTimer) onNavigateToTimer()
                },
                onFailure = { err ->
                    val errText = err.localizedMessage ?: "Unable to reach Kiki AI backend."
                    errorMessage.value = errText
                    repository.addAiMessage(
                        AiMessageEntity(
                            isUser = false,
                            text = "Gemini AI is currently unavailable: $errText",
                            isError = true
                        )
                    )
                    isThinking.value = false
                }
            )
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
            previousInteractionId = null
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
