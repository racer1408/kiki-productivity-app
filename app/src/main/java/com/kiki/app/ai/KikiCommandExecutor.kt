package com.kiki.app.ai

import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.ScheduleSlotEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class KikiCommandExecutor(
    private val repository: KikiRepository,
    private val reminderScheduler: ReminderScheduler
) {

    suspend fun executeFunctionCalls(
        calls: List<KikiFunctionCall>,
        baseReply: String,
        notificationsEnabled: Boolean,
        leadMinutes: Int,
        onStartTimer: (minutes: Int, label: String) -> Unit,
        onPauseTimer: () -> Unit
    ): ExecutionOutcome {
        val confirmations = mutableListOf<String>()
        val createdIds = mutableListOf<Long>()
        var lastUndo: UndoPayload? = null
        var openPlanner = false
        var openTimer = false

        for (call in calls) {
            when (call.name) {
                "create_task" -> {
                    val items = call.arguments["tasks"]?.jsonArray ?: JsonArray(emptyList())
                    val toInsert = items.mapNotNull { el ->
                        val obj = el.jsonObject
                        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim()
                        if (title.isNullOrBlank()) null else {
                            val dayOffset = obj["dayOffset"]?.jsonPrimitive?.intOrNull ?: 0
                            val targetDay = LocalDate.now().plusDays(dayOffset.toLong()).toEpochDay()
                            val cat = obj["categoryName"]?.jsonPrimitive?.contentOrNull ?: "Personal"
                            val prio = parsePriority(obj["priority"]?.jsonPrimitive?.contentOrNull)
                            val est = obj["estimatedMinutes"]?.jsonPrimitive?.intOrNull ?: 30
                            val remH = obj["reminderHour"]?.jsonPrimitive?.intOrNull
                            val remM = obj["reminderMinute"]?.jsonPrimitive?.intOrNull
                            TaskEntity(
                                title = title,
                                description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                categoryName = cat,
                                priority = prio,
                                dueDateEpochDay = targetDay,
                                reminderHour = remH,
                                reminderMinute = remM,
                                estimatedMinutes = est
                            )
                        }
                    }
                    if (toInsert.isNotEmpty()) {
                        val ids = repository.insertTasks(toInsert)
                        createdIds.addAll(ids)
                        ids.zip(toInsert).forEach { (id, t) ->
                            reminderScheduler.scheduleTaskReminder(t.copy(id = id), leadMinutes, notificationsEnabled)
                        }
                        confirmations.add(
                            "Created ${toInsert.size} task(s):\n" +
                                toInsert.joinToString("\n") { "• ${it.title} (${it.categoryName})" }
                        )
                        lastUndo = UndoPayload(type = "CREATED_TASKS", taskIds = createdIds)
                    }
                }

                "create_recurring_task" -> {
                    val title = call.arguments["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (title.isNotBlank()) {
                        val recStr = call.arguments["recurrence"]?.jsonPrimitive?.contentOrNull ?: "DAILY"
                        val recurrence = runCatching { RecurrenceType.valueOf(recStr.uppercase()) }
                            .getOrDefault(RecurrenceType.DAILY)
                        val cat = call.arguments["categoryName"]?.jsonPrimitive?.contentOrNull ?: "Personal"
                        val prio = parsePriority(call.arguments["priority"]?.jsonPrimitive?.contentOrNull)
                        val isRoutine = call.arguments["isRoutine"]?.jsonPrimitive?.booleanOrNull ?: true
                        val task = TaskEntity(
                            title = title,
                            categoryName = cat,
                            priority = prio,
                            dueDateEpochDay = LocalDate.now().toEpochDay(),
                            recurrence = recurrence,
                            isRoutine = isRoutine
                        )
                        val id = repository.upsertTask(task)
                        createdIds.add(id)
                        confirmations.add("Created ${recurrence.label.lowercase()} task: \"$title\"")
                        lastUndo = UndoPayload(type = "CREATED_TASKS", taskIds = listOf(id))
                    }
                }

                "update_task" -> {
                    val query = call.arguments["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val match = repository.getAllTasksOnce()
                        .firstOrNull { it.title.contains(query, ignoreCase = true) }
                    if (match != null) {
                        val newTitle = call.arguments["newTitle"]?.jsonPrimitive?.contentOrNull?.trim() ?: match.title
                        val dayOffset = call.arguments["dayOffset"]?.jsonPrimitive?.intOrNull
                        val newDue = dayOffset?.let { LocalDate.now().plusDays(it.toLong()).toEpochDay() }
                            ?: match.dueDateEpochDay
                        val newPrio = call.arguments["priority"]?.jsonPrimitive?.contentOrNull?.let { parsePriority(it) }
                            ?: match.priority
                        val newCat = call.arguments["categoryName"]?.jsonPrimitive?.contentOrNull ?: match.categoryName
                        val newEst = call.arguments["estimatedMinutes"]?.jsonPrimitive?.intOrNull ?: match.estimatedMinutes

                        val updated = match.copy(
                            title = newTitle,
                            dueDateEpochDay = newDue,
                            priority = newPrio,
                            categoryName = newCat,
                            estimatedMinutes = newEst
                        )
                        repository.updateTask(updated)
                        val dateLabel = LocalDate.ofEpochDay(newDue).format(DateTimeFormatter.ofPattern("MMM d"))
                        confirmations.add("Updated \"${updated.title}\" (due $dateLabel, ${updated.priority.label}).")
                        lastUndo = UndoPayload(type = "RESTORE_TASK", snapshotTask = match)
                    } else {
                        confirmations.add("Could not find a task matching \"$query\".")
                    }
                }

                "delete_task" -> {
                    val query = call.arguments["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val match = repository.getAllTasksOnce()
                        .firstOrNull { it.title.contains(query, ignoreCase = true) }
                    if (match != null) {
                        repository.deleteTask(match)
                        reminderScheduler.cancelTaskReminder(match.id)
                        confirmations.add("Deleted \"${match.title}\".")
                        lastUndo = UndoPayload(type = "RESTORE_TASK", snapshotTask = match)
                    } else {
                        confirmations.add("Could not find a task matching \"$query\".")
                    }
                }

                "complete_task" -> {
                    val query = call.arguments["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val match = repository.getAllTasksOnce()
                        .firstOrNull { !it.isCompleted && it.title.contains(query, ignoreCase = true) }
                    if (match != null) {
                        repository.toggleTaskCompletion(match)
                        reminderScheduler.cancelTaskReminder(match.id)
                        confirmations.add("Marked \"${match.title}\" as completed.")
                        lastUndo = UndoPayload(
                            type = "TOGGLED_TASK",
                            taskIds = listOf(match.id),
                            previousCompleted = false
                        )
                    } else {
                        confirmations.add("No pending task matched \"$query\".")
                    }
                }

                "list_tasks" -> {
                    val filter = call.arguments["filter"]?.jsonPrimitive?.contentOrNull ?: "TODAY"
                    val today = LocalDate.now().toEpochDay()
                    val all = repository.getAllTasksOnce()
                    val filtered = when (filter.uppercase()) {
                        "TODAY" -> all.filter { !it.isCompleted && it.dueDateEpochDay == today }
                        "UPCOMING" -> all.filter { !it.isCompleted && it.dueDateEpochDay > today }
                        "COMPLETED" -> all.filter { it.isCompleted }
                        "OVERDUE" -> all.filter { !it.isCompleted && it.dueDateEpochDay < today }
                        else -> all
                    }
                    if (filtered.isEmpty()) {
                        confirmations.add("No tasks in ${filter.lowercase()} view.")
                    } else {
                        confirmations.add(
                            "${filter.lowercase().replaceFirstChar { it.uppercase() }} tasks (${filtered.size}):\n" +
                                filtered.take(12).joinToString("\n") { "• ${it.title} [${it.priority.label}]" }
                        )
                    }
                }

                "search_tasks" -> {
                    val query = call.arguments["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val matches = repository.getAllTasksOnce().filter {
                        it.title.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                    }
                    if (matches.isEmpty()) {
                        confirmations.add("No tasks matched \"$query\".")
                    } else {
                        confirmations.add(
                            "Found ${matches.size} task(s):\n" +
                                matches.take(10).joinToString("\n") { "• ${it.title}" }
                        )
                    }
                }

                "start_focus_session" -> {
                    val mins = call.arguments["minutes"]?.jsonPrimitive?.intOrNull ?: 25
                    val label = call.arguments["label"]?.jsonPrimitive?.contentOrNull ?: "Kiki Focus"
                    onStartTimer(mins, label)
                    openTimer = true
                    confirmations.add("Started a $mins-minute focus session for \"$label\".")
                }

                "pause_focus_session" -> {
                    onPauseTimer()
                    confirmations.add("Paused your active focus timer.")
                }

                "get_productivity_statistics" -> {
                    val period = call.arguments["period"]?.jsonPrimitive?.contentOrNull ?: "WEEK"
                    confirmations.add(buildStatsSummary(period))
                }

                "create_daily_schedule" -> {
                    val dayOffset = call.arguments["dayOffset"]?.jsonPrimitive?.intOrNull ?: 0
                    val targetEpoch = LocalDate.now().plusDays(dayOffset.toLong()).toEpochDay()
                    val rawSlots = call.arguments["slots"]?.jsonArray ?: JsonArray(emptyList())
                    val slots = rawSlots.mapNotNull { el ->
                        val obj = el.jsonObject
                        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim()
                        val start = obj["startTime"]?.jsonPrimitive?.contentOrNull?.trim()
                        val end = obj["endTime"]?.jsonPrimitive?.contentOrNull?.trim()
                        if (title.isNullOrBlank() || start.isNullOrBlank() || end.isNullOrBlank()) null
                        else ScheduleSlotEntity(
                            dateEpochDay = targetEpoch,
                            startTime = start,
                            endTime = end,
                            title = title,
                            categoryName = obj["categoryName"]?.jsonPrimitive?.contentOrNull ?: "Focus",
                            notes = obj["notes"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        )
                    }
                    if (slots.isNotEmpty()) {
                        repository.replaceScheduleForDate(targetEpoch, slots)
                        openPlanner = true
                        confirmations.add("Created an editable ${slots.size}-slot schedule in Daily Planner.")
                    }
                }
            }
        }

        val combined = buildString {
            if (baseReply.isNotBlank()) append(baseReply.trim())
            if (confirmations.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(confirmations.joinToString("\n\n"))
            }
        }.ifBlank { "Done!" }

        return ExecutionOutcome(
            replyText = combined,
            actionTag = calls.firstOrNull()?.name,
            undoPayload = lastUndo,
            navigateToPlanner = openPlanner,
            navigateToTimer = openTimer
        )
    }

    suspend fun undoAction(payload: UndoPayload): String {
        return when (payload.type) {
            "CREATED_TASKS" -> {
                repository.deleteTasksByIds(payload.taskIds)
                "Undid creation of ${payload.taskIds.size} task(s)."
            }
            "TOGGLED_TASK" -> {
                payload.taskIds.forEach { id ->
                    val task = repository.getTaskById(id)
                    if (task != null && task.isCompleted != payload.previousCompleted) {
                        repository.toggleTaskCompletion(task)
                    }
                }
                "Restored task completion status."
            }
            "RESTORE_TASK" -> {
                val snap = payload.snapshotTask
                if (snap != null) {
                    repository.upsertTask(snap)
                    "Restored \"${snap.title}\"."
                } else {
                    "Nothing to restore."
                }
            }
            else -> "Nothing to undo."
        }
    }

    private suspend fun buildStatsSummary(period: String): String {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val startEpoch = if (period.equals("TODAY", ignoreCase = true)) todayEpoch else today.minusDays(6).toEpochDay()
        val tasks = repository.getAllTasksOnce().filter { it.dueDateEpochDay in startEpoch..todayEpoch }
        val completed = tasks.count { it.isCompleted }
        val sessions = repository.getAllSessionsOnce().filter { it.dateEpochDay in startEpoch..todayEpoch }
        val focusMins = sessions.sumOf { it.durationSeconds } / 60
        val label = if (period.equals("TODAY", ignoreCase = true)) "Today" else "This Week"
        return "$label's Stats:\n• Tasks completed: $completed / ${tasks.size}\n• Deep focus time: $focusMins min (${sessions.size} sessions)"
    }

    companion object {
        fun parsePriority(value: String?): TaskPriority {
            return when (value?.lowercase()) {
                "high", "urgent" -> TaskPriority.HIGH
                "low" -> TaskPriority.LOW
                else -> TaskPriority.MEDIUM
            }
        }
    }
}
