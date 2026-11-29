package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        FocusTagEntity::class,
        BlockedAppEntity::class,
        UnlockedItemEntity::class,
        DistractionLogEntity::class,
        LocalAccountEntity::class,
        StudyGroupEntity::class,
        StudyGroupMemberEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LyserDatabase : RoomDatabase() {
    abstract fun lyserDao(): LyserDao
}
