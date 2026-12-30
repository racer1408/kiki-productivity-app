package com.kiki.app

import com.kiki.app.ai.KikiAgentClient
import com.kiki.app.ai.KikiBackendRequest
import com.kiki.app.ai.KikiCommandExecutor
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.ui.timer.formatDurationHuman
import com.kiki.app.ui.timer.formatSeconds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KikiUnitTests {

    @Test
    fun parsePriority_mapsCorrectly() {
        assertEquals(TaskPriority.HIGH, KikiCommandExecutor.parsePriority("HIGH"))
        assertEquals(TaskPriority.HIGH, KikiCommandExecutor.parsePriority("urgent"))
        assertEquals(TaskPriority.LOW, KikiCommandExecutor.parsePriority("low"))
        assertEquals(TaskPriority.MEDIUM, KikiCommandExecutor.parsePriority(null))
    }

    @Test
    fun agentClient_rejectsInvalidUrl() = runTest {
        val client = KikiAgentClient()
        val result = client.sendToBackend(
            baseUrl = "not-a-url",
            requestPayload = KikiBackendRequest(
                message = "hi",
                todayDate = "2026-12-30",
                tasks = emptyList(),
                focusMinutesToday = 0
            )
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun formatHelpers_formatTimesCleanly() {
        assertEquals("45:00", formatSeconds(45 * 60))
        assertEquals("01:05:09", formatSeconds(3600 + 309))
        assertEquals("45m", formatDurationHuman(45 * 60))
        assertEquals("1h 15m", formatDurationHuman(75 * 60))
    }
}
