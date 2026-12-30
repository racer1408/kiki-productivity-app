package com.kiki.app.data.repository

import com.kiki.app.data.local.AiMessageDao
import com.kiki.app.data.local.CountdownEventDao
import com.kiki.app.data.local.FocusSessionDao
import com.kiki.app.data.local.TaskDao
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.CountdownEventEntity
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.KikiBackupBundle
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TimerMode
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate

class KikiRepository(
    private val taskDao: TaskDao,
    private val focusSessionDao: FocusSessionDao,
    private val countdownEventDao: CountdownEventDao,
    private val aiMessageDao: AiMessageDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun observeTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    fun observeSessions(): Flow<List<FocusSessionEntity>> = focusSessionDao.observeAllSessions()
    fun observeCountdownEvents(): Flow<List<CountdownEventEntity>> = countdownEventDao.observeAllEvents()
    fun observeAiMessages(): Flow<List<AiMessageEntity>> = aiMessageDao.observeMessages()

    suspend fun getAllTasksOnce(): List<TaskEntity> = taskDao.getAllTasksOnce()
    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun upsertTask(task: TaskEntity): Long = taskDao.insertTask(task)

    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long> = taskDao.insertTasks(tasks)

    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)

    suspend fun deleteTaskById(id: Long) = taskDao.deleteTaskById(id)

    suspend fun deleteCompletedTasks() = taskDao.deleteCompletedTasks()

    /**
     * Toggles completion. If completing a recurring task, automatically creates the next occurrence.
     */
    suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity {
        val nowCompleted = !task.isCompleted
        val updated = task.copy(
            isCompleted = nowCompleted,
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

    suspend fun recordFocusSession(label: String, mode: TimerMode, durationSeconds: Int) {
        if (durationSeconds <= 0) return
        focusSessionDao.insertSession(
            FocusSessionEntity(
                label = label.ifBlank { mode.label },
                mode = mode,
                durationSeconds = durationSeconds,
                dateEpochDay = LocalDate.now().toEpochDay()
            )
        )
    }

    suspend fun addCountdownEvent(title: String, targetDateEpochDay: Long, accentIndex: Int = 0): Long {
        return countdownEventDao.insertEvent(
            CountdownEventEntity(
                title = title.trim(),
                targetDateEpochDay = targetDateEpochDay,
                accentIndex = accentIndex
            )
        )
    }

    suspend fun deleteCountdownEvent(event: CountdownEventEntity) {
        countdownEventDao.deleteEvent(event)
    }

    suspend fun addAiMessage(message: AiMessageEntity): Long = aiMessageDao.insertMessage(message)

    suspend fun markAiMessageUndone(id: Long) = aiMessageDao.markUndone(id)

    suspend fun clearAiHistory() = aiMessageDao.clearHistory()

    suspend fun exportBackupJson(): String {
        val bundle = KikiBackupBundle(
            exportedAtMillis = System.currentTimeMillis(),
            tasks = taskDao.getAllTasksOnce(),
            focusSessions = focusSessionDao.getAllSessionsOnce(),
            countdownEvents = countdownEventDao.getAllEventsOnce()
        )
        return json.encodeToString(bundle)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val bundle = json.decodeFromString<KikiBackupBundle>(rawJson)
        taskDao.insertTasks(bundle.tasks.map { it.copy(id = 0) })
        focusSessionDao.insertSessions(bundle.focusSessions.map { it.copy(id = 0) })
        countdownEventDao.insertEvents(bundle.countdownEvents.map { it.copy(id = 0) })
        bundle.tasks.size + bundle.focusSessions.size + bundle.countdownEvents.size
    }
}
