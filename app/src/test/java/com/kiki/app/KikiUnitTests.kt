package com.kiki.app

import com.kiki.app.ai.KikiCommandExecutor
import com.kiki.app.data.model.TaskCategory
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.ui.timer.TimerUiState
import com.kiki.app.ui.timer.formatDurationHuman
import com.kiki.app.ui.timer.formatSeconds
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class KikiUnitTests {

    @Test
    fun greeting_isNotTreatedAsTask() {
        org.junit.Assert.assertTrue(KikiCommandExecutor.isGreeting("hii"))
        org.junit.Assert.assertTrue(KikiCommandExecutor.isGreeting("hello"))
        org.junit.Assert.assertFalse(KikiCommandExecutor.hasTaskCreationIntent("hii"))
        org.junit.Assert.assertTrue(
            KikiCommandExecutor.hasTaskCreationIntent("make my to-do list for today. science 2 lectures")
        )
    }

    @Test
    fun extractTasks_parsesKikiPromptCorrectly() {
        val input = "Kiki, make my to-do list for today. Science two lectures, Maths question practice and SST revision."
        val tasks = KikiCommandExecutor.extractTasksFromNaturalLanguage(input)
        assertEquals(
            listOf(
                "Science - Lecture 1",
                "Science - Lecture 2",
                "Maths question practice",
                "SST revision"
            ),
            tasks
        )
    }

    @Test
    fun parseCategory_detectsStudyAndWellness() {
        assertEquals(TaskCategory.STUDY, KikiCommandExecutor.parseCategory("Science - Lecture 1"))
        assertEquals(TaskCategory.STUDY, KikiCommandExecutor.parseCategory("Maths question practice"))
        assertEquals(TaskCategory.WELLNESS, KikiCommandExecutor.parseCategory("Morning yoga"))
        assertEquals(TaskCategory.WORK, KikiCommandExecutor.parseCategory("Team meeting notes"))
    }

    @Test
    fun parsePriority_defaultsToMedium() {
        assertEquals(TaskPriority.HIGH, KikiCommandExecutor.parsePriority("high"))
        assertEquals(TaskPriority.LOW, KikiCommandExecutor.parsePriority("low"))
        assertEquals(TaskPriority.MEDIUM, KikiCommandExecutor.parsePriority(null))
    }

    @Test
    fun timerDateDiff_calculatesDaysWeeksAndWeekdays() {
        val start = LocalDate.of(2026, 12, 28) // Monday
        val end = LocalDate.of(2027, 1, 4) // Next Monday (7 days, 5 weekdays)
        val state = TimerUiState(
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = end.toEpochDay()
        )
        assertEquals(7L, state.dateDiff.totalDays)
        assertEquals(1L, state.dateDiff.weeks)
        assertEquals(0L, state.dateDiff.remainingDays)
        assertEquals(5L, state.dateDiff.weekdays)
    }

    @Test
    fun formatHelpers_formatTimesCleanly() {
        assertEquals("45:00", formatSeconds(45 * 60))
        assertEquals("01:05:09", formatSeconds(3600 + 309))
        assertEquals("45m", formatDurationHuman(45 * 60))
        assertEquals("1h 15m", formatDurationHuman(75 * 60))
    }
}
