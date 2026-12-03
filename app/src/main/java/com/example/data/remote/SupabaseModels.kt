package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>
)

@JsonClass(generateAdapter = true)
data class ResendVerificationRequest(
    val email: String,
    val type: String = "signup"
)

@JsonClass(generateAdapter = true)
data class RecoverPasswordRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class UpdateUserRequest(
    val password: String? = null,
    val email: String? = null,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class AuthRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class UsernameLookupRequest(
    @Json(name = "p_username") val username: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String,
    val email: String? = null,
    @Json(name = "email_confirmed_at") val emailConfirmedAt: String? = null,
    @Json(name = "confirmed_at") val confirmedAt: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null
) {
    val isVerified: Boolean
        get() = !emailConfirmedAt.isNullOrBlank() || !confirmedAt.isNullOrBlank()

    val resolvedUsername: String?
        get() = userMetadata?.get("username")?.toString()
}

@JsonClass(generateAdapter = true)
data class AuthSessionResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseUserDto? = null,
    val id: String? = null,
    val email: String? = null
) {
    val resolvedUserId: String?
        get() = user?.id ?: id
}

@JsonClass(generateAdapter = true)
data class RemoteProfileDto(
    @Json(name = "user_id") val userId: String,
    val username: String = "Scholar",
    val email: String? = null,
    @Json(name = "avatar_data") val avatarData: String? = null,
    @Json(name = "coin_balance") val coinBalance: Int = 80,
    @Json(name = "active_species_id") val activeSpeciesId: String = "emerald_oak",
    @Json(name = "active_theme_id") val activeThemeId: String = "botanical",
    @Json(name = "active_frame_id") val activeFrameId: String = "none",
    @Json(name = "total_focus_minutes") val totalFocusMinutes: Int = 0,
    @Json(name = "season_id") val seasonId: String = "",
    @Json(name = "season_focus_minutes") val seasonFocusMinutes: Int = 0,
    @Json(name = "current_streak_days") val currentStreakDays: Int = 0,
    @Json(name = "longest_streak_days") val longestStreakDays: Int = 0,
    @Json(name = "recent_focus_stream") val recentFocusStream: String = "",
    @Json(name = "updated_at") val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RemoteTagDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    val name: String,
    @Json(name = "color_hex") val colorHex: String,
    @Json(name = "is_default") val isDefault: Boolean
)

@JsonClass(generateAdapter = true)
data class RemoteSessionDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    val mode: String,
    @Json(name = "planned_seconds") val plannedSeconds: Int,
    @Json(name = "actual_seconds") val actualSeconds: Int,
    val status: String,
    @Json(name = "species_id") val speciesId: String,
    @Json(name = "tag_id") val tagId: String,
    @Json(name = "tag_name") val tagName: String,
    @Json(name = "tag_color_hex") val tagColorHex: String,
    @Json(name = "coins_earned") val coinsEarned: Int,
    @Json(name = "started_at") val startedAt: Long,
    @Json(name = "ended_at") val endedAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteUnlockedItemDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "item_id") val itemId: String,
    @Json(name = "item_type") val itemType: String,
    @Json(name = "unlocked_at") val unlockedAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteStudyGroupDto(
    val id: String,
    val name: String,
    val description: String,
    @Json(name = "subject_tag") val subjectTag: String,
    @Json(name = "owner_email") val ownerEmail: String,
    @Json(name = "owner_username") val ownerUsername: String = "Anish",
    @Json(name = "created_by") val createdBy: String,
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteStudyGroupMemberDto(
    val id: String,
    @Json(name = "group_id") val groupId: String,
    @Json(name = "user_id") val userId: String,
    val username: String,
    @Json(name = "avatar_data") val avatarData: String? = null,
    @Json(name = "focus_minutes") val focusMinutes: Int = 0,
    @Json(name = "joined_at") val joinedAt: Long
)

@JsonClass(generateAdapter = true)
data class AddGroupMemberRpcRequest(
    @Json(name = "p_group_id") val groupId: String,
    @Json(name = "p_user_identifier") val userIdentifier: String
)

@JsonClass(generateAdapter = true)
data class RemoveGroupMemberRpcRequest(
    @Json(name = "p_group_id") val groupId: String,
    @Json(name = "p_user_id") val userId: String
)

@JsonClass(generateAdapter = true)
data class GiftCoinsRpcRequest(
    @Json(name = "p_recipient_identifier") val recipientIdentifier: String,
    @Json(name = "p_amount") val amount: Int,
    @Json(name = "p_note") val note: String
)

@JsonClass(generateAdapter = true)
data class RemoteCoinGiftDto(
    val id: String,
    @Json(name = "sender_user_id") val senderUserId: String,
    @Json(name = "sender_email") val senderEmail: String,
    @Json(name = "recipient_user_id") val recipientUserId: String,
    @Json(name = "recipient_username") val recipientUsername: String,
    val amount: Int,
    val note: String? = null,
    val claimed: Boolean = false,
    @Json(name = "created_at") val createdAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ClaimGiftPatchDto(
    val claimed: Boolean = true
)

@JsonClass(generateAdapter = true)
data class LeaderboardRpcRequest(
    @Json(name = "p_limit") val limit: Int = 50
)

@JsonClass(generateAdapter = true)
data class PublicProfileRpcRequest(
    @Json(name = "p_user_id") val userId: String
)

@JsonClass(generateAdapter = true)
data class PublicUserProfileDto(
    @Json(name = "user_id") val userId: String,
    val username: String,
    @Json(name = "avatar_data") val avatarData: String? = null,
    @Json(name = "active_species_id") val activeSpeciesId: String = "emerald_oak",
    @Json(name = "active_frame_id") val activeFrameId: String = "none",
    @Json(name = "total_focus_minutes") val totalFocusMinutes: Int = 0,
    @Json(name = "season_id") val seasonId: String = "",
    @Json(name = "season_focus_minutes") val seasonFocusMinutes: Int = 0,
    @Json(name = "current_streak_days") val currentStreakDays: Int = 0,
    @Json(name = "longest_streak_days") val longestStreakDays: Int = 0,
    @Json(name = "recent_focus_stream") val recentFocusStream: String = "",
    @Json(name = "updated_at") val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntryDto(
    @Json(name = "user_id") val userId: String,
    val username: String,
    @Json(name = "avatar_data") val avatarData: String? = null,
    @Json(name = "total_focus_minutes") val totalFocusMinutes: Int = 0,
    @Json(name = "active_species_id") val activeSpeciesId: String = "emerald_oak",
    @Json(name = "active_frame_id") val activeFrameId: String = "none",
    @Json(name = "season_id") val seasonId: String = "",
    @Json(name = "season_focus_minutes") val seasonFocusMinutes: Int = 0,
    @Json(name = "current_streak_days") val currentStreakDays: Int = 0,
    @Json(name = "longest_streak_days") val longestStreakDays: Int = 0,
    @Json(name = "recent_focus_stream") val recentFocusStream: String = ""
)

@JsonClass(generateAdapter = true)
data class HallOfFameWinnerDto(
    val id: String = "",
    @Json(name = "season_id") val seasonId: String = "",
    @Json(name = "season_label") val seasonLabel: String = "",
    val rank: Int = 1,
    val username: String = "Scholar",
    @Json(name = "focus_minutes") val focusMinutes: Int = 0,
    @Json(name = "recorded_at") val recordedAt: Long = 0L
)

const val SUPABASE_SETUP_SQL = """-- Run this in your Supabase SQL Editor (safe to re-run!)
-- 1. Delete all accounts with missing or unverified emails
delete from public.user_profiles
where user_id in (
  select id from auth.users
  where email is null or email_confirmed_at is null
);

delete from auth.users
where email is null or email_confirmed_at is null;

-- 2. Core user profiles (with streak, focus stream, seasonal focus & avatar frames)
create table if not exists public.user_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text unique not null,
  email text,
  avatar_data text,
  coin_balance integer not null default 80,
  active_species_id text not null default 'emerald_oak',
  active_theme_id text not null default 'botanical',
  active_frame_id text not null default 'none',
  total_focus_minutes integer not null default 0,
  season_id text not null default '',
  season_focus_minutes integer not null default 0,
  current_streak_days integer not null default 0,
  longest_streak_days integer not null default 0,
  recent_focus_stream text not null default '',
  updated_at bigint not null default 0
);

alter table public.user_profiles
  add column if not exists total_focus_minutes integer not null default 0,
  add column if not exists active_frame_id text not null default 'none',
  add column if not exists season_id text not null default '',
  add column if not exists season_focus_minutes integer not null default 0,
  add column if not exists current_streak_days integer not null default 0,
  add column if not exists longest_streak_days integer not null default 0,
  add column if not exists recent_focus_stream text not null default '';

create table if not exists public.focus_tags (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  color_hex text not null,
  is_default boolean not null default false
);

create table if not exists public.focus_sessions (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  mode text not null,
  planned_seconds integer not null,
  actual_seconds integer not null,
  status text not null,
  species_id text not null,
  tag_id text not null,
  tag_name text not null,
  tag_color_hex text not null,
  coins_earned integer not null default 0,
  started_at bigint not null,
  ended_at bigint not null
);

create table if not exists public.unlocked_items (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  item_id text not null,
  item_type text not null,
  unlocked_at bigint not null
);

create table if not exists public.study_groups (
  id text primary key,
  name text not null,
  description text not null,
  subject_tag text not null,
  owner_email text not null,
  owner_username text not null default 'Anish',
  created_by uuid not null references auth.users(id) on delete cascade,
  created_at bigint not null
);

alter table public.study_groups
  add column if not exists owner_username text not null default 'Anish';

create table if not exists public.study_group_members (
  id text primary key,
  group_id text not null references public.study_groups(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  username text not null,
  avatar_data text,
  focus_minutes integer not null default 0,
  joined_at bigint not null
);

create table if not exists public.coin_gifts (
  id text primary key,
  sender_user_id uuid not null references auth.users(id) on delete cascade,
  sender_email text not null,
  recipient_user_id uuid not null references auth.users(id) on delete cascade,
  recipient_username text not null,
  amount integer not null check (amount > 0 and amount <= 100000),
  note text,
  claimed boolean not null default false,
  created_at bigint not null
);

-- 3. 3-Month Champions Hall of Fame (only top 3 winners' usernames per quarter)
create table if not exists public.leaderboard_hall_of_fame (
  id text primary key,
  season_id text not null,
  season_label text not null,
  rank integer not null check (rank between 1 and 3),
  username text not null,
  focus_minutes integer not null default 0,
  recorded_at bigint not null,
  unique (season_id, rank)
);

create or replace function public.get_email_by_username(p_username text)
returns text
language sql
security definer
set search_path = public
as $$
  select up.email
  from public.user_profiles up
  join auth.users au on au.id = up.user_id
  where lower(up.username) = lower(p_username)
    and au.email_confirmed_at is not null
  limit 1;
$$;

create or replace function public.gift_coins_to_user(
  p_recipient_identifier text,
  p_amount integer,
  p_note text default ''
)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  v_sender_id uuid := auth.uid();
  v_sender_email text := lower(coalesce(auth.jwt() ->> 'email', ''));
  v_recipient_id uuid;
  v_recipient_username text;
begin
  if v_sender_id is null or v_sender_email <> 'anishpatra27@gmail.com' then
    raise exception 'Only the verified developer owner can gift coins.';
  end if;

  if p_amount is null or p_amount <= 0 or p_amount > 100000 then
    raise exception 'Gift amount must be between 1 and 100,000 coins.';
  end if;

  select user_id, username into v_recipient_id, v_recipient_username
  from public.user_profiles
  where lower(username) = lower(trim(p_recipient_identifier))
     or lower(coalesce(email, '')) = lower(trim(p_recipient_identifier))
  limit 1;

  if v_recipient_id is null then
    raise exception 'User "%" not found. Ask them to sign in and sync once first.', p_recipient_identifier;
  end if;

  insert into public.coin_gifts (
    id, sender_user_id, sender_email, recipient_user_id, recipient_username, amount, note, claimed, created_at
  ) values (
    'gift_' || replace(gen_random_uuid()::text, '-', ''),
    v_sender_id,
    v_sender_email,
    v_recipient_id,
    v_recipient_username,
    p_amount,
    nullif(trim(coalesce(p_note, '')), ''),
    false,
    (extract(epoch from now()) * 1000)::bigint
  );

  update public.user_profiles
  set coin_balance = coin_balance + p_amount,
      updated_at = (extract(epoch from now()) * 1000)::bigint
  where user_id = v_recipient_id;

  return v_recipient_username;
end;
$$;

create or replace function public.ensure_current_season_rollover()
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  v_current_season text := to_char(now() at time zone 'UTC', 'YYYY-"Q"Q');
  v_prev_season text;
  v_prev_label text;
  v_now_ms bigint := (extract(epoch from now()) * 1000)::bigint;
begin
  for v_prev_season in
    select distinct season_id
    from public.user_profiles
    where season_id <> ''
      and season_id <> v_current_season
      and season_focus_minutes > 0
  loop
    if not exists (
      select 1 from public.leaderboard_hall_of_fame where season_id = v_prev_season
    ) then
      v_prev_label := replace(v_prev_season, '-', ' ');
      insert into public.leaderboard_hall_of_fame (
        id, season_id, season_label, rank, username, focus_minutes, recorded_at
      )
      select
        v_prev_season || '_r' || ranked.rk,
        v_prev_season,
        v_prev_label,
        ranked.rk,
        ranked.username,
        ranked.season_focus_minutes,
        v_now_ms
      from (
        select
          up.username,
          up.season_focus_minutes,
          row_number() over (order by up.season_focus_minutes desc, up.updated_at desc) as rk
        from public.user_profiles up
        where up.season_id = v_prev_season
          and up.season_focus_minutes > 0
      ) ranked
      where ranked.rk <= 3
      on conflict (season_id, rank) do nothing;
    end if;
  end loop;

  update public.user_profiles
  set season_focus_minutes = 0,
      season_id = v_current_season
  where season_id <> v_current_season;

  return v_current_season;
end;
$$;

drop function if exists public.get_study_leaderboard(integer);
create or replace function public.get_study_leaderboard(
  p_limit integer default 50
)
returns table (
  user_id uuid,
  username text,
  avatar_data text,
  total_focus_minutes integer,
  active_species_id text,
  active_frame_id text,
  season_id text,
  season_focus_minutes integer,
  current_streak_days integer,
  longest_streak_days integer,
  recent_focus_stream text
)
language plpgsql
security definer
set search_path = public
as $$
declare
  v_season text;
begin
  if auth.uid() is null then
    raise exception 'Sign in required to view the study leaderboard.';
  end if;

  v_season := public.ensure_current_season_rollover();

  return query
  select
    up.user_id,
    up.username,
    up.avatar_data,
    coalesce(up.season_focus_minutes, 0) as total_focus_minutes,
    up.active_species_id,
    coalesce(up.active_frame_id, 'none') as active_frame_id,
    v_season as season_id,
    coalesce(up.season_focus_minutes, 0) as season_focus_minutes,
    coalesce(up.current_streak_days, 0) as current_streak_days,
    coalesce(up.longest_streak_days, 0) as longest_streak_days,
    coalesce(up.recent_focus_stream, '') as recent_focus_stream
  from public.user_profiles up
  order by coalesce(up.season_focus_minutes, 0) desc, up.updated_at desc
  limit least(greatest(coalesce(p_limit, 50), 1), 100);
end;
$$;

drop function if exists public.get_public_user_profile(uuid);
create or replace function public.get_public_user_profile(
  p_user_id uuid
)
returns table (
  user_id uuid,
  username text,
  avatar_data text,
  active_species_id text,
  active_frame_id text,
  total_focus_minutes integer,
  season_id text,
  season_focus_minutes integer,
  current_streak_days integer,
  longest_streak_days integer,
  recent_focus_stream text,
  updated_at bigint
)
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null then
    raise exception 'Sign in required to view scholar profiles.';
  end if;

  return query
  select
    up.user_id,
    up.username,
    up.avatar_data,
    up.active_species_id,
    coalesce(up.active_frame_id, 'none') as active_frame_id,
    coalesce(up.total_focus_minutes, 0) as total_focus_minutes,
    coalesce(up.season_id, '') as season_id,
    coalesce(up.season_focus_minutes, 0) as season_focus_minutes,
    coalesce(up.current_streak_days, 0) as current_streak_days,
    coalesce(up.longest_streak_days, 0) as longest_streak_days,
    coalesce(up.recent_focus_stream, '') as recent_focus_stream,
    up.updated_at
  from public.user_profiles up
  where up.user_id = p_user_id
  limit 1;
end;
$$;

create or replace function public.owner_add_user_to_group(
  p_group_id text,
  p_user_identifier text
)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  v_caller_id uuid := auth.uid();
  v_caller_email text := lower(coalesce(auth.jwt() ->> 'email', ''));
  v_target_id uuid;
  v_target_username text;
  v_target_avatar text;
  v_target_minutes integer;
  v_now_ms bigint := (extract(epoch from now()) * 1000)::bigint;
begin
  if v_caller_id is null or v_caller_email <> 'anishpatra27@gmail.com' then
    raise exception 'Only the verified app owner can add users to study groups.';
  end if;

  if not exists (select 1 from public.study_groups where id = p_group_id) then
    raise exception 'Study group "%" does not exist.', p_group_id;
  end if;

  select user_id, username, avatar_data, coalesce(total_focus_minutes, 0)
  into v_target_id, v_target_username, v_target_avatar, v_target_minutes
  from public.user_profiles
  where lower(username) = lower(trim(p_user_identifier))
     or lower(coalesce(email, '')) = lower(trim(p_user_identifier))
  limit 1;

  if v_target_id is null then
    raise exception 'User "%" not found. Ask them to sign in and sync once first.', p_user_identifier;
  end if;

  insert into public.study_group_members (
    id, group_id, user_id, username, avatar_data, focus_minutes, joined_at
  ) values (
    p_group_id || '_' || v_target_id::text,
    p_group_id,
    v_target_id,
    v_target_username,
    v_target_avatar,
    v_target_minutes,
    v_now_ms
  )
  on conflict (id) do update
    set username = excluded.username,
        avatar_data = excluded.avatar_data,
        focus_minutes = excluded.focus_minutes;

  return v_target_username;
end;
$$;

create or replace function public.owner_remove_user_from_group(
  p_group_id text,
  p_user_id uuid
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
  v_caller_id uuid := auth.uid();
  v_caller_email text := lower(coalesce(auth.jwt() ->> 'email', ''));
begin
  if v_caller_id is null or v_caller_email <> 'anishpatra27@gmail.com' then
    raise exception 'Only the verified app owner can remove users from study groups.';
  end if;

  delete from public.study_group_members
  where group_id = p_group_id
    and user_id = p_user_id;

  return true;
end;
$$;

create or replace function public.get_hall_of_fame(
  p_limit integer default 60
)
returns table (
  id text,
  season_id text,
  season_label text,
  rank integer,
  username text,
  focus_minutes integer,
  recorded_at bigint
)
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null then
    raise exception 'Sign in required to view 3-month champions.';
  end if;

  perform public.ensure_current_season_rollover();

  return query
  select
    hf.id,
    hf.season_id,
    hf.season_label,
    hf.rank,
    hf.username,
    hf.focus_minutes,
    hf.recorded_at
  from public.leaderboard_hall_of_fame hf
  order by hf.season_id desc, hf.rank asc
  limit least(greatest(coalesce(p_limit, 60), 1), 120);
end;
$$;

alter table public.user_profiles enable row level security;
alter table public.focus_tags enable row level security;
alter table public.focus_sessions enable row level security;
alter table public.unlocked_items enable row level security;
alter table public.study_groups enable row level security;
alter table public.study_group_members enable row level security;
alter table public.coin_gifts enable row level security;
alter table public.leaderboard_hall_of_fame enable row level security;

drop policy if exists "Users manage own profile" on public.user_profiles;
create policy "Users manage own profile" on public.user_profiles
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "Users manage own tags" on public.focus_tags;
create policy "Users manage own tags" on public.focus_tags
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "Users manage own sessions" on public.focus_sessions;
create policy "Users manage own sessions" on public.focus_sessions
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "Users manage own items" on public.unlocked_items;
create policy "Users manage own items" on public.unlocked_items
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Study Groups: Everyone authenticated can view; ONLY developer owner can create/edit/delete or manage members
drop policy if exists "Authenticated users read study groups" on public.study_groups;
create policy "Authenticated users read study groups" on public.study_groups
  for select using (auth.role() = 'authenticated');

drop policy if exists "Only verified owner creates study groups" on public.study_groups;
create policy "Only verified owner creates study groups" on public.study_groups
  for insert with check (
    lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com'
    and lower(owner_email) = 'anishpatra27@gmail.com'
    and auth.uid() = created_by
  );

drop policy if exists "Only verified owner updates study groups" on public.study_groups;
create policy "Only verified owner updates study groups" on public.study_groups
  for update using (lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com');

drop policy if exists "Only verified owner deletes study groups" on public.study_groups;
create policy "Only verified owner deletes study groups" on public.study_groups
  for delete using (lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com');

drop policy if exists "Authenticated users read group members" on public.study_group_members;
create policy "Authenticated users read group members" on public.study_group_members
  for select using (auth.role() = 'authenticated');

drop policy if exists "Users manage own group membership" on public.study_group_members;
drop policy if exists "Only verified owner adds group members" on public.study_group_members;
create policy "Only verified owner adds group members" on public.study_group_members
  for insert with check (lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com');

drop policy if exists "Only verified owner updates group members" on public.study_group_members;
create policy "Only verified owner updates group members" on public.study_group_members
  for update using (lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com');

drop policy if exists "Only verified owner removes group members" on public.study_group_members;
create policy "Only verified owner removes group members" on public.study_group_members
  for delete using (lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com');

drop policy if exists "Recipients read own coin gifts" on public.coin_gifts;
create policy "Recipients read own coin gifts" on public.coin_gifts
  for select using (
    auth.uid() = recipient_user_id
    or lower(coalesce(auth.jwt() ->> 'email', '')) = 'anishpatra27@gmail.com'
  );

drop policy if exists "Recipients claim own coin gifts" on public.coin_gifts;
create policy "Recipients claim own coin gifts" on public.coin_gifts
  for update using (auth.uid() = recipient_user_id)
  with check (auth.uid() = recipient_user_id);

drop policy if exists "Authenticated users read hall of fame" on public.leaderboard_hall_of_fame;
create policy "Authenticated users read hall of fame" on public.leaderboard_hall_of_fame
  for select using (auth.role() = 'authenticated');

notify pgrst, 'reload schema';"""
