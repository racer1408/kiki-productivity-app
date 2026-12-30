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
enum class TaskCategory(val label: String) {
    STUDY("Study"),
    WORK("Work"),
    PERSONAL("Personal"),
    WELLNESS("Wellness"),
    CREATIVE("Creative"),
    CHORES("Chores")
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
    LIGHT("Light Cream"),
    DARK("Dark Velvet")
}

@Serializable
enum class TimerMode(val label: String) {
    POMODORO("Pomodoro"),
    COUNTDOWN("Countdown"),
    STOPWATCH("Stopwatch")
}

@Serializable
enum class HandwritingStyle(val label: String) {
    CAVEAT("Caveat Script"),
    PATRICK_HAND("Patrick Neat"),
    KALAM("Kalam Ballpoint"),
    INDIE_FLOWER("Indie Casual"),
    SHADOWS_INTO_LIGHT("Shadows Delicate")
}

@Serializable
enum class PaperTemplate(val label: String, val paperColorHex: Long, val lineColorHex: Long) {
    RULED_CREAM("Ruled Cream", 0xFFFFFDF7, 0xFFD9C6D2),
    GRID_LAVENDER("Grid Lavender", 0xFFF9F7FF, 0xFFD7CFF0),
    PLAIN_BLUSH("Plain Blush", 0xFFFFF7FA, 0xFFF0D4DF),
    RULED_SAGE("Ruled Sage", 0xFFF7FBF8, 0xFFC5DEC9)
}

@Serializable
enum class InkColor(val label: String, val colorHex: Long) {
    MIDNIGHT("Midnight Ink", 0xFF2B2438),
    PLUM("Plum Violet", 0xFF5D3A6A),
    NAVY("Navy Blue", 0xFF264673),
    ROSE("Roseberry", 0xFF9E3B63),
    SAGE("Forest Sage", 0xFF2E5C45)
}

@Serializable
enum class CheckboxStyle(val label: String, val uncheckedSymbol: String, val checkedSymbol: String) {
    SQUARE("Square", "☐", "☑"),
    CIRCLE("Circle", "○", "●"),
    HEART("Heart", "♡", "♥"),
    STAR("Star", "☆", "★"),
    DASH("Minimal", "—", "✓")
}

enum class HandwritingSource(val label: String) {
    TODAY_TASKS("Today's Tasks"),
    TOMORROW_TASKS("Tomorrow's Tasks"),
    WEEKLY_TASKS("Weekly List"),
    SELECTED_TASKS("Selected Tasks"),
    CUSTOM_TEXT("Custom Text")
}

enum class TaskViewFilter(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    WEEK("This Week"),
    ALL("All")
}

fun InkColor.toComposeColor(): Color = Color(colorHex)
fun PaperTemplate.toPaperColor(): Color = Color(paperColorHex)
fun PaperTemplate.toLineColor(): Color = Color(lineColorHex)
