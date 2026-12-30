package com.kiki.app.ai

import com.kiki.app.data.model.TaskEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class TaskSummaryDto(
    val id: Long,
    val title: String,
    val categoryName: String,
    val priority: String,
    val dueDate: String,
    val isCompleted: Boolean,
    val estimatedMinutes: Int
)

@Serializable
data class KikiBackendRequest(
    val message: String,
    val todayDate: String,
    val tasks: List<TaskSummaryDto>,
    val focusMinutesToday: Int,
    val previousInteractionId: String? = null
)

@Serializable
data class KikiFunctionCall(
    val id: String = "",
    val name: String,
    val arguments: JsonObject = JsonObject(emptyMap())
)

@Serializable
data class KikiBackendResponse(
    val reply: String = "",
    val functionCalls: List<KikiFunctionCall> = emptyList(),
    val interactionId: String? = null,
    val error: String? = null
)

@Serializable
data class UndoPayload(
    val type: String, // "CREATED_TASKS", "TOGGLED_TASK", "RESTORE_TASK"
    val taskIds: List<Long> = emptyList(),
    val previousCompleted: Boolean = false,
    val snapshotTask: TaskEntity? = null
)

data class ExecutionOutcome(
    val replyText: String,
    val actionTag: String?,
    val undoPayload: UndoPayload? = null,
    val navigateToPlanner: Boolean = false,
    val navigateToTimer: Boolean = false
)
