import express from 'express';
import cors from 'cors';
import { GoogleGenAI } from '@google/genai';

const app = express();
app.use(cors());
app.use(express.json({ limit: '1mb' }));

const PORT = process.env.PORT || 8080;
const GEMINI_MODEL = process.env.GEMINI_MODEL || 'gemini-4-hydrogen';

const KIKI_TOOLS = [
  {
    type: 'function',
    name: 'create_task',
    description: 'Create one or more tasks in the user task list.',
    parameters: {
      type: 'object',
      properties: {
        tasks: {
          type: 'array',
          description: 'List of tasks to create.',
          items: {
            type: 'object',
            properties: {
              title: { type: 'string' },
              description: { type: 'string' },
              categoryName: { type: 'string', description: 'e.g. Study, Work, Personal, Health' },
              priority: { type: 'string', enum: ['HIGH', 'MEDIUM', 'LOW'] },
              dayOffset: { type: 'integer', description: '0 for today, 1 for tomorrow, etc.' },
              estimatedMinutes: { type: 'integer' },
              reminderHour: { type: 'integer' },
              reminderMinute: { type: 'integer' }
            },
            required: ['title']
          }
        }
      },
      required: ['tasks']
    }
  },
  {
    type: 'function',
    name: 'update_task',
    description: 'Update an existing task title, priority, due date offset, or category.',
    parameters: {
      type: 'object',
      properties: {
        query: { type: 'string', description: 'Existing task title or substring to match.' },
        newTitle: { type: 'string' },
        dayOffset: { type: 'integer', description: 'New due date offset from today (0=today, 1=tomorrow).' },
        priority: { type: 'string', enum: ['HIGH', 'MEDIUM', 'LOW'] },
        categoryName: { type: 'string' },
        estimatedMinutes: { type: 'integer' }
      },
      required: ['query']
    }
  },
  {
    type: 'function',
    name: 'delete_task',
    description: 'Delete a task matching the query.',
    parameters: {
      type: 'object',
      properties: {
        query: { type: 'string', description: 'Task title or substring to delete.' }
      },
      required: ['query']
    }
  },
  {
    type: 'function',
    name: 'complete_task',
    description: 'Mark a pending task as completed.',
    parameters: {
      type: 'object',
      properties: {
        query: { type: 'string', description: 'Task title or substring to mark completed.' }
      },
      required: ['query']
    }
  },
  {
    type: 'function',
    name: 'list_tasks',
    description: 'List tasks filtered by status or view.',
    parameters: {
      type: 'object',
      properties: {
        filter: { type: 'string', enum: ['TODAY', 'UPCOMING', 'ALL', 'COMPLETED', 'OVERDUE'] }
      },
      required: ['filter']
    }
  },
  {
    type: 'function',
    name: 'search_tasks',
    description: 'Search tasks by keyword.',
    parameters: {
      type: 'object',
      properties: {
        query: { type: 'string' }
      },
      required: ['query']
    }
  },
  {
    type: 'function',
    name: 'create_recurring_task',
    description: 'Create a recurring task or daily routine.',
    parameters: {
      type: 'object',
      properties: {
        title: { type: 'string' },
        recurrence: { type: 'string', enum: ['DAILY', 'WEEKDAYS', 'WEEKLY'] },
        categoryName: { type: 'string' },
        priority: { type: 'string', enum: ['HIGH', 'MEDIUM', 'LOW'] },
        isRoutine: { type: 'boolean' }
      },
      required: ['title', 'recurrence']
    }
  },
  {
    type: 'function',
    name: 'start_focus_session',
    description: 'Start a focus or Pomodoro countdown timer.',
    parameters: {
      type: 'object',
      properties: {
        minutes: { type: 'integer', description: 'Duration in minutes, e.g. 25 or 45.' },
        label: { type: 'string', description: 'Subject or task label.' }
      },
      required: ['minutes']
    }
  },
  {
    type: 'function',
    name: 'pause_focus_session',
    description: 'Pause the currently running focus timer.',
    parameters: {
      type: 'object',
      properties: {}
    }
  },
  {
    type: 'function',
    name: 'get_productivity_statistics',
    description: 'Get task completion and focus time statistics for today or this week.',
    parameters: {
      type: 'object',
      properties: {
        period: { type: 'string', enum: ['TODAY', 'WEEK'] }
      },
      required: ['period']
    }
  },
  {
    type: 'function',
    name: 'create_daily_schedule',
    description: 'Generate an editable time-blocked daily schedule based on pending tasks and available time.',
    parameters: {
      type: 'object',
      properties: {
        dayOffset: { type: 'integer', description: '0 for today, 1 for tomorrow.' },
        slots: {
          type: 'array',
          items: {
            type: 'object',
            properties: {
              startTime: { type: 'string', description: 'HH:mm e.g. 09:00' },
              endTime: { type: 'string', description: 'HH:mm e.g. 09:45' },
              title: { type: 'string' },
              categoryName: { type: 'string' },
              notes: { type: 'string' }
            },
            required: ['startTime', 'endTime', 'title']
          }
        }
      },
      required: ['dayOffset', 'slots']
    }
  }
];

app.get('/health', (_req, res) => {
  res.json({
    ok: true,
    configured: Boolean(process.env.GEMINI_API_KEY),
    model: GEMINI_MODEL
  });
});

app.post('/api/kiki/chat', async (req, res) => {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return res.status(503).json({
      error: 'GEMINI_API_KEY is not configured on the server.'
    });
  }

  try {
    const {
      message = '',
      todayDate = new Date().toISOString().slice(0, 10),
      tasks = [],
      focusMinutesToday = 0,
      previousInteractionId = null
    } = req.body || {};

    if (!String(message).trim()) {
      return res.status(400).json({ error: 'Message cannot be empty.' });
    }

    const ai = new GoogleGenAI({ apiKey });

    const systemInstruction = [
      'You are Kiki, a warm, intelligent, concise personal productivity assistant.',
      'Tagline: "Make today count."',
      `Today's date is ${todayDate}. Focus minutes completed today: ${focusMinutesToday}.`,
      `Current user tasks JSON: ${JSON.stringify(tasks.slice(0, 30))}`,
      'Rules:',
      '1. For casual conversation (greetings, thanks, study advice), reply naturally without calling task tools.',
      '2. When the user asks to create, update, complete, delete, list, search, schedule tasks, start/pause a timer, or view productivity stats, ALWAYS call the matching tool(s).',
      '3. When asked to organize the day or build a schedule (for today or tomorrow), call create_daily_schedule with realistic time blocks and short breaks.',
      '4. If a request is ambiguous (e.g., unclear which task to delete), ask a short clarification question instead of guessing.',
      '5. Never claim an action succeeded unless you actually emitted the corresponding function call.'
    ].join('\n');

    const payload = {
      model: GEMINI_MODEL,
      input: String(message),
      system_instruction: systemInstruction,
      tools: KIKI_TOOLS
    };
    if (previousInteractionId) {
      payload.previous_interaction_id = previousInteractionId;
    }

    const interaction = await ai.interactions.create(payload);

    const functionCalls = [];
    const textParts = [];

    for (const step of interaction.steps || []) {
      if (step.type === 'function_call') {
        functionCalls.push({
          id: step.id || '',
          name: step.name,
          arguments: step.arguments || {}
        });
      } else if (step.type === 'model_output') {
        for (const item of step.content || []) {
          if (item.type === 'text' && item.text) {
            textParts.push(item.text);
          }
        }
      }
    }

    const reply = (interaction.output_text || textParts.join('\n')).trim();

    return res.json({
      reply,
      functionCalls,
      interactionId: interaction.id || null
    });
  } catch (err) {
    console.error('Kiki AI backend error:', err?.message || err);
    return res.status(502).json({
      error: err?.message || 'Failed to communicate with Gemini API.'
    });
  }
});

app.listen(PORT, () => {
  console.log(`Kiki AI backend listening on port ${PORT} using model ${GEMINI_MODEL}`);
});
