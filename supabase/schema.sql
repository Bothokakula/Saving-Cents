-- Saving Cents — Supabase (PostgreSQL) schema
-- ---------------------------------------------------------------------------
-- Run this once in your Supabase project: Dashboard -> SQL Editor -> New query
-- -> paste -> Run. It creates the three tables the app mirrors its local Room
-- data into, and opens permissive Row Level Security policies suitable for a
-- coursework prototype that authenticates with the public anon key.
--
-- NOTE on security: because the app does not use Supabase Auth, these policies
-- allow the anon role to read/write rows. For a production app you would switch
-- to Supabase Auth and scope every policy to `auth.uid()`.
-- ---------------------------------------------------------------------------

create table if not exists public.categories (
    id         bigint primary key,
    owner      text not null,
    name       text not null,
    color_hex  text not null,
    created_at timestamptz not null default now()
);

create table if not exists public.expenses (
    id                  bigint primary key,
    owner               text not null,
    category_id         bigint not null,
    description         text not null,
    amount_cents        bigint not null,
    date_epoch_day      bigint not null,
    start_minute_of_day int  not null,
    end_minute_of_day   int  not null,
    photo_uri           text,
    created_at          timestamptz not null default now()
);

-- One min/max band per user, keyed by the owner (username) — matches the
-- app's `on_conflict=owner` upsert.
create table if not exists public.budget_goals (
    owner      text primary key,
    min_cents  bigint not null,
    max_cents  bigint not null,
    updated_at timestamptz not null default now()
);

alter table public.categories   enable row level security;
alter table public.expenses     enable row level security;
alter table public.budget_goals enable row level security;

-- Permissive anon policies (prototype only).
create policy "anon all categories"   on public.categories
    for all to anon using (true) with check (true);
create policy "anon all expenses"     on public.expenses
    for all to anon using (true) with check (true);
create policy "anon all budget_goals" on public.budget_goals
    for all to anon using (true) with check (true);
