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
data class VerifyOtpRequest(
    val email: String,
    val token: String,
    val type: String // "signup", "recovery", "email_change"
)

@JsonClass(generateAdapter = true)
data class ResendOtpRequest(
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
    @Json(name = "total_focus_minutes") val totalFocusMinutes: Int = 0,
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
data class LeaderboardEntryDto(
    @Json(name = "user_id") val userId: String,
    val username: String,
    @Json(name = "avatar_data") val avatarData: String? = null,
    @Json(name = "total_focus_minutes") val totalFocusMinutes: Int = 0,
    @Json(name = "active_species_id") val activeSpeciesId: String = "emerald_oak"
)

const val SUPABASE_SETUP_SQL = """-- Run this in your Supabase SQL Editor (safe to re-run!)
create table if not exists public.user_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text unique not null,
  email text,
  avatar_data text,
  coin_balance integer not null default 80,
  active_species_id text not null default 'emerald_oak',
  active_theme_id text not null default 'botanical',
  total_focus_minutes integer not null default 0,
  updated_at bigint not null default 0
);

alter table public.user_profiles
  add column if not exists total_focus_minutes integer not null default 0;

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

create or replace function public.get_email_by_username(p_username text)
returns text
language sql
security definer
set search_path = public
as $$
  select email from public.user_profiles
  where lower(username) = lower(p_username)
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

create or replace function public.get_study_leaderboard(
  p_limit integer default 50
)
returns table (
  user_id uuid,
  username text,
  avatar_data text,
  total_focus_minutes integer,
  active_species_id text
)
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is null then
    raise exception 'Sign in required to view the study leaderboard.';
  end if;

  return query
  select
    up.user_id,
    up.username,
    up.avatar_data,
    coalesce(up.total_focus_minutes, 0) as total_focus_minutes,
    up.active_species_id
  from public.user_profiles up
  order by coalesce(up.total_focus_minutes, 0) desc, up.updated_at desc
  limit least(greatest(coalesce(p_limit, 50), 1), 100);
end;
$$;

alter table public.user_profiles enable row level security;
alter table public.focus_tags enable row level security;
alter table public.focus_sessions enable row level security;
alter table public.unlocked_items enable row level security;
alter table public.study_groups enable row level security;
alter table public.study_group_members enable row level security;
alter table public.coin_gifts enable row level security;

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

-- Study Groups: Everyone authenticated can view & join; ONLY developer owner can create/edit/delete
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
create policy "Users manage own group membership" on public.study_group_members
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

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

notify pgrst, 'reload schema';"""
