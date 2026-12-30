# Kiki 2.0 — Make today count.

Kiki is an AI-powered personal productivity assistant for Android, built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room**, **DataStore**, and a **Node.js + `@google/genai` backend**.

## Core Modules
- **Home Dashboard:** Personalised greeting, current date, animated daily task progress ring, tasks remaining, Quick Add, today's priorities, upcoming deadlines, focus timer shortcut, daily summary, and Kiki AI / Daily Planner entry points.
- **Advanced To-Do Management:** Today, Upcoming, All, Completed, and Overdue views; custom categories; priorities; due dates & reminders; subtasks with progress bars; recurring tasks & daily routines with streaks; manual ordering; search, filter, sort; and bulk actions.
- **Focus Timer:** Pomodoro (with short & long breaks), custom countdown, stopwatch with laps, task-linked focus sessions, full-screen distraction-free mode, completion prompt, and session history.
- **Intelligent Daily Planner:** Gemini-powered time-blocked schedules for today or tomorrow with editable time slots, regeneration, and save/accept controls.
- **Productivity Analytics (Insights):** Tasks completed today, weekly completion rate, weekly focus time, 7-day activity chart, and completion/focus history.
- **Kiki Gemini AI Assistant:** Secure server-side `@google/genai` Interactions API integration with 11 function-calling tools (`create_task`, `update_task`, `delete_task`, `complete_task`, `list_tasks`, `search_tasks`, `create_recurring_task`, `start_focus_session`, `pause_focus_session`, `get_productivity_statistics`, `create_daily_schedule`) and Undo support.
- **Personalisation:** Profile name, Light/Dark/System theme, 5 accent colour palettes, focus/break durations, reminder preferences, start-of-week, and home summary toggle.

## Backend Setup (`backend/`)
`GEMINI_API_KEY` is **never** hardcoded into the Android APK. Deploy `backend/` to Cloud Run or any Node.js 22 host:

```bash
cd backend
npm install
GEMINI_API_KEY="your-gemini-api-key" npm start
```

Or deploy to Google Cloud Run:
```bash
gcloud run deploy kiki-ai-backend \
  --source ./backend \
  --set-env-vars GEMINI_API_KEY="your-gemini-api-key" \
  --allow-unauthenticated
```

Then paste the deployed `https://...` URL into **Kiki AI** (or **Settings → Kiki Gemini AI**).

## PostgreSQL / Supabase Schema
See [`supabase/schema.sql`](supabase/schema.sql) for the full relational schema with Row Level Security (RLS) policies.
