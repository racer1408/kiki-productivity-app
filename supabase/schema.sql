-- Kiki 2.0 PostgreSQL / Supabase Schema with Row Level Security (RLS)

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'Friend',
  theme_mode text not null default 'LIGHT',
  accent_palette text not null default 'ROSE',
  default_focus_minutes int not null default 25,
  short_break_minutes int not null default 5,
  long_break_minutes int not null default 15,
  week_start_day text not null default 'MONDAY',
  updated_at timestamptz not null default now()
);

create table if not exists public.categories (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  color_index int not null default 0
);

create table if not exists public.tasks (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  description text not null default '',
  category_name text not null default 'Personal',
  priority text not null default 'MEDIUM',
  due_date date not null default current_date,
  recurrence text not null default 'NONE',
  is_routine boolean not null default false,
  streak_count int not null default 0,
  estimated_minutes int not null default 30,
  sort_order int not null default 0,
  is_completed boolean not null default false,
  completed_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.subtasks (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  task_id bigint not null references public.tasks(id) on delete cascade,
  title text not null,
  is_completed boolean not null default false,
  sort_order int not null default 0
);

create table if not exists public.focus_sessions (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  task_id bigint references public.tasks(id) on delete set null,
  label text not null,
  mode text not null,
  duration_seconds int not null,
  completed_at timestamptz not null default now()
);

create table if not exists public.schedule_slots (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  schedule_date date not null,
  start_time text not null,
  end_time text not null,
  task_id bigint references public.tasks(id) on delete set null,
  title text not null,
  category_name text not null default 'Focus',
  notes text not null default '',
  is_accepted boolean not null default false
);

alter table public.profiles enable row level security;
alter table public.categories enable row level security;
alter table public.tasks enable row level security;
alter table public.subtasks enable row level security;
alter table public.focus_sessions enable row level security;
alter table public.schedule_slots enable row level security;

create policy "Users manage own profile" on public.profiles for all using (auth.uid() = id);
create policy "Users manage own categories" on public.categories for all using (auth.uid() = user_id);
create policy "Users manage own tasks" on public.tasks for all using (auth.uid() = user_id);
create policy "Users manage own subtasks" on public.subtasks for all using (auth.uid() = user_id);
create policy "Users manage own focus sessions" on public.focus_sessions for all using (auth.uid() = user_id);
create policy "Users manage own schedule slots" on public.schedule_slots for all using (auth.uid() = user_id);
