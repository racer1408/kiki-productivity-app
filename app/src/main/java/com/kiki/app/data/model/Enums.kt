package com.kiki.app.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class TaskPriority(val label: String, val sortOrder: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2)
}

@Serializable
enum class RecurrenceType(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class AccentPalette(
    val label: String,
    val primaryLight: Long,
    val softLight: Long,
    val primaryDark: Long,
    val softDark: Long
) {
    ROSE("Rose", 0xFFD96B8C, 0xFFFCEBF0, 0xFFF39CB6, 0xFF3E222E),
    LAVENDER("Lavender", 0xFF7B68EE, 0xFFF0EEFF, 0xFFB8ADFF, 0xFF2B2545),
    OCEAN("Ocean", 0xFF3D85C6, 0xFFEAF3FC, 0xFF88BFF2, 0xFF1D3145),
    SAGE("Sage", 0xFF4A936E, 0xFFEBF6F0, 0xFF88CBA8, 0xFF1D3629),
    AMBER("Amber", 0xFFD4883B, 0xFFFDF3E7, 0xFFF2B978, 0xFF3C2B1A)
}

fun AccentPalette.primaryColor(isDark: Boolean): Color =
    Color(if (isDark) primaryDark else primaryLight)

fun AccentPalette.softColor(isDark: Boolean): Color =
    Color(if (isDark) softDark else softLight)

@Serializable
enum class TimerMode(val label: String) {
    POMODORO("Pomodoro"),
    COUNTDOWN("Timer"),
    STOPWATCH("Stopwatch")
}

enum class TaskViewFilter(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    ALL("All"),
    COMPLETED("Completed"),
    OVERDUE("Overdue")
}

enum class TaskSortOrder(val label: String) {
    MANUAL("Custom Order"),
    PRIORITY("Priority"),
    DUE_DATE("Due Date")
}

@Serializable
enum class WeekStartDay(val label: String) {
    MONDAY("Monday"),
    SUNDAY("Sunday")
}
