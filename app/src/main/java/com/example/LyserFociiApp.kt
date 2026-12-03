package com.example

import android.app.Application
import androidx.room.Room
import com.example.audio.SoundscapeEngine
import com.example.data.FocusRepository
import com.example.data.local.LyserDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.SupabaseClientFactory
import com.example.service.FocusSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Application) {
    private val database: LyserDatabase = Room.databaseBuilder(
        context,
        LyserDatabase::class.java,
        "lyserfocii.db"
    )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val preferencesRepository = UserPreferencesRepository(context)
    private val supabaseApi = SupabaseClientFactory.create()

    val repository = FocusRepository(
        dao = database.lyserDao(),
        prefs = preferencesRepository,
        supabaseApi = supabaseApi
    )

    val soundscapeEngine = SoundscapeEngine()
    val sessionManager = FocusSessionManager(context, repository)
}

class LyserFociiApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureDefaultsSeeded()
            container.repository.refreshCachesIfDue(this@LyserFociiApp)
        }
    }
}
