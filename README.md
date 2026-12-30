# Kiki — Calm Pastel Productivity & Handwritten Planner

Kiki is a native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room**, and **DataStore**.

## Modules
- **Dashboard**: Greeting, daily progress ring, pending tasks, upcoming reminders, focus timer card, Kiki AI shortcut, and 7-day productivity history.
- **To-Do List**: Add, edit, delete, complete tasks with categories, priorities, due dates, reminders, recurrence (daily/weekdays/weekly), search, and filters.
- **Focus & Time**: Pomodoro timer, custom countdown, stopwatch with laps, study session history, event countdowns, and day counter between dates.
- **My Handwritten Planner**: Convert today's, tomorrow's, weekly, or selected tasks (or custom/dictated text) into realistic handwritten notebook pages with 5 handwriting fonts, ruled/grid/plain paper templates, ink & checkbox customization, live preview, and PDF/PNG export & sharing.
- **Kiki AI Assistant**: Conversational assistant supporting secure server-side Gemini function calling (no hardcoded API keys in the APK) plus an Offline Command Mode for local task, timer, and handwriting commands with Undo support.
- **Settings**: Light/Dark/System theme, notification preferences, handwriting defaults, AI server configuration, JSON backup/export & import, and privacy controls.

## Server-Side AI Endpoint Contract
Configure your endpoint URL in **Settings → Kiki AI Backend**. Kiki sends a `POST` request with:
```json
{
  "message": "Kiki, make my to-do list for today...",
  "todayDate": "2026-12-30",
  "pendingTasks": ["Science - Lecture 1 (Study)"]
}
```
And expects:
```json
{
  "reply": "I've added your tasks for today!",
  "functionCalls": [
    {
      "name": "create_tasks",
      "arguments": {
        "dayOffset": 0,
        "tasks": [
          { "title": "Science - Lecture 1", "category": "STUDY", "priority": "MEDIUM" }
        ]
      }
    }
  ]
}
```
