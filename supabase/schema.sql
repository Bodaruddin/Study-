-- Study Hub Supabase PostgreSQL Schema, RLS Policies & Storage Bucket
-- Run this in your Supabase SQL Editor before connecting the Android app.
-- NEVER embed your Supabase service_role key in the Android APK; use SUPABASE_URL + SUPABASE_ANON_KEY in AI Studio Secrets.

create extension if not exists "pgcrypto";

-- 1. Profiles (Role-Based Access: admin | student)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null unique,
  full_name text not null,
  role text not null check (role in ('admin', 'student')) default 'student',
  class_id uuid null,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- Helper: verify active Admin role without recursive RLS traps
create or replace function public.is_admin()
returns boolean
language sql
security definer
stable
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid()
      and role = 'admin'
      and is_active = true
  );
$$;

create or replace function public.current_student_class_id()
returns uuid
language sql
security definer
stable
as $$
  select class_id from public.profiles
  where id = auth.uid()
    and is_active = true
  limit 1;
$$;

-- 2. Classes
create table if not exists public.classes (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  description text not null default '',
  sort_order int not null default 0,
  created_at timestamptz not null default now()
);

-- Add FK on profiles.class_id now that classes exists
alter table public.profiles
  drop constraint if exists profiles_class_id_fkey;
alter table public.profiles
  add constraint profiles_class_id_fkey
  foreign key (class_id) references public.classes(id) on delete set null;

-- 3. Subjects
create table if not exists public.subjects (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes(id) on delete cascade,
  name text not null,
  icon_key text not null default 'book',
  color_key text not null default 'blue',
  description text not null default '',
  created_at timestamptz not null default now()
);

-- 4. Chapters
create table if not exists public.chapters (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  title text not null,
  chapter_number int not null default 1,
  description text not null default '',
  created_at timestamptz not null default now()
);

-- 5. PDF Notes
create table if not exists public.notes (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  title text not null,
  description text not null default '',
  pdf_url text not null,
  storage_path text not null default '',
  file_size_bytes bigint not null default 0,
  is_published boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 6. YouTube Videos
create table if not exists public.videos (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  chapter_id uuid not null references public.chapters(id) on delete cascade,
  title text not null,
  description text not null default '',
  youtube_url text not null,
  youtube_video_id text not null,
  thumbnail_url text not null,
  duration_text text not null default '',
  is_published boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 6b. Practice, Previous, Important, PDF & Custom Category Questions
create table if not exists public.questions (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes(id) on delete cascade,
  subject_id uuid not null references public.subjects(id) on delete cascade,
  chapter_id uuid null references public.chapters(id) on delete set null,
  category text not null default 'important',
  question_text text not null,
  answer_text text not null default '',
  options jsonb not null default '[]'::jsonb,
  correct_option_index int null,
  pdf_url text not null default '',
  storage_path text not null default '',
  file_size_bytes bigint not null default 0,
  is_published boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.questions alter column chapter_id drop not null;
alter table public.questions drop constraint if exists questions_category_check;
alter table public.questions add column if not exists category text not null default 'important';
alter table public.questions add column if not exists pdf_url text not null default '';
alter table public.questions add column if not exists storage_path text not null default '';
alter table public.questions add column if not exists file_size_bytes bigint not null default 0;

-- 7. Bookmarks (per-user private)
create table if not exists public.bookmarks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade default auth.uid(),
  item_type text not null check (item_type in ('note', 'video')),
  item_id uuid not null,
  created_at timestamptz not null default now(),
  unique (user_id, item_type, item_id)
);

-- 8. Notifications
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  message text not null,
  target_role text not null check (target_role in ('all', 'student', 'admin')) default 'student',
  target_class_id uuid null references public.classes(id) on delete set null,
  created_at timestamptz not null default now()
);

-- 9. App Settings (Singleton row id = 1)
create table if not exists public.app_settings (
  id int primary key default 1 check (id = 1),
  app_status text not null default 'All Systems Working',
  maintenance_mode boolean not null default false,
  allow_downloads boolean not null default true,
  welcome_banner_text text not null default 'Keep Learning and Achieve More...',
  updated_at timestamptz not null default now()
);

insert into public.app_settings (id) values (1) on conflict (id) do nothing;

-- Enable Row Level Security on ALL tables
alter table public.profiles enable row level security;
alter table public.classes enable row level security;
alter table public.subjects enable row level security;
alter table public.chapters enable row level security;
alter table public.notes enable row level security;
alter table public.videos enable row level security;
alter table public.questions enable row level security;
alter table public.bookmarks enable row level security;
alter table public.notifications enable row level security;
alter table public.app_settings enable row level security;

-- Profiles RLS: Admins manage all; Users read own profile only; prevent public role escalation
drop policy if exists "profiles_select_self_or_admin" on public.profiles;
create policy "profiles_select_self_or_admin" on public.profiles
  for select using (auth.uid() = id or public.is_admin());

drop policy if exists "profiles_admin_insert" on public.profiles;
create policy "profiles_admin_insert" on public.profiles
  for insert with check (public.is_admin());

drop policy if exists "profiles_admin_update" on public.profiles;
create policy "profiles_admin_update" on public.profiles
  for update using (public.is_admin()) with check (public.is_admin());

drop policy if exists "profiles_admin_delete" on public.profiles;
create policy "profiles_admin_delete" on public.profiles
  for delete using (public.is_admin());

-- Classes RLS
drop policy if exists "classes_read_authorized" on public.classes;
create policy "classes_read_authorized" on public.classes
  for select using (
    public.is_admin() or (
      exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or id = public.current_student_class_id())
    )
  );
drop policy if exists "classes_admin_write" on public.classes;
create policy "classes_admin_write" on public.classes
  for all using (public.is_admin()) with check (public.is_admin());

-- Subjects RLS
drop policy if exists "subjects_read_authorized" on public.subjects;
create policy "subjects_read_authorized" on public.subjects
  for select using (
    public.is_admin() or (
      exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or class_id = public.current_student_class_id())
    )
  );
drop policy if exists "subjects_admin_write" on public.subjects;
create policy "subjects_admin_write" on public.subjects
  for all using (public.is_admin()) with check (public.is_admin());

-- Chapters RLS
drop policy if exists "chapters_read_authorized" on public.chapters;
create policy "chapters_read_authorized" on public.chapters
  for select using (
    public.is_admin() or (
      exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or class_id = public.current_student_class_id())
    )
  );
drop policy if exists "chapters_admin_write" on public.chapters;
create policy "chapters_admin_write" on public.chapters
  for all using (public.is_admin()) with check (public.is_admin());

-- Notes RLS
drop policy if exists "notes_read_authorized" on public.notes;
create policy "notes_read_authorized" on public.notes
  for select using (
    public.is_admin() or (
      is_published = true
      and exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or class_id = public.current_student_class_id())
    )
  );
drop policy if exists "notes_admin_write" on public.notes;
create policy "notes_admin_write" on public.notes
  for all using (public.is_admin()) with check (public.is_admin());

-- Videos RLS
drop policy if exists "videos_read_authorized" on public.videos;
create policy "videos_read_authorized" on public.videos
  for select using (
    public.is_admin() or (
      is_published = true
      and exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or class_id = public.current_student_class_id())
    )
  );
drop policy if exists "videos_admin_write" on public.videos;
create policy "videos_admin_write" on public.videos
  for all using (public.is_admin()) with check (public.is_admin());

-- Questions RLS
drop policy if exists "questions_read_authorized" on public.questions;
create policy "questions_read_authorized" on public.questions
  for select using (
    public.is_admin() or (
      is_published = true
      and exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and (public.current_student_class_id() is null or class_id = public.current_student_class_id())
    )
  );
drop policy if exists "questions_admin_write" on public.questions;
create policy "questions_admin_write" on public.questions
  for all using (public.is_admin()) with check (public.is_admin());

-- Bookmarks RLS (strictly private to owner)
drop policy if exists "bookmarks_owner_all" on public.bookmarks;
create policy "bookmarks_owner_all" on public.bookmarks
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Notifications RLS
drop policy if exists "notifications_read_authorized" on public.notifications;
create policy "notifications_read_authorized" on public.notifications
  for select using (
    public.is_admin() or (
      exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
      and target_role in ('all', 'student')
      and (target_class_id is null or target_class_id = public.current_student_class_id())
    )
  );
drop policy if exists "notifications_admin_write" on public.notifications;
create policy "notifications_admin_write" on public.notifications
  for all using (public.is_admin()) with check (public.is_admin());

-- App Settings RLS
drop policy if exists "app_settings_read_authenticated" on public.app_settings;
create policy "app_settings_read_authenticated" on public.app_settings
  for select using (auth.uid() is not null);
drop policy if exists "app_settings_admin_write" on public.app_settings;
create policy "app_settings_admin_write" on public.app_settings
  for all using (public.is_admin()) with check (public.is_admin());

-- Supabase Storage Bucket & Policies for PDFs and Thumbnails
insert into storage.buckets (id, name, public)
values ('study-materials', 'study-materials', false)
on conflict (id) do nothing;

drop policy if exists "storage_read_active_users" on storage.objects;
create policy "storage_read_active_users" on storage.objects
  for select using (
    bucket_id = 'study-materials'
    and exists (select 1 from public.profiles p where p.id = auth.uid() and p.is_active = true)
  );

drop policy if exists "storage_admin_insert" on storage.objects;
create policy "storage_admin_insert" on storage.objects
  for insert with check (
    bucket_id = 'study-materials' and public.is_admin()
  );

drop policy if exists "storage_admin_update" on storage.objects;
create policy "storage_admin_update" on storage.objects
  for update using (
    bucket_id = 'study-materials' and public.is_admin()
  );

drop policy if exists "storage_admin_delete" on storage.objects;
create policy "storage_admin_delete" on storage.objects
  for delete using (
    bucket_id = 'study-materials' and public.is_admin()
  );

-- 10. Instant Student Creation RPC (Bypasses Auth email send rate limits & auto-confirms email; Admin-only)
create or replace function public.admin_create_student(
  p_email text,
  p_password text,
  p_full_name text,
  p_class_id uuid default null,
  p_is_active boolean default true
)
returns uuid
language plpgsql
security definer
set search_path = public, auth, extensions
as $$
declare
  v_clean_email text := lower(trim(p_email));
  v_clean_name text := trim(p_full_name);
  v_uid uuid;
  v_has_profile boolean;
begin
  if not public.is_admin() then
    raise exception 'Only an active Admin can add student accounts.';
  end if;

  if v_clean_name = '' or position('@' in v_clean_email) = 0 then
    raise exception 'Enter a valid student name and email.';
  end if;

  if coalesce(char_length(p_password), 0) < 6 then
    raise exception 'Initial password must be at least 6 characters.';
  end if;

  select id into v_uid
  from auth.users
  where lower(email) = v_clean_email
  limit 1;

  if v_uid is not null then
    select exists(select 1 from public.profiles where id = v_uid) into v_has_profile;
    if v_has_profile then
      raise exception 'A student account with this email already exists.';
    end if;

    update auth.users
    set encrypted_password = crypt(p_password, gen_salt('bf')),
        email_confirmed_at = coalesce(email_confirmed_at, now()),
        updated_at = now()
    where id = v_uid;
  else
    v_uid := gen_random_uuid();

    insert into auth.users (
      id,
      instance_id,
      aud,
      role,
      email,
      encrypted_password,
      email_confirmed_at,
      recovery_sent_at,
      last_sign_in_at,
      raw_app_meta_data,
      raw_user_meta_data,
      created_at,
      updated_at,
      confirmation_token,
      email_change,
      email_change_token_new,
      recovery_token
    )
    values (
      v_uid,
      '00000000-0000-0000-0000-000000000000',
      'authenticated',
      'authenticated',
      v_clean_email,
      crypt(p_password, gen_salt('bf')),
      now(),
      null,
      null,
      '{"provider":"email","providers":["email"]}'::jsonb,
      jsonb_build_object('full_name', v_clean_name),
      now(),
      now(),
      '',
      '',
      '',
      ''
    );

    insert into auth.identities (
      id,
      user_id,
      provider_id,
      provider,
      identity_data,
      last_sign_in_at,
      created_at,
      updated_at
    )
    values (
      gen_random_uuid(),
      v_uid,
      v_uid::text,
      'email',
      jsonb_build_object(
        'sub', v_uid::text,
        'email', v_clean_email,
        'email_verified', true,
        'phone_verified', false
      ),
      now(),
      now(),
      now()
    );
  end if;

  insert into public.profiles (id, email, full_name, role, class_id, is_active)
  values (v_uid, v_clean_email, v_clean_name, 'student', p_class_id, p_is_active)
  on conflict (id) do update
    set email = excluded.email,
        full_name = excluded.full_name,
        role = 'student',
        class_id = excluded.class_id,
        is_active = excluded.is_active;

  return v_uid;
end;
$$;

revoke all on function public.admin_create_student(text, text, text, uuid, boolean) from public;
grant execute on function public.admin_create_student(text, text, text, uuid, boolean) to authenticated;

-- 10b. Force-Logout Student RPC (Revokes active sessions & refresh tokens for a student; Admin-only)
create or replace function public.admin_logout_student(
  p_student_id uuid
)
returns void
language plpgsql
security definer
set search_path = public, auth, extensions
as $$
begin
  if not public.is_admin() then
    raise exception 'Only an active Admin can log out student accounts.';
  end if;

  if not exists (
    select 1 from public.profiles
    where id = p_student_id and role = 'student'
  ) then
    raise exception 'Student profile not found.';
  end if;

  delete from auth.refresh_tokens
  where user_id::text = p_student_id::text
     or session_id in (select id from auth.sessions where user_id = p_student_id);

  delete from auth.sessions
  where user_id = p_student_id;
end;
$$;

revoke all on function public.admin_logout_student(uuid) from public;
grant execute on function public.admin_logout_student(uuid) to authenticated;

-- 11. Bootstrap your first Admin user (run after creating momrooj@nextgen.local in Authentication -> Users):
-- insert into public.profiles (id, email, full_name, role, is_active)
-- select id, email, 'Momrooj', 'admin', true
-- from auth.users
-- where email = 'momrooj@nextgen.local'
-- on conflict (id) do update set role = 'admin', is_active = true;
