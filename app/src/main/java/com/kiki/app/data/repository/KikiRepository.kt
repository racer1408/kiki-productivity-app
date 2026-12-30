package com.kiki.app.data.repository

import com.kiki.app.data.local.AiMessageDao
import com.kiki.app.data.local.CategoryDao
import com.kiki.app.data.local.FocusSessionDao
import com.kiki.app.data.local.ScheduleDao
import com.kiki.app.data.local.SubtaskDao
import com.kiki.app.data.local.TaskDao
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.CategoryEntity
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.ScheduleSlotEntity
import com.kiki.app.data.model.SubtaskEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TimerMode
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate

class KikiRepository(
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val categoryDao: CategoryDao,
    private val focusSessionDao: FocusSessionDao,
    private val scheduleDao: ScheduleDao,
    private val aiMessageDao: AiMessageDao
) {
    fun observeTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    fun observeSubtasks(): Flow<List<SubtaskEntity>> = subtaskDao.observeAllSubtasks()
    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    fun observeSessions(): Flow<List<FocusSessionEntity>> = focusSessionDao.observeAllSessions()
    fun observeScheduleForDate(dateEpochDay: Long): Flow<List<ScheduleSlotEntity>> =
        scheduleDao.observeScheduleForDate(dateEpochDay)
    fun observeAiMessages(): Flow<List<AiMessageEntity>> = aiMessageDao.observeMessages()

    suspend fun ensureDefaultCategories() {
        if (categoryDao.count() == 0) {
            categoryDao.insertCategories(
                listOf(
                    CategoryEntity(name = "Personal", colorIndex = 0),
                    CategoryEntity(name = "Work", colorIndex = 1),
                    CategoryEntity(name = "Study", colorIndex = 2),
                    CategoryEntity(name = "Health", colorIndex = 3)
                )
            )
        }
    }

    suspend fun addCategory(name: String, colorIndex: Int = 0): Long {
        return categoryDao.insertCategory(CategoryEntity(name = name.trim(), colorIndex = colorIndex))
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.deleteCategory(category)
    }

    suspend fun getAllTasksOnce(): List<TaskEntity> = taskDao.getAllTasksOnce()
    suspend fun getAllSessionsOnce(): List<FocusSessionEntity> = focusSessionDao.getAllSessionsOnce()
    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun upsertTask(task: TaskEntity): Long = taskDao.insertTask(task)
    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long> = taskDao.insertTasks(tasks)
    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)
    suspend fun updateTasks(tasks: List<TaskEntity>) = taskDao.updateTasks(tasks)
    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)
    suspend fun deleteTaskById(id: Long) = taskDao.deleteTaskById(id)
    suspend fun deleteTasksByIds(ids: List<Long>) = taskDao.deleteTasksByIds(ids)
    suspend fun deleteCompletedTasks() = taskDao.deleteCompletedTasks()

    suspend fun addSubtask(taskId: Long, title: String): Long {
        val existing = subtaskDao.getSubtasksForTask(taskId)
        return subtaskDao.insertSubtask(
            SubtaskEntity(taskId = taskId, title = title.trim(), sortOrder = existing.size)
        )
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        subtaskDao.updateSubtask(subtask.copy(isCompleted = !subtask.isCompleted))
    }

    suspend fun deleteSubtask(subtask: SubtaskEntity) {
        subtaskDao.deleteSubtask(subtask)
    }

    /**
     * Toggles completion. Updates streak for routines and creates the next occurrence for recurring tasks.
     */
    suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity {
        val nowCompleted = !task.isCompleted
        val updatedStreak = when {
            nowCompleted && (task.isRoutine || task.recurrence != RecurrenceType.NONE) -> task.streakCount + 1
            !nowCompleted && task.streakCount > 0 -> task.streakCount - 1
            else -> task.streakCount
        }
        val updated = task.copy(
            isCompleted = nowCompleted,
            streakCount = updatedStreak,
            completedAtEpochMillis = if (nowCompleted) System.currentTimeMillis() else null
        )
        taskDao.updateTask(updated)

        if (nowCompleted && task.recurrence != RecurrenceType.NONE) {
            val currentDue = LocalDate.ofEpochDay(task.dueDateEpochDay)
            val nextDue = nextOccurrenceDate(currentDue, task.recurrence)
            val nextTask = task.copy(
                id = 0,
                dueDateEpochDay = nextDue.toEpochDay(),
                isCompleted = false,
                streakCount = updatedStreak,
                completedAtEpochMillis = null,
                createdAtEpochMillis = System.currentTimeMillis()
            )
            taskDao.insertTask(nextTask)
        }
        return updated
    }

    private fun nextOccurrenceDate(from: LocalDate, recurrence: RecurrenceType): LocalDate {
        return when (recurrence) {
            RecurrenceType.NONE -> from
            RecurrenceType.DAILY -> from.plusDays(1)
            RecurrenceType.WEEKLY -> from.plusWeeks(1)
            RecurrenceType.WEEKDAYS -> {
                var candidate = from.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
        }
    }

    suspend fun recordFocusSession(
        label: String,
        mode: TimerMode,
        durationSeconds: Int,
        taskId: Long? = null
    ) {
        if (durationSeconds <= 0) return
        focusSessionDao.insertSession(
            FocusSessionEntity(
                taskId = taskId,
                label = label.ifBlank { mode.label },
                mode = mode,
                durationSeconds = durationSeconds,
                dateEpochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun replaceScheduleForDate(dateEpochDay: Long, slots: List<ScheduleSlotEntity>) {
        scheduleDao.clearScheduleForDate(dateEpochDay)
        if (slots.isNotEmpty()) {
            scheduleDao.insertSlots(slots)
        }
    }

    suspend fun updateScheduleSlot(slot: ScheduleSlotEntity) = scheduleDao.updateSlot(slot)
    suspend fun deleteScheduleSlot(slot: ScheduleSlotEntity) = scheduleDao.deleteSlot(slot)
    suspend fun acceptScheduleForDate(dateEpochDay: Long) = scheduleDao.acceptScheduleForDate(dateEpochDay)
    suspend fun getScheduleForDateOnce(dateEpochDay: Long): List<ScheduleSlotEntity> =
        scheduleDao.getScheduleForDateOnce(dateEpochDay)

    suspend fun addAiMessage(message: AiMessageEntity): Long = aiMessageDao.insertMessage(message)
    suspend fun markAiMessageUndone(id: Long) = aiMessageDao.markUndone(id)
    suspend fun clearAiHistory() = aiMessageDao.clearHistory()
}
