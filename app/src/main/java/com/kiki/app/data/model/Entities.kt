package com.kiki.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDateEpochDay: Long,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val mode: TimerMode,
    val durationSeconds: Int,
    val dateEpochDay: Long,
    val completedAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "countdown_events")
data class CountdownEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDateEpochDay: Long,
    val accentIndex: Int = 0,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val text: String,
    val actionTag: String? = null,
    val undoPayloadJson: String? = null,
    val isUndone: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Serializable
data class KikiBackupBundle(
    val exportedAtMillis: Long,
    val tasks: List<TaskEntity>,
    val focusSessions: List<FocusSessionEntity>,
    val countdownEvents: List<CountdownEventEntity>
)
