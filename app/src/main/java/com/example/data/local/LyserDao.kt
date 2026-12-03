package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LyserDao {
    // Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE synced = 0")
    suspend fun getUnsyncedSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<FocusSessionEntity>)

    @Query("UPDATE focus_sessions SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSessionsSynced(ids: List<String>)

    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM focus_sessions WHERE status = 'COMPLETED'")
    suspend fun getTotalCompletedSeconds(): Int

    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM focus_sessions WHERE status = 'COMPLETED' AND startedAt >= :sinceMs")
    suspend fun getCompletedSecondsSince(sinceMs: Long): Int

    @Query("DELETE FROM focus_sessions WHERE synced = 1")
    suspend fun deleteSyncedSessions()

    // Tags
    @Query("SELECT * FROM focus_tags ORDER BY isDefault DESC, name ASC")
    fun observeAllTags(): Flow<List<FocusTagEntity>>

    @Query("SELECT COUNT(*) FROM focus_tags")
    suspend fun getTagCount(): Int

    @Query("SELECT * FROM focus_tags WHERE synced = 0")
    suspend fun getUnsyncedTags(): List<FocusTagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(tag: FocusTagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTags(tags: List<FocusTagEntity>)

    @Query("DELETE FROM focus_tags WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomTag(id: String)

    @Query("UPDATE focus_tags SET synced = 1 WHERE id IN (:ids)")
    suspend fun markTagsSynced(ids: List<String>)

    // Blocked Apps
    @Query("SELECT * FROM blocked_apps ORDER BY isBlocked DESC, appLabel ASC")
    fun observeBlockedApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT packageName FROM blocked_apps WHERE isBlocked = 1")
    suspend fun getBlockedPackageNames(): List<String>

    @Query("SELECT * FROM blocked_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getBlockedApp(pkg: String): BlockedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedApp(app: BlockedAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedApps(apps: List<BlockedAppEntity>)

    @Query("UPDATE blocked_apps SET isBlocked = :blocked WHERE packageName = :pkg")
    suspend fun setAppBlocked(pkg: String, blocked: Boolean)

    @Query("UPDATE blocked_apps SET blockAttemptsCount = blockAttemptsCount + 1, lastBlockedAt = :timestamp WHERE packageName = :pkg")
    suspend fun incrementBlockAttempt(pkg: String, timestamp: Long)

    // Unlocked Items
    @Query("SELECT * FROM unlocked_items")
    fun observeUnlockedItems(): Flow<List<UnlockedItemEntity>>

    @Query("SELECT COUNT(*) FROM unlocked_items")
    suspend fun getUnlockedCount(): Int

    @Query("SELECT * FROM unlocked_items WHERE synced = 0")
    suspend fun getUnsyncedItems(): List<UnlockedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedItem(item: UnlockedItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlockedItems(items: List<UnlockedItemEntity>)

    @Query("UPDATE unlocked_items SET synced = 1 WHERE itemId IN (:ids)")
    suspend fun markItemsSynced(ids: List<String>)

    // Distraction Logs
    @Query("SELECT * FROM distraction_logs ORDER BY blockedAt DESC LIMIT 50")
    fun observeRecentDistractions(): Flow<List<DistractionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistractionLog(log: DistractionLogEntity)

    @Query("DELETE FROM distraction_logs WHERE blockedAt < :cutoffMs")
    suspend fun deleteOldDistractionLogs(cutoffMs: Long)

    // Local Accounts (Username + Optional Verified Email)
    @Query("SELECT * FROM local_accounts WHERE lower(username) = lower(:username) LIMIT 1")
    suspend fun findAccountByUsername(username: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun findAccountByEmail(email: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE id = :id LIMIT 1")
    suspend fun findAccountById(id: String): LocalAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: LocalAccountEntity)

    @Query("DELETE FROM local_accounts WHERE email IS NULL OR trim(email) = '' OR emailVerified = 0")
    suspend fun deleteUnverifiedAccounts(): Int

    // Study Groups
    @Query("SELECT * FROM study_groups ORDER BY createdAt DESC")
    fun observeStudyGroups(): Flow<List<StudyGroupEntity>>

    @Query("SELECT * FROM study_groups WHERE synced = 0")
    suspend fun getUnsyncedStudyGroups(): List<StudyGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyGroup(group: StudyGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyGroups(groups: List<StudyGroupEntity>)

    @Query("DELETE FROM study_groups WHERE id = :groupId")
    suspend fun deleteStudyGroup(groupId: String)

    @Query("UPDATE study_groups SET isJoined = :joined, memberCount = memberCount + :delta WHERE id = :groupId")
    suspend fun updateGroupMembership(groupId: String, joined: Boolean, delta: Int)

    @Query("SELECT * FROM study_group_members WHERE groupId = :groupId ORDER BY focusMinutes DESC")
    fun observeGroupMembers(groupId: String): Flow<List<StudyGroupMemberEntity>>

    @Query("SELECT * FROM study_group_members ORDER BY focusMinutes DESC")
    fun observeAllGroupMembers(): Flow<List<StudyGroupMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupMember(member: StudyGroupMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupMembers(members: List<StudyGroupMemberEntity>)

    @Query("DELETE FROM study_group_members WHERE groupId = :groupId AND userId = :userId")
    suspend fun removeGroupMember(groupId: String, userId: String)

    @Query("DELETE FROM study_group_members")
    suspend fun clearStudyGroupMembers()

    @Query("DELETE FROM study_groups WHERE synced = 1")
    suspend fun clearSyncedStudyGroups()
}
