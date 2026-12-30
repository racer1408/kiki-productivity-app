package com.kiki.app.ai

import com.kiki.app.data.model.TaskEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class KikiBackendRequest(
    val message: String,
    val todayDate: String,
    val pendingTasks: List<String>
)

@Serializable
data class KikiFunctionCall(
    val name: String,
    val arguments: JsonObject = JsonObject(emptyMap())
)

@Serializable
data class KikiBackendResponse(
    val reply: String = "",
    val functionCalls: List<KikiFunctionCall> = emptyList()
)

@Serializable
data class UndoPayload(
    val type: String, // "CREATED_TASKS", "TOGGLED_TASK"
    val taskIds: List<Long> = emptyList(),
    val previousCompleted: Boolean = false
)

data class ExecutionOutcome(
    val replyText: String,
    val actionTag: String?,
    val undoPayload: UndoPayload? = null,
    val navigateToHandwriting: Boolean = false,
    val navigateToTimer: Boolean = false
)
