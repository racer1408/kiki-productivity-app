package com.kiki.app.ai

import com.kiki.app.data.model.HandwritingSource
import com.kiki.app.data.model.TaskCategory
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalTime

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
        onPrepareHandwriting: (source: HandwritingSource, customText: String, heading: String?) -> Unit
    ): ExecutionOutcome {
        val confirmations = mutableListOf<String>()
        val createdIds = mutableListOf<Long>()
        var lastUndo: UndoPayload? = null
        var openHandwriting = false
        var openTimer = false

        for (call in calls) {
            when (call.name) {
                "create_tasks" -> {
                    val items = call.arguments["tasks"]?.jsonArray ?: JsonArray(emptyList())
                    val dayOffset = call.arguments["dayOffset"]?.jsonPrimitive?.intOrNull ?: 0
                    val targetDay = LocalDate.now().plusDays(dayOffset.toLong()).toEpochDay()
                    val toInsert = items.mapNotNull { el ->
                        val obj = el.jsonObject
                        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim()
                        if (title.isNullOrBlank()) null else {
                            val cat = parseCategory(obj["category"]?.jsonPrimitive?.contentOrNull ?: title)
                            val prio = parsePriority(obj["priority"]?.jsonPrimitive?.contentOrNull)
                            val remH = obj["reminderHour"]?.jsonPrimitive?.intOrNull
                            val remM = obj["reminderMinute"]?.jsonPrimitive?.intOrNull
                            TaskEntity(
                                title = title,
                                category = cat,
                                priority = prio,
                                dueDateEpochDay = targetDay,
                                reminderHour = remH,
                                reminderMinute = remM
                            )
                        }
                    }
                    if (toInsert.isNotEmpty()) {
                        val ids = repository.insertTasks(toInsert)
                        createdIds.addAll(ids)
                        ids.zip(toInsert).forEach { (id, t) ->
                            reminderScheduler.scheduleTaskReminder(t.copy(id = id), leadMinutes, notificationsEnabled)
                        }
                        confirmations.add("Added ${toInsert.size} task(s): ${toInsert.joinToString(", ") { it.title }}")
                        lastUndo = UndoPayload(type = "CREATED_TASKS", taskIds = createdIds)
                    }
                }

                "list_pending_tasks" -> {
                    val pending = repository.getAllTasksOnce().filter { !it.isCompleted }
                    if (pending.isEmpty()) {
                        confirmations.add("You have no pending tasks right now!")
                    } else {
                        val listText = pending.take(10).joinToString("\n") { "• ${it.title} (${it.category.label})" }
                        confirmations.add("Pending tasks (${pending.size}):\n$listText")
                    }
                }

                "complete_task" -> {
                    val query = call.arguments["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val match = repository.getAllTasksOnce()
                        .firstOrNull { !it.isCompleted && it.title.contains(query, ignoreCase = true) }
                    if (match != null) {
                        val prev = match.isCompleted
                        repository.toggleTaskCompletion(match)
                        reminderScheduler.cancelTaskReminder(match.id)
                        confirmations.add("Marked \"${match.title}\" as completed.")
                        lastUndo = UndoPayload(
                            type = "TOGGLED_TASK",
                            taskIds = listOf(match.id),
                            previousCompleted = prev
                        )
                    } else {
                        confirmations.add("Couldn't find a pending task matching \"$query\".")
                    }
                }

                "start_timer" -> {
                    val mins = call.arguments["minutes"]?.jsonPrimitive?.intOrNull ?: 25
                    val label = call.arguments["label"]?.jsonPrimitive?.contentOrNull ?: "Kiki Focus"
                    onStartTimer(mins, label)
                    openTimer = true
                    confirmations.add("Started a $mins-minute timer for $label.")
                }

                "convert_to_handwriting" -> {
                    val scope = call.arguments["scope"]?.jsonPrimitive?.contentOrNull ?: "today"
                    val custom = call.arguments["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val source = when (scope.lowercase()) {
                        "tomorrow" -> HandwritingSource.TOMORROW_TASKS
                        "week", "weekly" -> HandwritingSource.WEEKLY_TASKS
                        "custom" -> HandwritingSource.CUSTOM_TEXT
                        else -> HandwritingSource.TODAY_TASKS
                    }
                    onPrepareHandwriting(source, custom, "My Handwritten Planner")
                    openHandwriting = true
                    confirmations.add("Opened Handwritten Notes with your ${source.label.lowercase()}.")
                }

                "summarize_productivity" -> {
                    confirmations.add(buildProductivitySummary())
                }
            }
        }

        val combined = buildString {
            if (baseReply.isNotBlank()) append(baseReply.trim())
            if (confirmations.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(confirmations.joinToString("\n"))
            }
        }.ifBlank { "Done!" }

        return ExecutionOutcome(
            replyText = combined,
            actionTag = calls.firstOrNull()?.name,
            undoPayload = lastUndo,
            navigateToHandwriting = openHandwriting,
            navigateToTimer = openTimer
        )
    }

    suspend fun executeOfflineCommand(
        rawInput: String,
        notificationsEnabled: Boolean,
        leadMinutes: Int,
        onStartTimer: (minutes: Int, label: String) -> Unit,
        onPrepareHandwriting: (source: HandwritingSource, customText: String, heading: String?) -> Unit
    ): ExecutionOutcome {
        val text = rawInput.trim()
        val lower = text.lowercase()
            .replace(Regex("[^a-z0-9\\s:,.-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // 1. Conversational Greetings
        if (isGreeting(lower)) {
            val timeGreeting = when (LocalTime.now().hour) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Hey there"
            }
            val pendingCount = repository.getAllTasksOnce().count { !it.isCompleted }
            val hint = if (pendingCount > 0) {
                "You have $pendingCount pending task${if (pendingCount == 1) "" else "s"} today. Want to see them, start a focus timer, or turn them into handwritten notes?"
            } else {
                "Your list is clear! Tell me what you want to get done today, or ask me to start a study timer."
            }
            return ExecutionOutcome(
                replyText = "$timeGreeting! I'm Kiki, your study & productivity companion. $hint",
                actionTag = null
            )
        }

        // 2. Small talk, identity, help, gratitude
        if (lower in listOf("how are you", "how r u", "hru", "whats up", "what's up", "sup")) {
            return ExecutionOutcome(
                replyText = "I'm doing great and ready to help you stay calm and focused! What are we working on today?",
                actionTag = null
            )
        }

        if (lower.contains("who are you") || lower.contains("what can you do") || lower == "help") {
            return ExecutionOutcome(
                replyText = "I'm Kiki! Here is what I can do for you right now:\n" +
                    "• Add tasks: \"Add Science 2 lectures and Maths practice\"\n" +
                    "• Check tasks: \"Show my pending tasks\"\n" +
                    "• Finish tasks: \"Complete Science lecture\"\n" +
                    "• Start a timer: \"Start a 45 minute timer\"\n" +
                    "• Handwrite: \"Convert my to-do list into handwritten notes\"\n" +
                    "• Recap: \"Summarise today's productivity\"",
                actionTag = null
            )
        }

        if (lower in listOf("thanks", "thank you", "thx", "ty", "ok", "okay", "cool", "nice", "great", "awesome", "bye", "good night")) {
            val reply = when {
                lower.contains("bye") || lower.contains("night") -> "Take care and rest well! I'll keep your tasks safe right here."
                lower.contains("thank") || lower.contains("thx") || lower == "ty" -> "You're so welcome! Let me know whenever you need anything else."
                else -> "Got it! Just tell me whenever you want to add a task, start a timer, or write notes."
            }
            return ExecutionOutcome(replyText = reply, actionTag = null)
        }

        if (lower.contains("motivat") || lower.contains("tired") || lower.contains("can't focus") || lower.contains("cant focus") || lower.contains("stressed") || lower.contains("study tip")) {
            return ExecutionOutcome(
                replyText = "Take a slow breath — you don't have to finish everything at once. Try just 15 or 25 minutes on one small task. Say \"Start a 25 minute timer\" whenever you're ready!",
                actionTag = null
            )
        }

        // 3. Convert to handwritten notes
        if (lower.contains("handwritten") || lower.contains("handwriting") || lower.contains("handwrite")) {
            val isTaskConversion = lower.contains("to-do") || lower.contains("todo") ||
                lower.contains("task") || lower.contains("list") || lower.contains("planner")
            return if (isTaskConversion) {
                val source = when {
                    lower.contains("tomorrow") -> HandwritingSource.TOMORROW_TASKS
                    lower.contains("week") -> HandwritingSource.WEEKLY_TASKS
                    else -> HandwritingSource.TODAY_TASKS
                }
                val matching = repository.getAllTasksOnce().filter {
                    val today = LocalDate.now().toEpochDay()
                    when (source) {
                        HandwritingSource.TODAY_TASKS -> it.dueDateEpochDay <= today
                        HandwritingSource.TOMORROW_TASKS -> it.dueDateEpochDay == today + 1
                        HandwritingSource.WEEKLY_TASKS -> it.dueDateEpochDay in today..(today + 6)
                        else -> true
                    }
                }
                onPrepareHandwriting(source, "", "My Handwritten Planner")
                ExecutionOutcome(
                    replyText = "Done! Converted ${matching.size} task(s) from ${source.label} into Handwritten Notes with hand-sketched checkboxes.",
                    actionTag = "convert_to_handwriting",
                    navigateToHandwriting = true
                )
            } else {
                val extracted = text
                    .replace(Regex("(?i).*convert( this text)? into handwritten notes:?\\s*"), "")
                    .ifBlank { text }
                onPrepareHandwriting(HandwritingSource.CUSTOM_TEXT, extracted, "Handwritten Note")
                ExecutionOutcome(
                    replyText = "Converted your text into Handwritten Notes. Opening preview!",
                    actionTag = "convert_to_handwriting",
                    navigateToHandwriting = true
                )
            }
        }

        // 4. Start timer
        if (lower.contains("timer") || lower.contains("pomodoro") || lower.contains("focus session")) {
            val mins = Regex("(\\d+)\\s*-?\\s*(minute|min|m\\b)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 25
            onStartTimer(mins, "Kiki Focus ($mins min)")
            return ExecutionOutcome(
                replyText = "Started a $mins-minute focus timer for you. You've got this!",
                actionTag = "start_timer",
                navigateToTimer = true
            )
        }

        // 5. Summarise productivity
        if (lower.contains("summar") || lower.contains("productivity") || lower.contains("progress") || lower.contains("how did i do")) {
            return ExecutionOutcome(
                replyText = buildProductivitySummary(),
                actionTag = "summarize_productivity"
            )
        }

        // 6. Show pending tasks
        if (lower.contains("pending") || lower.contains("show my tasks") || lower.contains("my to do") || lower.contains("my todo") || lower.contains("what are my tasks") || lower == "tasks") {
            val pending = repository.getAllTasksOnce().filter { !it.isCompleted }
            val reply = if (pending.isEmpty()) {
                "You have no pending tasks right now. Enjoy your calm day!"
            } else {
                "Here are your ${pending.size} pending task(s):\n" +
                    pending.take(12).joinToString("\n") { "• ${it.title} [${it.category.label}]" }
            }
            return ExecutionOutcome(replyText = reply, actionTag = "list_pending_tasks")
        }

        // 7. Complete a task
        if (lower.startsWith("complete") || lower.startsWith("mark ") || lower.startsWith("finish ") || lower.startsWith("done ")) {
            val query = text
                .replace(Regex("(?i)^(kiki,?\\s*)?(complete|mark|finish|done)\\s+(my\\s+)?"), "")
                .replace(Regex("(?i)\\s+as\\s+(done|completed)$"), "")
                .trim()
            val match = repository.getAllTasksOnce()
                .firstOrNull { !it.isCompleted && it.title.contains(query, ignoreCase = true) }
            return if (match != null) {
                repository.toggleTaskCompletion(match)
                reminderScheduler.cancelTaskReminder(match.id)
                ExecutionOutcome(
                    replyText = "Nice work! Marked \"${match.title}\" as completed.",
                    actionTag = "complete_task",
                    undoPayload = UndoPayload("TOGGLED_TASK", listOf(match.id), previousCompleted = false)
                )
            } else {
                ExecutionOutcome(
                    replyText = "I couldn't find a pending task matching \"$query\". Say \"Show my pending tasks\" to check your list.",
                    actionTag = null
                )
            }
        }

        // 8. Delete / remove a task
        if (lower.startsWith("delete ") || lower.startsWith("remove ")) {
            if (lower.contains("completed")) {
                repository.deleteCompletedTasks()
                return ExecutionOutcome(
                    replyText = "Cleared all completed tasks from your list.",
                    actionTag = "delete_completed"
                )
            }
            val query = text.replace(Regex("(?i)^(delete|remove)\\s+(my\\s+|task\\s+)?"), "").trim()
            val match = repository.getAllTasksOnce().firstOrNull { it.title.contains(query, ignoreCase = true) }
            return if (match != null) {
                repository.deleteTask(match)
                reminderScheduler.cancelTaskReminder(match.id)
                ExecutionOutcome(
                    replyText = "Deleted \"${match.title}\" from your tasks.",
                    actionTag = "delete_task"
                )
            } else {
                ExecutionOutcome(
                    replyText = "I couldn't find a task matching \"$query\".",
                    actionTag = null
                )
            }
        }

        // 9. Create tomorrow's reminders
        if (lower.contains("tomorrow") && lower.contains("reminder")) {
            val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
            val tasks = listOf(
                TaskEntity(
                    title = "Morning study check-in",
                    category = TaskCategory.STUDY,
                    priority = TaskPriority.MEDIUM,
                    dueDateEpochDay = tomorrow,
                    reminderHour = 9,
                    reminderMinute = 0
                ),
                TaskEntity(
                    title = "Evening revision review",
                    category = TaskCategory.STUDY,
                    priority = TaskPriority.MEDIUM,
                    dueDateEpochDay = tomorrow,
                    reminderHour = 18,
                    reminderMinute = 0
                )
            )
            val ids = repository.insertTasks(tasks)
            ids.zip(tasks).forEach { (id, t) ->
                reminderScheduler.scheduleTaskReminder(t.copy(id = id), leadMinutes, notificationsEnabled)
            }
            return ExecutionOutcome(
                replyText = "Created tomorrow's reminders at 09:00 and 18:00 and saved them to your To-Do list.",
                actionTag = "create_reminders",
                undoPayload = UndoPayload("CREATED_TASKS", ids)
            )
        }

        // 10. Explicit task creation intent ONLY (do NOT turn random chat into tasks!)
        if (hasTaskCreationIntent(lower)) {
            val extracted = extractTasksFromNaturalLanguage(text)
            if (extracted.isNotEmpty()) {
                val dayOffset = if (lower.contains("tomorrow")) 1 else 0
                val due = LocalDate.now().plusDays(dayOffset.toLong()).toEpochDay()
                val entities = extracted.map { title ->
                    TaskEntity(
                        title = title,
                        category = parseCategory(title),
                        priority = TaskPriority.MEDIUM,
                        dueDateEpochDay = due
                    )
                }
                val ids = repository.insertTasks(entities)
                return ExecutionOutcome(
                    replyText = "Added ${entities.size} task(s) to your ${if (dayOffset == 1) "tomorrow" else "today"} list:\n" +
                        entities.joinToString("\n") { "• ${it.title} (${it.category.label})" },
                    actionTag = "create_tasks",
                    undoPayload = UndoPayload("CREATED_TASKS", ids)
                )
            }
        }

        // 11. Friendly conversational fallback (never creates bogus tasks)
        return ExecutionOutcome(
            replyText = "I'm here! If you'd like me to add that as a task, say \"Add ${text}\" — or ask me to show your tasks, start a timer, or handwrite your to-do list.",
            actionTag = null
        )
    }

    suspend fun undoAction(payload: UndoPayload): String {
        return when (payload.type) {
            "CREATED_TASKS" -> {
                payload.taskIds.forEach { repository.deleteTaskById(it) }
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
            else -> "Nothing to undo."
        }
    }

    private suspend fun buildProductivitySummary(): String {
        val today = LocalDate.now().toEpochDay()
        val tasks = repository.getAllTasksOnce()
        val todayTasks = tasks.filter { it.dueDateEpochDay == today }
        val completedToday = todayTasks.count { it.isCompleted }
        val pendingTotal = tasks.count { !it.isCompleted }
        return "Today's Productivity Summary:\n" +
            "• Completed today: $completedToday of ${todayTasks.size} task(s)\n" +
            "• Total pending tasks: $pendingTotal\n" +
            "Keep going at your own calm pace!"
    }

    companion object {
        private val GREETING_SET = setOf(
            "hi", "hii", "hiii", "hey", "heyy", "hello", "helloo", "hola",
            "namaste", "good morning", "good afternoon", "good evening", "yo", "kiki"
        )

        fun isGreeting(lower: String): Boolean {
            if (lower in GREETING_SET) return true
            return lower.startsWith("hi ") || lower.startsWith("hey ") || lower.startsWith("hello ")
        }

        fun hasTaskCreationIntent(lower: String): Boolean {
            val triggers = listOf(
                "make my to-do", "make my todo", "make today", "create task", "add task",
                "add ", "remind me", "i need to ", "i have to ", "plan ", "to-do list", "todo list"
            )
            if (triggers.any { lower.contains(it) }) return true
            // Also detect comma-separated lists like "Science 2 lectures, Maths practice"
            return lower.contains(",") && lower.length > 10
        }

        fun extractTasksFromNaturalLanguage(raw: String): List<String> {
            val cleaned = raw
                .replace(Regex("(?i)^(hey\\s+)?kiki[,:]?\\s*"), "")
                .replace(Regex("(?i)^(please\\s+)?(make|create|add|build|set|plan)\\s+(my\\s+)?(to-?do\\s+list|tasks?)\\s*(for\\s+(today|tomorrow))?[.:]?\\s*"), "")
                .replace(Regex("(?i)^(add|remind me to|i need to|i have to)\\s+"), "")
                .trim()

            if (cleaned.isBlank()) return emptyList()

            val parts = cleaned
                .split(Regex("[,;\\n]|\\band\\b", RegexOption.IGNORE_CASE))
                .map { it.trim().trimEnd('.') }
                .filter { it.isNotBlank() }

            val expanded = mutableListOf<String>()
            for (part in parts) {
                val twoMatch = Regex("(?i)^(.+?)\\s+(two|2)\\s+(lectures?|chapters?|sessions?)$").find(part)
                if (twoMatch != null) {
                    val subject = twoMatch.groupValues[1].trim()
                    val unit = twoMatch.groupValues[3].trim().removeSuffix("s").replaceFirstChar { it.uppercase() }
                    expanded.add("$subject - $unit 1")
                    expanded.add("$subject - $unit 2")
                } else {
                    expanded.add(part.replaceFirstChar { it.uppercase() })
                }
            }
            return expanded
        }

        fun parseCategory(text: String): TaskCategory {
            val lower = text.lowercase()
            return when {
                lower.contains("science") || lower.contains("math") || lower.contains("sst") ||
                    lower.contains("study") || lower.contains("lecture") || lower.contains("revision") ||
                    lower.contains("exam") -> TaskCategory.STUDY
                lower.contains("work") || lower.contains("meeting") || lower.contains("report") -> TaskCategory.WORK
                lower.contains("yoga") || lower.contains("walk") || lower.contains("water") ||
                    lower.contains("sleep") || lower.contains("meditat") -> TaskCategory.WELLNESS
                lower.contains("draw") || lower.contains("paint") || lower.contains("journal") ||
                    lower.contains("design") -> TaskCategory.CREATIVE
                lower.contains("clean") || lower.contains("laundry") || lower.contains("grocer") -> TaskCategory.CHORES
                else -> TaskCategory.PERSONAL
            }
        }

        fun parsePriority(value: String?): TaskPriority {
            return when (value?.lowercase()) {
                "high", "urgent" -> TaskPriority.HIGH
                "low" -> TaskPriority.LOW
                else -> TaskPriority.MEDIUM
            }
        }
    }
}
