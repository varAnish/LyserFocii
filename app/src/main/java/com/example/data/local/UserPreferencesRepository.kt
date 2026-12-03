package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lyserfocii_prefs")

data class AppPreferences(
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val activeGlassThemeId: String = "botanical",
    val coinBalance: Int = 80,
    val activeSpeciesId: String = "emerald_oak",
    val activeSoundId: String = "rain",
    val activeFrameId: String = "none",
    val lastDailyGiftDayIndex: Long = -1L,
    val soundVolume: Float = 0.55f,
    val pomodoroWorkMin: Int = 25,
    val pomodoroBreakMin: Int = 5,
    val deepWorkMin: Int = 45,
    val dailyFocusGoalMinutes: Int = 60,
    val strictBlockingEnabled: Boolean = true,
    val strictDeepWorkSession: Boolean = false,
    val supabaseUserId: String? = null,
    val supabaseEmail: String? = null,
    val username: String? = null,
    val isEmailVerified: Boolean = false,
    val avatarPath: String? = null,
    val avatarBase64: String? = null,
    val supabaseAccessToken: String? = null,
    val supabaseRefreshToken: String? = null,
    val lastSyncAt: Long = 0L,
    val lastCacheRefreshAt: Long = 0L
) {
    val isLoggedIn: Boolean
        get() = !supabaseUserId.isNullOrBlank() || !username.isNullOrBlank()

    val isOwner: Boolean
        get() = supabaseEmail?.trim()?.equals(OWNER_EMAIL, ignoreCase = true) == true && isEmailVerified

    companion object {
        const val OWNER_EMAIL = "anishpatra27@gmail.com"
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLASS_THEME_ID = stringPreferencesKey("glass_theme_id")
        val COIN_BALANCE = intPreferencesKey("coin_balance")
        val ACTIVE_SPECIES_ID = stringPreferencesKey("active_species_id")
        val ACTIVE_SOUND_ID = stringPreferencesKey("active_sound_id")
        val ACTIVE_FRAME_ID = stringPreferencesKey("active_frame_id")
        val LAST_DAILY_GIFT_DAY = longPreferencesKey("last_daily_gift_day_index")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val POMODORO_WORK_MIN = intPreferencesKey("pomodoro_work_min")
        val POMODORO_BREAK_MIN = intPreferencesKey("pomodoro_break_min")
        val DEEP_WORK_MIN = intPreferencesKey("deep_work_min")
        val DAILY_FOCUS_GOAL_MIN = intPreferencesKey("daily_focus_goal_min")
        val STRICT_BLOCKING = booleanPreferencesKey("strict_blocking")
        val STRICT_DEEP_WORK_SESSION = booleanPreferencesKey("strict_deep_work_session")
        val SUPABASE_USER_ID = stringPreferencesKey("supabase_user_id")
        val SUPABASE_EMAIL = stringPreferencesKey("supabase_email")
        val USERNAME = stringPreferencesKey("username")
        val EMAIL_VERIFIED = booleanPreferencesKey("email_verified")
        val AVATAR_PATH = stringPreferencesKey("avatar_path")
        val AVATAR_BASE64 = stringPreferencesKey("avatar_base64")
        val SUPABASE_ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val SUPABASE_REFRESH_TOKEN = stringPreferencesKey("supabase_refresh_token")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_CACHE_REFRESH_AT = longPreferencesKey("last_cache_refresh_at")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            activeGlassThemeId = prefs[Keys.GLASS_THEME_ID] ?: "botanical",
            coinBalance = prefs[Keys.COIN_BALANCE] ?: 80,
            activeSpeciesId = prefs[Keys.ACTIVE_SPECIES_ID] ?: "emerald_oak",
            activeSoundId = prefs[Keys.ACTIVE_SOUND_ID] ?: "rain",
            activeFrameId = prefs[Keys.ACTIVE_FRAME_ID] ?: "none",
            lastDailyGiftDayIndex = prefs[Keys.LAST_DAILY_GIFT_DAY] ?: -1L,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.55f,
            pomodoroWorkMin = prefs[Keys.POMODORO_WORK_MIN] ?: 25,
            pomodoroBreakMin = prefs[Keys.POMODORO_BREAK_MIN] ?: 5,
            deepWorkMin = prefs[Keys.DEEP_WORK_MIN] ?: 45,
            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MIN] ?: 60,
            strictBlockingEnabled = prefs[Keys.STRICT_BLOCKING] ?: true,
            strictDeepWorkSession = prefs[Keys.STRICT_DEEP_WORK_SESSION] ?: false,
            supabaseUserId = prefs[Keys.SUPABASE_USER_ID],
            supabaseEmail = prefs[Keys.SUPABASE_EMAIL],
            username = prefs[Keys.USERNAME],
            isEmailVerified = prefs[Keys.EMAIL_VERIFIED] ?: false,
            avatarPath = prefs[Keys.AVATAR_PATH],
            avatarBase64 = prefs[Keys.AVATAR_BASE64],
            supabaseAccessToken = prefs[Keys.SUPABASE_ACCESS_TOKEN],
            supabaseRefreshToken = prefs[Keys.SUPABASE_REFRESH_TOKEN],
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            lastCacheRefreshAt = prefs[Keys.LAST_CACHE_REFRESH_AT] ?: 0L
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setActiveGlassTheme(themeId: String) {
        context.dataStore.edit { it[Keys.GLASS_THEME_ID] = themeId }
    }

    suspend fun setActiveSpecies(speciesId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_SPECIES_ID] = speciesId }
    }

    suspend fun setActiveSound(soundId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_SOUND_ID] = soundId }
    }

    suspend fun setActiveFrame(frameId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_FRAME_ID] = frameId }
    }

    suspend fun setLastDailyGiftDayIndex(dayIndex: Long) {
        context.dataStore.edit { it[Keys.LAST_DAILY_GIFT_DAY] = dayIndex }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.dataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setPomodoroDurations(workMin: Int, breakMin: Int) {
        context.dataStore.edit {
            it[Keys.POMODORO_WORK_MIN] = workMin.coerceIn(5, 90)
            it[Keys.POMODORO_BREAK_MIN] = breakMin.coerceIn(1, 30)
        }
    }

    suspend fun setDeepWorkDuration(minutes: Int) {
        context.dataStore.edit { it[Keys.DEEP_WORK_MIN] = minutes.coerceIn(5, 180) }
    }

    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_FOCUS_GOAL_MIN] = minutes.coerceIn(10, 480) }
    }

    suspend fun setStrictBlocking(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_BLOCKING] = enabled }
    }

    suspend fun setStrictDeepWorkSession(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_DEEP_WORK_SESSION] = enabled }
    }

    suspend fun adjustCoins(delta: Int): Int {
        var updated = 0
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COIN_BALANCE] ?: 80
            updated = (current + delta).coerceAtLeast(0)
            prefs[Keys.COIN_BALANCE] = updated
        }
        return updated
    }

    suspend fun saveAccountSession(
        userId: String,
        username: String,
        email: String?,
        emailVerified: Boolean,
        accessToken: String? = null,
        refreshToken: String? = null,
        avatarPath: String? = null,
        avatarBase64: String? = null
    ) {
        context.dataStore.edit {
            it[Keys.SUPABASE_USER_ID] = userId
            it[Keys.USERNAME] = username
            if (!email.isNullOrBlank()) it[Keys.SUPABASE_EMAIL] = email else it.remove(Keys.SUPABASE_EMAIL)
            it[Keys.EMAIL_VERIFIED] = emailVerified
            if (!accessToken.isNullOrBlank()) it[Keys.SUPABASE_ACCESS_TOKEN] = accessToken else it.remove(Keys.SUPABASE_ACCESS_TOKEN)
            if (!refreshToken.isNullOrBlank()) it[Keys.SUPABASE_REFRESH_TOKEN] = refreshToken else it.remove(Keys.SUPABASE_REFRESH_TOKEN)
            if (!avatarPath.isNullOrBlank()) it[Keys.AVATAR_PATH] = avatarPath
            if (!avatarBase64.isNullOrBlank()) it[Keys.AVATAR_BASE64] = avatarBase64
        }
    }

    suspend fun saveAvatar(avatarPath: String, avatarBase64: String) {
        context.dataStore.edit {
            it[Keys.AVATAR_PATH] = avatarPath
            it[Keys.AVATAR_BASE64] = avatarBase64
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.SUPABASE_USER_ID)
            it.remove(Keys.SUPABASE_EMAIL)
            it.remove(Keys.USERNAME)
            it.remove(Keys.EMAIL_VERIFIED)
            it.remove(Keys.SUPABASE_ACCESS_TOKEN)
            it.remove(Keys.SUPABASE_REFRESH_TOKEN)
        }
    }

    suspend fun updateLastSyncAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_AT] = timestamp }
    }

    suspend fun updateLastCacheRefreshAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_CACHE_REFRESH_AT] = timestamp }
    }
}
