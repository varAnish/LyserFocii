package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val mode: String, // POMODORO, DEEP_WORK, STOPWATCH
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val status: String, // COMPLETED, WITHERED
    val speciesId: String,
    val tagId: String,
    val tagName: String,
    val tagColorHex: String,
    val coinsEarned: Int,
    val startedAt: Long,
    val endedAt: Long,
    val synced: Boolean = false
)

@Entity(tableName = "focus_tags")
data class FocusTagEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val name: String,
    val colorHex: String,
    val isDefault: Boolean = false,
    val synced: Boolean = false
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val category: String,
    val isBlocked: Boolean = false,
    val blockAttemptsCount: Int = 0,
    val lastBlockedAt: Long = 0L
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // SPECIES, SOUND, THEME
    val unlockedAt: Long,
    val synced: Boolean = false
)

@Entity(tableName = "distraction_logs")
data class DistractionLogEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val appLabel: String,
    val blockedAt: Long,
    val sessionId: String?
)

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val email: String? = null,
    val emailVerified: Boolean = false,
    val passwordSalt: String,
    val passwordHash: String,
    val avatarPath: String? = null,
    val createdAt: Long
)

@Entity(tableName = "study_groups")
data class StudyGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val subjectTag: String,
    val ownerEmail: String,
    val ownerUsername: String = "Anish",
    val createdBy: String,
    val createdAt: Long,
    val memberCount: Int = 1,
    val isJoined: Boolean = false,
    val synced: Boolean = false
)

@Entity(tableName = "study_group_members")
data class StudyGroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val userId: String,
    val username: String,
    val avatarData: String? = null,
    val focusMinutes: Int = 0,
    val joinedAt: Long
)
