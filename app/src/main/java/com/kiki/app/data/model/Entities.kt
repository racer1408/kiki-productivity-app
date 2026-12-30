package com.kiki.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 0
)

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val categoryName: String = "Personal",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDateEpochDay: Long,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val isRoutine: Boolean = false,
    val streakCount: Int = 0,
    val estimatedMinutes: Int = 30,
    val sortOrder: Int = 0,
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val label: String,
    val mode: TimerMode,
    val durationSeconds: Int,
    val dateEpochDay: Long,
    val completedAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "schedule_slots")
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val startTime: String,
    val endTime: String,
    val taskId: Long? = null,
    val title: String,
    val categoryName: String = "Focus",
    val notes: String = "",
    val isAccepted: Boolean = false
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
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)
