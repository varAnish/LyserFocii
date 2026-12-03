package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.AppPreferences
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DistractionLogEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.FocusTagEntity
import com.example.data.local.LocalAccountEntity
import com.example.data.local.LyserDao
import com.example.data.local.StudyGroupEntity
import com.example.data.local.StudyGroupMemberEntity
import com.example.data.local.UnlockedItemEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.DailyGiftEngine
import com.example.data.model.DailyGiftReward
import com.example.data.model.GlassThemeId
import com.example.data.model.ProfileFrameId
import com.example.data.model.SeasonHelper
import com.example.data.model.SoundscapeId
import com.example.data.remote.AddGroupMemberRpcRequest
import com.example.data.remote.AuthRefreshRequest
import com.example.data.remote.AuthSignInRequest
import com.example.data.remote.AuthSignUpRequest
import com.example.data.remote.ClaimGiftPatchDto
import com.example.data.remote.GiftCoinsRpcRequest
import com.example.data.remote.HallOfFameWinnerDto
import com.example.data.remote.LeaderboardEntryDto
import com.example.data.remote.LeaderboardRpcRequest
import com.example.data.remote.PublicProfileRpcRequest
import com.example.data.remote.PublicUserProfileDto
import com.example.data.remote.RecoverPasswordRequest
import com.example.data.remote.RemoteProfileDto
import com.example.data.remote.RemoteSessionDto
import com.example.data.remote.RemoteStudyGroupDto
import com.example.data.remote.RemoteStudyGroupMemberDto
import com.example.data.remote.RemoteTagDto
import com.example.data.remote.RemoteUnlockedItemDto
import com.example.data.remote.RemoveGroupMemberRpcRequest
import com.example.data.remote.ResendVerificationRequest
import com.example.data.remote.SupabaseApi
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.UpdateUserRequest
import com.example.data.remote.UsernameLookupRequest
import com.example.data.security.AvatarStorageHelper
import com.example.data.security.PasswordHasher
import com.example.ui.viewmodel.FocusStreakCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.UUID

sealed class SyncResult {
    data class Success(val message: String, val requiresEmailVerification: Boolean = false) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

data class DeepLinkAuthResult(
    val syncResult: SyncResult,
    val isRecoveryFlow: Boolean = false,
    val accessToken: String? = null,
    val refreshToken: String? = null
)

sealed class DailyGiftClaimResult {
    data class Claimed(val reward: DailyGiftReward, val summaryMessage: String) : DailyGiftClaimResult()
    data class AlreadyClaimed(val message: String = "Today's daily gift has already been opened. Come back tomorrow!") : DailyGiftClaimResult()
}

data class LeaderboardFetchResult(
    val entries: List<LeaderboardEntryDto> = emptyList(),
    val message: String = "",
    val isError: Boolean = false,
    val needsSqlSetup: Boolean = false
)

data class HallOfFameFetchResult(
    val winners: List<HallOfFameWinnerDto> = emptyList(),
    val message: String = "",
    val isError: Boolean = false,
    val needsSqlSetup: Boolean = false
)

class FocusRepository(
    private val dao: LyserDao,
    private val prefs: UserPreferencesRepository,
    private val supabaseApi: SupabaseApi
) {
    val sessionsFlow: Flow<List<FocusSessionEntity>> = dao.observeAllSessions()
    val tagsFlow: Flow<List<FocusTagEntity>> = dao.observeAllTags()
    val blockedAppsFlow: Flow<List<BlockedAppEntity>> = dao.observeBlockedApps()
    val unlockedItemsFlow: Flow<List<UnlockedItemEntity>> = dao.observeUnlockedItems()
    val distractionLogsFlow: Flow<List<DistractionLogEntity>> = dao.observeRecentDistractions()
    val studyGroupsFlow: Flow<List<StudyGroupEntity>> = dao.observeStudyGroups()
    val groupMembersFlow: Flow<List<StudyGroupMemberEntity>> = dao.observeAllGroupMembers()
    val preferencesFlow: Flow<AppPreferences> = prefs.preferencesFlow

    suspend fun ensureDefaultsSeeded() {
        purgeUnverifiedAccounts()
        if (dao.getTagCount() == 0) {
            val defaults = listOf(
                FocusTagEntity("tag_math", null, "Math", "#2563EB", isDefault = true, synced = false),
                FocusTagEntity("tag_coding", null, "Coding", "#16A34A", isDefault = true, synced = false),
                FocusTagEntity("tag_reading", null, "Reading", "#D97706", isDefault = true, synced = false),
                FocusTagEntity("tag_multi", null, "Multiple Subjects", "#7C3AED", isDefault = true, synced = false)
            )
            dao.upsertTags(defaults)
        }
        val now = System.currentTimeMillis()
        if (dao.getUnlockedCount() == 0) {
            val starters = listOf(
                UnlockedItemEntity("emerald_oak", "SPECIES", now, synced = false),
                UnlockedItemEntity(SoundscapeId.NONE.id, "SOUND", now, synced = false),
                UnlockedItemEntity(SoundscapeId.RAIN.id, "SOUND", now, synced = false),
                UnlockedItemEntity(SoundscapeId.WHITE_NOISE.id, "SOUND", now, synced = false),
                UnlockedItemEntity(GlassThemeId.BOTANICAL.id, "THEME", now, synced = false),
                UnlockedItemEntity(ProfileFrameId.NONE.id, "FRAME", now, synced = false)
            )
            dao.upsertUnlockedItems(starters)
        } else {
            // Ensure existing installs also have the starter Classic Glass frame unlocked
            dao.upsertUnlockedItem(
                UnlockedItemEntity(ProfileFrameId.NONE.id, "FRAME", now, synced = false)
            )
        }
    }

    suspend fun purgeUnverifiedAccounts() {
        dao.deleteUnverifiedAccounts()
        val snap = prefs.getSnapshot()
        if (snap.isLoggedIn && (!snap.isEmailVerified || snap.supabaseEmail.isNullOrBlank())) {
            prefs.clearSession()
        }
    }

    suspend fun recordSession(
        mode: String,
        plannedSeconds: Int,
        actualSeconds: Int,
        status: String,
        speciesId: String,
        tag: FocusTagEntity,
        startedAt: Long,
        endedAt: Long
    ): Int {
        val coinsEarned = if (status == "COMPLETED") {
            ((actualSeconds / 60).coerceAtLeast(1) * 2).coerceAtLeast(5)
        } else {
            0
        }

        val currentSnapshot = prefs.getSnapshot()
        val currentUser = currentSnapshot.supabaseUserId
        val entity = FocusSessionEntity(
            id = UUID.randomUUID().toString(),
            userId = currentUser,
            mode = mode,
            plannedSeconds = plannedSeconds,
            actualSeconds = actualSeconds,
            status = status,
            speciesId = speciesId,
            tagId = tag.id,
            tagName = tag.name,
            tagColorHex = tag.colorHex,
            coinsEarned = coinsEarned,
            startedAt = startedAt,
            endedAt = endedAt,
            synced = false
        )
        dao.upsertSession(entity)
        if (coinsEarned > 0) {
            prefs.adjustCoins(coinsEarned)
        }
        if (currentUser != null && !currentSnapshot.supabaseAccessToken.isNullOrBlank() && SupabaseConfig.isConfigured) {
            runCatching { syncWithSupabase() }
        }
        return coinsEarned
    }

    suspend fun createCustomTag(name: String, colorHex: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val currentUser = prefs.getSnapshot().supabaseUserId
        val tag = FocusTagEntity(
            id = "tag_${UUID.randomUUID()}",
            userId = currentUser,
            name = cleanName,
            colorHex = colorHex,
            isDefault = false,
            synced = false
        )
        dao.upsertTag(tag)
    }

    suspend fun deleteTag(tagId: String) = dao.deleteCustomTag(tagId)

    suspend fun syncInstalledApps(installedApps: List<BlockedAppEntity>) {
        installedApps.forEach { app ->
            val existing = dao.getBlockedApp(app.packageName)
            if (existing == null) {
                dao.upsertBlockedApp(app)
            } else {
                dao.upsertBlockedApp(
                    existing.copy(
                        appLabel = app.appLabel,
                        category = app.category
                    )
                )
            }
        }
    }

    suspend fun setAppBlocked(packageName: String, blocked: Boolean) = dao.setAppBlocked(packageName, blocked)

    suspend fun getBlockedPackageNames(): Set<String> = dao.getBlockedPackageNames().toSet()

    suspend fun logDistractionAttempt(packageName: String, appLabel: String, sessionId: String?) {
        val now = System.currentTimeMillis()
        dao.incrementBlockAttempt(packageName, now)
        dao.insertDistractionLog(
            DistractionLogEntity(
                id = UUID.randomUUID().toString(),
                packageName = packageName,
                appLabel = appLabel,
                blockedAt = now,
                sessionId = sessionId
            )
        )
    }

    suspend fun purchaseAndUnlockItem(itemId: String, itemType: String, priceCoins: Int): Boolean {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            if (snap.coinBalance < priceCoins) return false
            prefs.adjustCoins(-priceCoins)
        }
        dao.upsertUnlockedItem(
            UnlockedItemEntity(
                itemId = itemId,
                itemType = itemType,
                unlockedAt = System.currentTimeMillis(),
                synced = false
            )
        )
        when (itemType) {
            "SPECIES" -> prefs.setActiveSpecies(itemId)
            "SOUND" -> prefs.setActiveSound(itemId)
            "THEME" -> prefs.setActiveGlassTheme(itemId)
            "FRAME" -> prefs.setActiveFrame(itemId)
        }
        return true
    }

    suspend fun selectSpecies(speciesId: String) = prefs.setActiveSpecies(speciesId)
    suspend fun selectSound(soundId: String) = prefs.setActiveSound(soundId)
    suspend fun selectGlassTheme(themeId: String) = prefs.setActiveGlassTheme(themeId)
    suspend fun selectFrame(frameId: String) = prefs.setActiveFrame(frameId)

    fun currentLocalDayIndex(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)
    }

    suspend fun claimDailyGift(): DailyGiftClaimResult {
        val todayIndex = currentLocalDayIndex()
        val snap = prefs.getSnapshot()
        if (snap.lastDailyGiftDayIndex == todayIndex) {
            return DailyGiftClaimResult.AlreadyClaimed()
        }
        val unlocked = dao.observeUnlockedItems().first()
        val unlockedThemes = unlocked.filter { it.itemType == "THEME" }.map { it.itemId }.toSet()
        val unlockedSounds = unlocked.filter { it.itemType == "SOUND" }.map { it.itemId }.toSet()

        val reward = DailyGiftEngine.rollReward(
            unlockedThemeIds = unlockedThemes,
            unlockedSoundIds = unlockedSounds
        )
        val now = System.currentTimeMillis()
        val summary = when (reward) {
            is DailyGiftReward.Coins -> {
                prefs.adjustCoins(reward.amount)
                if (reward.isJackpot) {
                    "Jackpot! You received +${reward.amount} Focus Coins!"
                } else {
                    "Daily Gift opened: +${reward.amount} Focus Coins!"
                }
            }
            is DailyGiftReward.UnlockedTheme -> {
                dao.upsertUnlockedItem(
                    UnlockedItemEntity(
                        itemId = reward.theme.id,
                        itemType = "THEME",
                        unlockedAt = now,
                        synced = false
                    )
                )
                prefs.setActiveGlassTheme(reward.theme.id)
                "Rare Drop! Unlocked & equipped theme: ${reward.theme.title}!"
            }
            is DailyGiftReward.UnlockedSound -> {
                dao.upsertUnlockedItem(
                    UnlockedItemEntity(
                        itemId = reward.sound.id,
                        itemType = "SOUND",
                        unlockedAt = now,
                        synced = false
                    )
                )
                prefs.setActiveSound(reward.sound.id)
                "Rare Drop! Unlocked & selected music: ${reward.sound.title}!"
            }
        }

        prefs.setLastDailyGiftDayIndex(todayIndex)
        if (snap.supabaseUserId != null && !snap.supabaseAccessToken.isNullOrBlank() && SupabaseConfig.isConfigured) {
            runCatching { syncWithSupabase() }
        }
        return DailyGiftClaimResult.Claimed(reward, summary)
    }
    suspend fun setThemeMode(mode: String) = prefs.setThemeMode(mode)
    suspend fun setSoundVolume(volume: Float) = prefs.setSoundVolume(volume)
    suspend fun setPomodoroDurations(workMin: Int, breakMin: Int) = prefs.setPomodoroDurations(workMin, breakMin)
    suspend fun setDeepWorkDuration(minutes: Int) = prefs.setDeepWorkDuration(minutes)
    suspend fun setDailyFocusGoalMinutes(minutes: Int) = prefs.setDailyFocusGoalMinutes(minutes)
    suspend fun setStrictBlocking(enabled: Boolean) = prefs.setStrictBlocking(enabled)
    suspend fun setStrictDeepWorkSession(enabled: Boolean) = prefs.setStrictDeepWorkSession(enabled)

    // --- Authentication (Mandatory Verified Email via Supabase Confirmation Link) ---

    suspend fun createAccount(username: String, email: String, password: String): SyncResult {
        val cleanUser = username.trim()
        val cleanEmail = email.trim()

        if (cleanUser.length < 3) {
            return SyncResult.Error("Username must be at least 3 characters.")
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return SyncResult.Error("A valid email address is required for verification.")
        }
        if (password.length < 6) {
            return SyncResult.Error("Password must be at least 6 characters.")
        }
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to create verified accounts.")
        }

        val existingVerified = dao.findAccountByUsername(cleanUser)
        if (existingVerified != null && existingVerified.emailVerified) {
            return SyncResult.Error("Username \"$cleanUser\" is already registered on this device.")
        }

        return try {
            val res = supabaseApi.signUp(
                apiKey = SupabaseConfig.anonKey,
                body = AuthSignUpRequest(
                    email = cleanEmail,
                    password = password,
                    data = mapOf("username" to cleanUser)
                )
            )
            if (res.isSuccessful) {
                val body = res.body()
                val user = body?.user
                val token = body?.accessToken
                val refresh = body?.refreshToken
                val verified = user?.isVerified == true && token != null

                val salt = PasswordHasher.generateSalt()
                val hash = PasswordHasher.hashPassword(password, salt)
                dao.upsertAccount(
                    LocalAccountEntity(
                        id = body?.resolvedUserId ?: UUID.randomUUID().toString(),
                        username = cleanUser,
                        email = cleanEmail,
                        emailVerified = verified,
                        passwordSalt = salt,
                        passwordHash = hash,
                        createdAt = System.currentTimeMillis()
                    )
                )

                if (verified && user != null && refresh != null) {
                    prefs.saveAccountSession(
                        userId = user.id,
                        username = cleanUser,
                        email = cleanEmail,
                        emailVerified = true,
                        accessToken = token,
                        refreshToken = refresh
                    )
                    syncWithSupabase()
                    refreshStudyGroups()
                    SyncResult.Success("Account created & verified!", requiresEmailVerification = false)
                } else {
                    SyncResult.Success(
                        "Verification link sent to $cleanEmail. Open the email and click the Supabase confirmation link to activate your account.",
                        requiresEmailVerification = true
                    )
                }
            } else {
                val err = res.errorBody()?.string()?.take(180) ?: "HTTP ${res.code()}"
                SyncResult.Error("Sign up failed: $err")
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Unable to reach Supabase"}")
        }
    }

    suspend fun signIn(identifier: String, password: String): SyncResult {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty() || password.isEmpty()) {
            return SyncResult.Error("Enter your username or email and password.")
        }
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to sign in.")
        }

        val localByUsername = dao.findAccountByUsername(cleanId)
        var emailToUse = if (cleanId.contains("@")) cleanId else localByUsername?.email?.takeIf { it.isNotBlank() }
        if (emailToUse == null) {
            emailToUse = runCatching {
                val res = supabaseApi.getEmailByUsername(
                    apiKey = SupabaseConfig.anonKey,
                    body = UsernameLookupRequest(cleanId)
                )
                res.body()?.string()?.trim()?.trim('"')?.takeIf { it.contains("@") }
            }.getOrNull()
        }

        if (emailToUse == null) {
            return SyncResult.Error("No verified account found for \"$cleanId\".")
        }

        return try {
            val response = supabaseApi.signIn(
                apiKey = SupabaseConfig.anonKey,
                body = AuthSignInRequest(emailToUse, password)
            )
            if (response.isSuccessful) {
                val body = response.body()
                val token = body?.accessToken
                val refresh = body?.refreshToken
                val user = body?.user
                if (token != null && refresh != null && user != null) {
                    if (!user.isVerified) {
                        return SyncResult.Error("Email not verified yet. Open the verification link sent to $emailToUse first.")
                    }
                    val resolvedUsername = user.resolvedUsername
                        ?: localByUsername?.username
                        ?: emailToUse.substringBefore("@")
                    val salt = PasswordHasher.generateSalt()
                    dao.upsertAccount(
                        LocalAccountEntity(
                            id = user.id,
                            username = resolvedUsername,
                            email = user.email ?: emailToUse,
                            emailVerified = true,
                            passwordSalt = salt,
                            passwordHash = PasswordHasher.hashPassword(password, salt),
                            avatarPath = localByUsername?.avatarPath,
                            createdAt = localByUsername?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                    prefs.saveAccountSession(
                        userId = user.id,
                        username = resolvedUsername,
                        email = user.email ?: emailToUse,
                        emailVerified = true,
                        accessToken = token,
                        refreshToken = refresh,
                        avatarPath = localByUsername?.avatarPath
                    )
                    syncWithSupabase()
                    refreshStudyGroups()
                    SyncResult.Success("Signed in as $resolvedUsername")
                } else {
                    SyncResult.Error("Invalid response from Supabase Auth.")
                }
            } else {
                val errBody = response.errorBody()?.string()?.take(180) ?: "HTTP ${response.code()}"
                if (errBody.contains("Email not confirmed", ignoreCase = true)) {
                    SyncResult.Error("Email not verified yet. Click the verification link in your inbox or tap Resend Link.")
                } else {
                    SyncResult.Error("Sign in failed: $errBody")
                }
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Unable to reach Supabase"}")
        }
    }

    suspend fun resendVerificationLink(email: String): SyncResult {
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Supabase credentials are not configured.")
        }
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) {
            return SyncResult.Error("Enter the email address you registered with.")
        }
        return try {
            val res = supabaseApi.resendVerificationEmail(
                apiKey = SupabaseConfig.anonKey,
                body = ResendVerificationRequest(email = cleanEmail, type = "signup")
            )
            if (res.isSuccessful) {
                SyncResult.Success("Verification link resent to $cleanEmail. Check your inbox & spam folder.")
            } else {
                SyncResult.Error("Could not resend link (${res.code()}).")
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Unable to reach Supabase"}")
        }
    }

    suspend fun sendRecoveryLink(identifier: String): Pair<SyncResult, String?> {
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets for email recovery.") to null
        }
        val clean = identifier.trim()
        var email = if (clean.contains("@")) clean else dao.findAccountByUsername(clean)?.email
        if (email == null && !clean.contains("@")) {
            email = runCatching {
                supabaseApi.getEmailByUsername(
                    apiKey = SupabaseConfig.anonKey,
                    body = UsernameLookupRequest(clean)
                ).body()?.string()?.trim()?.trim('"')?.takeIf { it.contains("@") }
            }.getOrNull()
        }
        if (email.isNullOrBlank()) {
            return SyncResult.Error("No verified email found for \"$clean\".") to null
        }
        return try {
            val res = supabaseApi.recoverPassword(
                apiKey = SupabaseConfig.anonKey,
                body = RecoverPasswordRequest(email)
            )
            if (res.isSuccessful) {
                SyncResult.Success("Password recovery link sent to $email. Tap the link in your email to reset your password.") to email
            } else {
                SyncResult.Error("Recovery request failed (${res.code()}).") to email
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Unable to send recovery link"}") to email
        }
    }

    suspend fun completeAuthFromDeepLink(
        accessToken: String,
        refreshToken: String?,
        type: String?
    ): DeepLinkAuthResult {
        if (!SupabaseConfig.isConfigured || accessToken.isBlank()) {
            return DeepLinkAuthResult(SyncResult.Error("Invalid verification link."))
        }
        return try {
            val userRes = supabaseApi.getUser(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $accessToken"
            )
            val user = userRes.body()
            if (!userRes.isSuccessful || user == null) {
                return DeepLinkAuthResult(SyncResult.Error("Verification link expired or invalid (${userRes.code()})."))
            }
            val username = user.resolvedUsername
                ?: user.email?.let { dao.findAccountByEmail(it)?.username }
                ?: user.email?.substringBefore("@")
                ?: "Scholar"
            val email = user.email.orEmpty()
            val salt = PasswordHasher.generateSalt()
            dao.upsertAccount(
                LocalAccountEntity(
                    id = user.id,
                    username = username,
                    email = email,
                    emailVerified = true,
                    passwordSalt = salt,
                    passwordHash = PasswordHasher.hashPassword(UUID.randomUUID().toString(), salt),
                    createdAt = System.currentTimeMillis()
                )
            )
            prefs.saveAccountSession(
                userId = user.id,
                username = username,
                email = email,
                emailVerified = true,
                accessToken = accessToken,
                refreshToken = refreshToken
            )
            if (type.equals("recovery", ignoreCase = true)) {
                DeepLinkAuthResult(
                    syncResult = SyncResult.Success("Recovery link verified! Set your new password below."),
                    isRecoveryFlow = true,
                    accessToken = accessToken,
                    refreshToken = refreshToken
                )
            } else {
                syncWithSupabase()
                refreshStudyGroups()
                DeepLinkAuthResult(
                    syncResult = SyncResult.Success("Email verified & signed in as $username!")
                )
            }
        } catch (e: Exception) {
            DeepLinkAuthResult(SyncResult.Error("Failed to complete verification: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    suspend fun updatePasswordWithToken(
        accessToken: String,
        refreshToken: String?,
        newPassword: String
    ): SyncResult {
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Supabase credentials are not configured.")
        }
        if (newPassword.length < 6) {
            return SyncResult.Error("New password must be at least 6 characters.")
        }
        return try {
            val updateRes = supabaseApi.updateUser(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $accessToken",
                body = UpdateUserRequest(password = newPassword)
            )
            if (updateRes.isSuccessful) {
                val user = updateRes.body()
                if (user != null) {
                    val username = user.resolvedUsername
                        ?: user.email?.let { dao.findAccountByEmail(it)?.username }
                        ?: user.email?.substringBefore("@")
                        ?: "Scholar"
                    prefs.saveAccountSession(
                        userId = user.id,
                        username = username,
                        email = user.email,
                        emailVerified = true,
                        accessToken = accessToken,
                        refreshToken = refreshToken
                    )
                    syncWithSupabase()
                }
                SyncResult.Success("Password updated & account recovered!")
            } else {
                SyncResult.Error("Could not update password (${updateRes.code()}).")
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Password reset failed"}")
        }
    }

    suspend fun uploadProfilePicture(context: Context, uri: Uri): SyncResult = withContext(Dispatchers.IO) {
        val snap = prefs.getSnapshot()
        val key = snap.supabaseUserId ?: snap.username ?: "guest"
        val processed = AvatarStorageHelper.savePickedAvatar(context, uri, key)
            ?: return@withContext SyncResult.Error("Could not read selected image.")

        prefs.saveAvatar(processed.filePath, processed.base64Data)
        snap.supabaseUserId?.let { id ->
            dao.findAccountById(id)?.let { localAcc ->
                dao.upsertAccount(localAcc.copy(avatarPath = processed.filePath))
            }
        }
        if (!snap.supabaseAccessToken.isNullOrBlank() && SupabaseConfig.isConfigured) {
            runCatching { syncWithSupabase() }
        }
        SyncResult.Success("Profile picture updated!")
    }

    suspend fun signOut() {
        prefs.clearSession()
    }

    // --- Study Groups (Owner-only creation for anishpatra27@gmail.com) ---

    suspend fun createStudyGroup(name: String, description: String, subjectTag: String): SyncResult {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            return SyncResult.Error("Only the verified app developer can create study groups.")
        }
        val cleanName = name.trim()
        val cleanDesc = description.trim().ifEmpty { "Deep focus & accountability circle" }
        if (cleanName.length < 3) {
            return SyncResult.Error("Group name must be at least 3 characters.")
        }

        val now = System.currentTimeMillis()
        val groupId = "grp_${UUID.randomUUID()}"
        val userId = snap.supabaseUserId ?: return SyncResult.Error("Sign in required.")
        val hostUsername = snap.username?.trim()?.takeIf { it.isNotEmpty() } ?: "Anish"
        val group = StudyGroupEntity(
            id = groupId,
            name = cleanName,
            description = cleanDesc,
            subjectTag = subjectTag,
            ownerEmail = AppPreferences.OWNER_EMAIL,
            ownerUsername = hostUsername,
            createdBy = userId,
            createdAt = now,
            memberCount = 1,
            isJoined = true,
            synced = false
        )
        dao.upsertStudyGroup(group)
        dao.upsertGroupMember(
            StudyGroupMemberEntity(
                id = "${groupId}_$userId",
                groupId = groupId,
                userId = userId,
                username = hostUsername,
                avatarData = snap.avatarBase64,
                focusMinutes = dao.getTotalCompletedSeconds() / 60,
                joinedAt = now
            )
        )

        if (!snap.supabaseAccessToken.isNullOrBlank() && SupabaseConfig.isConfigured) {
            return try {
                var activeToken = snap.supabaseAccessToken
                val payload = listOf(
                    RemoteStudyGroupDto(
                        id = group.id,
                        name = group.name,
                        description = group.description,
                        subjectTag = group.subjectTag,
                        ownerEmail = group.ownerEmail,
                        ownerUsername = group.ownerUsername,
                        createdBy = group.createdBy,
                        createdAt = group.createdAt
                    )
                )
                var res = supabaseApi.upsertStudyGroup(
                    apiKey = SupabaseConfig.anonKey,
                    authHeader = "Bearer $activeToken",
                    body = payload
                )
                if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                    val refreshRes = supabaseApi.refreshToken(
                        SupabaseConfig.anonKey,
                        AuthRefreshRequest(snap.supabaseRefreshToken)
                    )
                    val refreshed = refreshRes.body()
                    if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                        activeToken = refreshed.accessToken
                        prefs.saveAccountSession(
                            userId = userId,
                            username = snap.username ?: "Anish",
                            email = snap.supabaseEmail,
                            emailVerified = snap.isEmailVerified,
                            accessToken = refreshed.accessToken,
                            refreshToken = refreshed.refreshToken,
                            avatarPath = snap.avatarPath,
                            avatarBase64 = snap.avatarBase64
                        )
                        res = supabaseApi.upsertStudyGroup(
                            apiKey = SupabaseConfig.anonKey,
                            authHeader = "Bearer $activeToken",
                            body = payload
                        )
                    }
                }
                if (res.isSuccessful) {
                    supabaseApi.upsertStudyGroupMember(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = listOf(
                            RemoteStudyGroupMemberDto(
                                id = "${groupId}_$userId",
                                groupId = groupId,
                                userId = userId,
                                username = hostUsername,
                                avatarData = snap.avatarBase64,
                                focusMinutes = dao.getTotalCompletedSeconds() / 60,
                                joinedAt = now
                            )
                        )
                    )
                    dao.upsertStudyGroup(group.copy(synced = true))
                    SyncResult.Success("Study group \"$cleanName\" created & synced!")
                } else {
                    val errText = runCatching { res.errorBody()?.string() }.getOrNull().orEmpty()
                    if (res.code() == 404) {
                        SyncResult.Error("Created locally; Supabase returned 404 (study_groups table missing). Tap SQL above & run it in Supabase SQL Editor.")
                    } else {
                        val detail = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errText)?.groupValues?.getOrNull(1)
                        SyncResult.Error("Created locally; Supabase rejected (${res.code()})${detail?.let { ": $it" } ?: ". Ensure owner SQL RLS is applied."}")
                    }
                }
            } catch (e: Exception) {
                SyncResult.Success("Study group \"$cleanName\" created locally.")
            }
        }
        return SyncResult.Success("Study group \"$cleanName\" created!")
    }

    suspend fun giftCoinsToUser(recipientIdentifier: String, amount: Int, note: String): SyncResult {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            return SyncResult.Error("Only the verified app developer can gift coins.")
        }
        val cleanRecipient = recipientIdentifier.trim()
        if (cleanRecipient.isEmpty()) {
            return SyncResult.Error("Enter a recipient username or email address.")
        }
        if (amount !in 1..100_000) {
            return SyncResult.Error("Gift amount must be between 1 and 100,000 coins.")
        }
        val token = snap.supabaseAccessToken
            ?: return SyncResult.Error("Sign in with your verified owner account to gift coins online.")
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Configure SUPABASE_URL and SUPABASE_ANON_KEY in Secrets first.")
        }

        return try {
            var activeToken = token
            var res = supabaseApi.giftCoinsToUser(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = GiftCoinsRpcRequest(
                    recipientIdentifier = cleanRecipient,
                    amount = amount,
                    note = note.trim()
                )
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Anish",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.giftCoinsToUser(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = GiftCoinsRpcRequest(cleanRecipient, amount, note.trim())
                    )
                }
            }
            if (res.isSuccessful) {
                val recipientName = res.body()?.string()?.trim()?.trim('"')?.ifBlank { cleanRecipient } ?: cleanRecipient
                SyncResult.Success("Gifted +$amount coins to $recipientName!")
            } else {
                val errText = runCatching { res.errorBody()?.string() }.getOrNull().orEmpty()
                if (res.code() == 404) {
                    SyncResult.Error("Coin gifting RPC not found (404). Run the updated SQL script in Supabase SQL Editor.")
                } else {
                    val detail = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errText)?.groupValues?.getOrNull(1)
                    SyncResult.Error(detail ?: "Could not send coin gift (${res.code()}).")
                }
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Failed to gift coins"}")
        }
    }

    suspend fun deleteStudyGroup(groupId: String): SyncResult {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            return SyncResult.Error("Only the app developer can delete study groups.")
        }
        dao.deleteStudyGroup(groupId)
        if (!snap.supabaseAccessToken.isNullOrBlank() && SupabaseConfig.isConfigured) {
            runCatching {
                supabaseApi.deleteStudyGroup(
                    apiKey = SupabaseConfig.anonKey,
                    authHeader = "Bearer ${snap.supabaseAccessToken}",
                    idFilter = "eq.$groupId"
                )
            }
        }
        return SyncResult.Success("Study group deleted.")
    }

    suspend fun addMemberToGroup(groupId: String, userIdentifier: String): SyncResult {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            return SyncResult.Error("Only the verified app developer can add users to study groups.")
        }
        val cleanIdentifier = userIdentifier.trim()
        if (cleanIdentifier.isEmpty()) {
            return SyncResult.Error("Enter a verified user's username or email.")
        }
        val token = snap.supabaseAccessToken
            ?: return SyncResult.Error("Sign in with your verified owner account to manage study group members.")
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Configure SUPABASE_URL and SUPABASE_ANON_KEY in Secrets first.")
        }

        return try {
            var activeToken = token
            var res = supabaseApi.ownerAddUserToGroup(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = AddGroupMemberRpcRequest(groupId = groupId, userIdentifier = cleanIdentifier)
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Anish",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.ownerAddUserToGroup(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = AddGroupMemberRpcRequest(groupId = groupId, userIdentifier = cleanIdentifier)
                    )
                }
            }
            if (res.isSuccessful) {
                val addedUsername = res.body()?.string()?.trim()?.trim('"')?.ifBlank { cleanIdentifier } ?: cleanIdentifier
                refreshStudyGroups()
                SyncResult.Success("Added $addedUsername to the group!")
            } else {
                val errText = runCatching { res.errorBody()?.string() }.getOrNull().orEmpty()
                if (res.code() == 404) {
                    SyncResult.Error("Owner group member RPC missing (404). Run the updated SQL script in Supabase SQL Editor.")
                } else {
                    val detail = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errText)?.groupValues?.getOrNull(1)
                    SyncResult.Error(detail ?: "Could not add user (${res.code()}).")
                }
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Failed to add user"}")
        }
    }

    suspend fun removeMemberFromGroup(groupId: String, userId: String, username: String): SyncResult {
        val snap = prefs.getSnapshot()
        if (!snap.isOwner) {
            return SyncResult.Error("Only the verified app developer can remove users from study groups.")
        }
        val token = snap.supabaseAccessToken
            ?: return SyncResult.Error("Sign in with your verified owner account to manage study group members.")
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Configure SUPABASE_URL and SUPABASE_ANON_KEY in Secrets first.")
        }

        return try {
            var activeToken = token
            var res = supabaseApi.ownerRemoveUserFromGroup(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = RemoveGroupMemberRpcRequest(groupId = groupId, userId = userId)
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Anish",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.ownerRemoveUserFromGroup(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = RemoveGroupMemberRpcRequest(groupId = groupId, userId = userId)
                    )
                }
            }
            if (res.isSuccessful) {
                dao.removeGroupMember(groupId, userId)
                refreshStudyGroups()
                SyncResult.Success("Removed $username from the group.")
            } else {
                val errText = runCatching { res.errorBody()?.string() }.getOrNull().orEmpty()
                if (res.code() == 404) {
                    SyncResult.Error("Owner remove member RPC missing (404). Run the updated SQL script in Supabase SQL Editor.")
                } else {
                    val detail = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errText)?.groupValues?.getOrNull(1)
                    SyncResult.Error(detail ?: "Could not remove member (${res.code()}).")
                }
            }
        } catch (e: Exception) {
            SyncResult.Error("Network error: ${e.localizedMessage ?: "Failed to remove user"}")
        }
    }

    suspend fun refreshStudyGroups(): SyncResult {
        val snap = prefs.getSnapshot()
        if (!SupabaseConfig.isConfigured || snap.supabaseAccessToken.isNullOrBlank()) {
            return SyncResult.Success("Loaded local study groups.")
        }
        return try {
            val authHeader = "Bearer ${snap.supabaseAccessToken}"
            if (snap.isOwner && !snap.supabaseUserId.isNullOrBlank()) {
                val unsynced = dao.getUnsyncedStudyGroups()
                unsynced.forEach { localGroup ->
                    val pushRes = runCatching {
                        supabaseApi.upsertStudyGroup(
                            apiKey = SupabaseConfig.anonKey,
                            authHeader = authHeader,
                            body = listOf(
                                RemoteStudyGroupDto(
                                    id = localGroup.id,
                                    name = localGroup.name,
                                    description = localGroup.description,
                                    subjectTag = localGroup.subjectTag,
                                    ownerEmail = localGroup.ownerEmail,
                                    ownerUsername = localGroup.ownerUsername.ifBlank { snap.username ?: "Anish" },
                                    createdBy = snap.supabaseUserId,
                                    createdAt = localGroup.createdAt
                                )
                            )
                        )
                    }.getOrNull()
                    if (pushRes?.isSuccessful == true) {
                        dao.upsertStudyGroup(localGroup.copy(synced = true))
                    }
                }
            }
            val groupsRes = supabaseApi.getStudyGroups(SupabaseConfig.anonKey, authHeader)
            val membersRes = supabaseApi.getStudyGroupMembers(SupabaseConfig.anonKey, authHeader)
            if (!groupsRes.isSuccessful && groupsRes.code() == 404) {
                return SyncResult.Error("Study groups table missing in Supabase (404). Tap \"SQL RLS\" and run the setup script in Supabase SQL Editor.")
            }
            if (groupsRes.isSuccessful) {
                val remoteMembers = membersRes.body().orEmpty()
                val memberEntities = remoteMembers.map {
                    StudyGroupMemberEntity(
                        id = it.id,
                        groupId = it.groupId,
                        userId = it.userId,
                        username = it.username,
                        avatarData = it.avatarData,
                        focusMinutes = it.focusMinutes,
                        joinedAt = it.joinedAt
                    )
                }
                if (membersRes.isSuccessful) {
                    dao.clearStudyGroupMembers()
                }
                if (memberEntities.isNotEmpty()) dao.upsertGroupMembers(memberEntities)

                val myUserId = snap.supabaseUserId
                val groupEntities = groupsRes.body().orEmpty().map { g ->
                    val membersForGroup = remoteMembers.filter { it.groupId == g.id }
                    val resolvedOwnerName = g.ownerUsername.trim().takeIf { it.isNotEmpty() }
                        ?: membersForGroup.firstOrNull { it.userId == g.createdBy }?.username
                        ?: "Anish"
                    StudyGroupEntity(
                        id = g.id,
                        name = g.name,
                        description = g.description,
                        subjectTag = g.subjectTag,
                        ownerEmail = g.ownerEmail,
                        ownerUsername = resolvedOwnerName,
                        createdBy = g.createdBy,
                        createdAt = g.createdAt,
                        memberCount = membersForGroup.size,
                        isJoined = membersForGroup.any { it.userId == myUserId },
                        synced = true
                    )
                }
                dao.clearSyncedStudyGroups()
                if (groupEntities.isNotEmpty()) dao.upsertStudyGroups(groupEntities)
                SyncResult.Success("Study groups synced!")
            } else {
                SyncResult.Error("Could not refresh groups (${groupsRes.code()}).")
            }
        } catch (e: Exception) {
            SyncResult.Error("Offline: showing cached study groups.")
        }
    }

    // --- Supabase Cross-Device Data Sync ---

    suspend fun syncWithSupabase(): SyncResult {
        if (!SupabaseConfig.isConfigured) {
            return SyncResult.Error("Supabase credentials not configured in AI Studio Secrets.")
        }
        val snapshot = prefs.getSnapshot()
        val userId = snapshot.supabaseUserId
            ?: return SyncResult.Error("Sign in with an email-verified account to sync across devices.")
        var token = snapshot.supabaseAccessToken
            ?: return SyncResult.Error("Link & verify an email to sync this local account with Supabase.")

        suspend fun executeSync(authHeader: String): SyncResult {
            val apiKey = SupabaseConfig.anonKey
            val eqUser = "eq.$userId"

            val unsyncedTags = dao.getUnsyncedTags()
            if (unsyncedTags.isNotEmpty()) {
                val tagPayload = unsyncedTags.map {
                    RemoteTagDto(
                        id = "${userId}_${it.id}",
                        userId = userId,
                        name = it.name,
                        colorHex = it.colorHex,
                        isDefault = it.isDefault
                    )
                }
                val res = supabaseApi.upsertTags(apiKey, authHeader, body = tagPayload)
                if (res.code() == 401) return SyncResult.Error("UNAUTHORIZED")
                if (!res.isSuccessful) return SyncResult.Error("Tag sync failed (${res.code()})")
                dao.markTagsSynced(unsyncedTags.map { it.id })
            }

            val unsyncedSessions = dao.getUnsyncedSessions()
            if (unsyncedSessions.isNotEmpty()) {
                val sessionPayload = unsyncedSessions.map {
                    RemoteSessionDto(
                        id = it.id,
                        userId = userId,
                        mode = it.mode,
                        plannedSeconds = it.plannedSeconds,
                        actualSeconds = it.actualSeconds,
                        status = it.status,
                        speciesId = it.speciesId,
                        tagId = it.tagId,
                        tagName = it.tagName,
                        tagColorHex = it.tagColorHex,
                        coinsEarned = it.coinsEarned,
                        startedAt = it.startedAt,
                        endedAt = it.endedAt
                    )
                }
                val res = supabaseApi.upsertSessions(apiKey, authHeader, body = sessionPayload)
                if (res.code() == 401) return SyncResult.Error("UNAUTHORIZED")
                if (!res.isSuccessful) return SyncResult.Error("Session sync failed (${res.code()})")
                dao.markSessionsSynced(unsyncedSessions.map { it.id })
            }

            val unsyncedItems = dao.getUnsyncedItems()
            if (unsyncedItems.isNotEmpty()) {
                val itemPayload = unsyncedItems.map {
                    RemoteUnlockedItemDto(
                        id = "${userId}_${it.itemId}",
                        userId = userId,
                        itemId = it.itemId,
                        itemType = it.itemType,
                        unlockedAt = it.unlockedAt
                    )
                }
                val res = supabaseApi.upsertUnlockedItems(apiKey, authHeader, body = itemPayload)
                if (res.code() == 401) return SyncResult.Error("UNAUTHORIZED")
                if (!res.isSuccessful) return SyncResult.Error("Unlock sync failed (${res.code()})")
                dao.markItemsSynced(unsyncedItems.map { it.itemId })
            }

            // Claim any pending developer coin gifts for this user before pushing profile balance
            var giftedCoinsReceived = 0
            val giftsRes = runCatching {
                supabaseApi.getUnclaimedCoinGifts(apiKey, authHeader, eqUser)
            }.getOrNull()
            if (giftsRes?.isSuccessful == true) {
                val unclaimed = giftsRes.body().orEmpty()
                if (unclaimed.isNotEmpty()) {
                    giftedCoinsReceived = unclaimed.sumOf { it.amount.coerceAtLeast(0) }
                    if (giftedCoinsReceived > 0 && !snapshot.isOwner) {
                        prefs.adjustCoins(giftedCoinsReceived)
                    }
                    unclaimed.forEach { gift ->
                        runCatching {
                            supabaseApi.markCoinGiftClaimed(
                                apiKey = apiKey,
                                authHeader = authHeader,
                                idFilter = "eq.${gift.id}",
                                body = ClaimGiftPatchDto(true)
                            )
                        }
                    }
                }
            }

            val latest = prefs.getSnapshot()
            val totalCompletedMinutes = dao.getTotalCompletedSeconds() / 60
            val currentSeasonId = SeasonHelper.currentSeasonId()
            val seasonCompletedMinutes = dao.getCompletedSecondsSince(SeasonHelper.currentQuarterStartMs()) / 60
            val completedSessions = dao.observeAllSessions().first().filter { it.status == "COMPLETED" }
            val streakSummary = FocusStreakCalculator.calculateStreaks(
                completedSessions = completedSessions,
                dailyGoalMinutes = latest.dailyFocusGoalMinutes
            )
            val recentStream = buildRecentFocusStream(completedSessions)
            val profilePayload = listOf(
                RemoteProfileDto(
                    userId = userId,
                    username = latest.username ?: latest.supabaseEmail?.substringBefore("@") ?: "Scholar",
                    email = latest.supabaseEmail,
                    avatarData = latest.avatarBase64,
                    coinBalance = if (latest.isOwner) 999_999 else latest.coinBalance,
                    activeSpeciesId = latest.activeSpeciesId,
                    activeThemeId = latest.activeGlassThemeId,
                    activeFrameId = latest.activeFrameId,
                    totalFocusMinutes = totalCompletedMinutes,
                    seasonId = currentSeasonId,
                    seasonFocusMinutes = seasonCompletedMinutes,
                    currentStreakDays = streakSummary.currentStreakDays,
                    longestStreakDays = streakSummary.longestStreakDays,
                    recentFocusStream = recentStream,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val profileRes = supabaseApi.upsertProfile(apiKey, authHeader, body = profilePayload)
            if (!profileRes.isSuccessful) {
                return SyncResult.Error("Profile sync failed (${profileRes.code()}). Ensure updated SQL schema is applied.")
            }

            // Pull remote profile avatar & frame if local is empty/starter
            val remoteProfileRes = supabaseApi.getProfile(apiKey, authHeader, eqUser)
            if (remoteProfileRes.isSuccessful) {
                val remoteProf = remoteProfileRes.body()?.firstOrNull()
                if (remoteProf != null && latest.avatarBase64.isNullOrBlank() && !remoteProf.avatarData.isNullOrBlank()) {
                    prefs.saveAvatar("", remoteProf.avatarData)
                }
                if (remoteProf != null && latest.activeFrameId == ProfileFrameId.NONE.id &&
                    remoteProf.activeFrameId.isNotBlank() && remoteProf.activeFrameId != ProfileFrameId.NONE.id
                ) {
                    prefs.setActiveFrame(remoteProf.activeFrameId)
                }
            }

            val remoteSessionsRes = supabaseApi.getSessions(apiKey, authHeader, userIdFilter = eqUser)
            if (remoteSessionsRes.isSuccessful) {
                val remoteSessions = remoteSessionsRes.body().orEmpty().map {
                    FocusSessionEntity(
                        id = it.id,
                        userId = it.userId,
                        mode = it.mode,
                        plannedSeconds = it.plannedSeconds,
                        actualSeconds = it.actualSeconds,
                        status = it.status,
                        speciesId = it.speciesId,
                        tagId = it.tagId,
                        tagName = it.tagName,
                        tagColorHex = it.tagColorHex,
                        coinsEarned = it.coinsEarned,
                        startedAt = it.startedAt,
                        endedAt = it.endedAt,
                        synced = true
                    )
                }
                if (remoteSessions.isNotEmpty()) dao.upsertSessions(remoteSessions)
            }

            val remoteItemsRes = supabaseApi.getUnlockedItems(apiKey, authHeader, userIdFilter = eqUser)
            if (remoteItemsRes.isSuccessful) {
                val remoteItems = remoteItemsRes.body().orEmpty().map {
                    UnlockedItemEntity(
                        itemId = it.itemId,
                        itemType = it.itemType,
                        unlockedAt = it.unlockedAt,
                        synced = true
                    )
                }
                if (remoteItems.isNotEmpty()) dao.upsertUnlockedItems(remoteItems)
            }

            prefs.updateLastSyncAt(System.currentTimeMillis())
            val msg = if (giftedCoinsReceived > 0) {
                "Synced with Supabase • Received +$giftedCoinsReceived gifted coins!"
            } else {
                "Synced with Supabase"
            }
            return SyncResult.Success(msg)
        }

        return try {
            var result = executeSync("Bearer $token")
            if (result is SyncResult.Error && result.message == "UNAUTHORIZED") {
                val refreshToken = snapshot.supabaseRefreshToken
                if (refreshToken != null) {
                    val refreshRes = supabaseApi.refreshToken(
                        SupabaseConfig.anonKey,
                        AuthRefreshRequest(refreshToken)
                    )
                    if (refreshRes.isSuccessful) {
                        val newSession = refreshRes.body()
                        if (newSession?.accessToken != null && newSession.refreshToken != null) {
                            prefs.saveAccountSession(
                                userId = userId,
                                username = snapshot.username ?: "Scholar",
                                email = snapshot.supabaseEmail,
                                emailVerified = snapshot.isEmailVerified,
                                accessToken = newSession.accessToken,
                                refreshToken = newSession.refreshToken,
                                avatarPath = snapshot.avatarPath,
                                avatarBase64 = snapshot.avatarBase64
                            )
                            token = newSession.accessToken
                            result = executeSync("Bearer $token")
                        }
                    }
                }
            }
            result
        } catch (e: Exception) {
            SyncResult.Error("Sync error: ${e.localizedMessage ?: "Network unavailable"}")
        }
    }

    suspend fun fetchLeaderboard(limit: Int = 50): LeaderboardFetchResult {
        val snap = prefs.getSnapshot()
        if (!SupabaseConfig.isConfigured || snap.supabaseAccessToken.isNullOrBlank()) {
            return LeaderboardFetchResult(
                message = "Showing local & cached study rankings. Sign in with verified email for global sync.",
                isError = false
            )
        }
        return try {
            var activeToken = snap.supabaseAccessToken
            // Sync latest study time to user_profiles before pulling global rankings
            runCatching { syncWithSupabase() }
            var res = supabaseApi.getStudyLeaderboard(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = LeaderboardRpcRequest(limit = limit.coerceIn(1, 100))
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Scholar",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.getStudyLeaderboard(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = LeaderboardRpcRequest(limit = limit.coerceIn(1, 100))
                    )
                }
            }
            if (res.isSuccessful) {
                val entries = res.body().orEmpty()
                val quarterLabel = SeasonHelper.currentSeasonLabel()
                LeaderboardFetchResult(
                    entries = entries,
                    message = "$quarterLabel rankings synced (${entries.size} scholars)",
                    isError = false
                )
            } else if (res.code() == 404) {
                LeaderboardFetchResult(
                    message = "Leaderboard RPC missing (404). Run the updated Supabase SQL setup script.",
                    isError = true,
                    needsSqlSetup = true
                )
            } else {
                LeaderboardFetchResult(
                    message = "Could not load cloud leaderboard (${res.code()}). Showing local rankings.",
                    isError = true
                )
            }
        } catch (e: Exception) {
            LeaderboardFetchResult(
                message = "Offline: showing cached study rankings.",
                isError = false
            )
        }
    }

    suspend fun fetchHallOfFame(limit: Int = 60): HallOfFameFetchResult {
        val snap = prefs.getSnapshot()
        if (!SupabaseConfig.isConfigured || snap.supabaseAccessToken.isNullOrBlank()) {
            return HallOfFameFetchResult(
                message = "Sign in with a verified email to view archived 3-month champions.",
                isError = false
            )
        }
        return try {
            var activeToken = snap.supabaseAccessToken
            var res = supabaseApi.getHallOfFame(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = LeaderboardRpcRequest(limit = limit.coerceIn(1, 120))
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Scholar",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.getHallOfFame(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = LeaderboardRpcRequest(limit = limit.coerceIn(1, 120))
                    )
                }
            }
            if (res.isSuccessful) {
                val winners = res.body().orEmpty()
                HallOfFameFetchResult(
                    winners = winners,
                    message = if (winners.isEmpty()) {
                        "No completed 3-month seasons yet. Top 3 winners are archived at each quarter reset."
                    } else {
                        "Loaded 3-month champions archive"
                    },
                    isError = false
                )
            } else if (res.code() == 404) {
                HallOfFameFetchResult(
                    message = "Hall of Fame RPC missing (404). Run the updated SQL setup script.",
                    isError = true,
                    needsSqlSetup = true
                )
            } else {
                HallOfFameFetchResult(
                    message = "Could not load champions archive (${res.code()}).",
                    isError = true
                )
            }
        } catch (e: Exception) {
            HallOfFameFetchResult(
                message = "Offline: cannot reach 3-month champions archive.",
                isError = false
            )
        }
    }

    private fun buildRecentFocusStream(completedSessions: List<FocusSessionEntity>): String =
        completedSessions
            .take(4)
            .joinToString(" • ") { s ->
                val mins = (s.actualSeconds / 60).coerceAtLeast(1)
                "${s.tagName} ${mins}m"
            }

    suspend fun buildLocalPublicProfile(): PublicUserProfileDto {
        val snap = prefs.getSnapshot()
        val allSessions = dao.observeAllSessions().first()
        val completed = allSessions.filter { it.status == "COMPLETED" }
        val streaks = FocusStreakCalculator.calculateStreaks(
            completedSessions = completed,
            dailyGoalMinutes = snap.dailyFocusGoalMinutes
        )
        val totalMinutes = completed.sumOf { it.actualSeconds } / 60
        val seasonMinutes = dao.getCompletedSecondsSince(SeasonHelper.currentQuarterStartMs()) / 60
        return PublicUserProfileDto(
            userId = snap.supabaseUserId ?: "local",
            username = snap.username ?: snap.supabaseEmail?.substringBefore("@") ?: "Local Scholar",
            avatarData = snap.avatarBase64,
            activeSpeciesId = snap.activeSpeciesId,
            activeFrameId = snap.activeFrameId,
            totalFocusMinutes = totalMinutes,
            seasonId = SeasonHelper.currentSeasonId(),
            seasonFocusMinutes = seasonMinutes,
            currentStreakDays = streaks.currentStreakDays,
            longestStreakDays = streaks.longestStreakDays,
            recentFocusStream = buildRecentFocusStream(completed),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun fetchPublicUserProfile(userId: String): PublicUserProfileDto? {
        val snap = prefs.getSnapshot()
        if (userId == "local" || userId == snap.supabaseUserId) {
            return buildLocalPublicProfile()
        }
        val memberFallback = dao.observeAllGroupMembers().first().firstOrNull { it.userId == userId }
        val fallbackProfile = memberFallback?.let {
            PublicUserProfileDto(
                userId = it.userId,
                username = it.username,
                avatarData = it.avatarData,
                totalFocusMinutes = it.focusMinutes
            )
        }
        val token = snap.supabaseAccessToken
        if (!SupabaseConfig.isConfigured || token.isNullOrBlank()) {
            return fallbackProfile
        }
        return try {
            var activeToken = token
            var res = supabaseApi.getPublicUserProfile(
                apiKey = SupabaseConfig.anonKey,
                authHeader = "Bearer $activeToken",
                body = PublicProfileRpcRequest(userId)
            )
            if (res.code() == 401 && !snap.supabaseRefreshToken.isNullOrBlank()) {
                val refreshRes = supabaseApi.refreshToken(
                    SupabaseConfig.anonKey,
                    AuthRefreshRequest(snap.supabaseRefreshToken)
                )
                val refreshed = refreshRes.body()
                if (refreshRes.isSuccessful && refreshed?.accessToken != null && refreshed.refreshToken != null) {
                    activeToken = refreshed.accessToken
                    prefs.saveAccountSession(
                        userId = snap.supabaseUserId ?: "",
                        username = snap.username ?: "Scholar",
                        email = snap.supabaseEmail,
                        emailVerified = snap.isEmailVerified,
                        accessToken = refreshed.accessToken,
                        refreshToken = refreshed.refreshToken,
                        avatarPath = snap.avatarPath,
                        avatarBase64 = snap.avatarBase64
                    )
                    res = supabaseApi.getPublicUserProfile(
                        apiKey = SupabaseConfig.anonKey,
                        authHeader = "Bearer $activeToken",
                        body = PublicProfileRpcRequest(userId)
                    )
                }
            }
            if (res.isSuccessful) {
                res.body()?.firstOrNull() ?: fallbackProfile
            } else {
                fallbackProfile
            }
        } catch (_: Exception) {
            fallbackProfile
        }
    }

    /**
     * Clears old temporary & synced caches every 3 days (259,200,000 ms) and fetches
     * fresh data from Supabase while strictly preserving unsynced sessions and auth state.
     */
    suspend fun refreshCachesIfDue(context: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val snap = prefs.getSnapshot()
        if (!force && snap.lastCacheRefreshAt > 0L && (now - snap.lastCacheRefreshAt) < threeDaysMs) {
            return@withContext false
        }

        runCatching {
            context.cacheDir?.listFiles()?.forEach { child: File ->
                child.deleteRecursively()
            }
        }
        runCatching {
            dao.deleteOldDistractionLogs(now - threeDaysMs)
        }

        val isOnlineAuthenticated = SupabaseConfig.isConfigured &&
            !snap.supabaseUserId.isNullOrBlank() &&
            !snap.supabaseAccessToken.isNullOrBlank()

        if (isOnlineAuthenticated) {
            // Ensure any unsynced local sessions/items are safely pushed before pruning synced cache rows.
            val pushSync = syncWithSupabase()
            if (pushSync is SyncResult.Success) {
                runCatching { dao.deleteSyncedSessions() }
                runCatching { dao.clearStudyGroupMembers() }
                runCatching { dao.clearSyncedStudyGroups() }
                runCatching { syncWithSupabase() }
                runCatching { refreshStudyGroups() }
                runCatching { fetchLeaderboard() }
                runCatching { fetchHallOfFame() }
            }
        } else {
            runCatching { dao.clearStudyGroupMembers() }
            runCatching { dao.clearSyncedStudyGroups() }
        }

        prefs.updateLastCacheRefreshAt(now)
        true
    }
}
