package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.LyserFociiApp
import com.example.MainActivity
import com.example.R
import com.example.blocker.FocusOverlayManager
import com.example.blocker.InstalledAppsHelper
import com.example.blocker.UsageStatsMonitor
import com.example.data.model.SessionPhase
import com.example.data.model.SoundscapeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class FocusForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_FOCUS"
        const val ACTION_STOP = "com.example.action.STOP_FOCUS"
        const val ACTION_SYNC_AUDIO = "com.example.action.SYNC_AUDIO"
        const val ACTION_ABANDON = "com.example.action.ABANDON_FOCUS"
        private const val CHANNEL_ID = "lyserfocii_focus_channel"
        private const val NOTIFICATION_ID = 1042
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var blockerJob: Job? = null
    private var overlayManager: FocusOverlayManager? = null
    private var usageMonitor: UsageStatsMonitor? = null
    private var lastLoggedPackage: String? = null
    private var lastLoggedAt: Long = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val container = (application as LyserFociiApp).container
        usageMonitor = UsageStatsMonitor(this)
        overlayManager = FocusOverlayManager(this) {
            container.sessionManager.abandonWithWither("Session abandoned from Focus Shield.")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = (application as LyserFociiApp).container
        when (intent?.action) {
            ACTION_STOP -> {
                stopAllLoops()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_ABANDON -> {
                container.sessionManager.abandonWithWither()
                stopAllLoops()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC_AUDIO -> {
                syncSoundscape()
                return START_STICKY
            }
            ACTION_START, null -> {
                usageMonitor?.clearCachedEvent()
                startForeground(NOTIFICATION_ID, buildNotification(container.sessionManager.state.value))
                startTimerLoop()
                startBlockerLoop()
                syncSoundscape()
            }
        }
        return START_STICKY
    }

    private fun startTimerLoop() {
        if (timerJob?.isActive == true) return
        val container = (application as LyserFociiApp).container
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val current = container.sessionManager.state.value
                if (!current.isRunning) {
                    stopAllLoops()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                container.sessionManager.tickOneSecond()
                val updated = container.sessionManager.state.value
                if (updated.isRunning) {
                    notifManager.notify(NOTIFICATION_ID, buildNotification(updated))
                }
            }
        }
    }

    private fun startBlockerLoop() {
        if (blockerJob?.isActive == true) return
        val container = (application as LyserFociiApp).container
        val pm = packageManager

        blockerJob = serviceScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(350L)
                val timerState = container.sessionManager.state.value
                if (!timerState.isRunning || timerState.isPaused || timerState.phase == SessionPhase.BREAK) {
                    overlayManager?.dismiss()
                    continue
                }

                val prefs = container.repository.preferencesFlow.first()
                if (!InstalledAppsHelper.hasUsageStatsPermission(this@FocusForegroundService)) {
                    continue
                }

                val latestEvent = usageMonitor?.getLatestForegroundEvent()
                val blockedSet = container.repository.getBlockedPackageNames()
                val hasOverlay = InstalledAppsHelper.hasOverlayPermission(this@FocusForegroundService)

                when (
                    val transition = container.sessionManager.growthEngine.evaluateUsageEvent(
                        growthState = timerState.growthState,
                        event = latestEvent,
                        blockedPackages = blockedSet,
                        selfPackage = packageName,
                        hasOverlayPermission = hasOverlay,
                        strictShieldLock = prefs.strictBlockingEnabled
                    )
                ) {
                    BotanicalTransitionResult.KeepGrowing -> {
                        overlayManager?.dismiss()
                    }
                    is BotanicalTransitionResult.ShowShieldWarning -> {
                        val label = resolveAppLabel(pm, transition.packageName)
                        logDistractionOnce(container, transition.packageName, label, timerState.sessionId)
                        overlayManager?.showOrUpdate(
                            appLabel = label,
                            remainingFormatted = formatTime(timerState.remainingSeconds),
                            strictMode = prefs.strictBlockingEnabled
                        )
                    }
                    is BotanicalTransitionResult.WitherPlant -> {
                        val label = resolveAppLabel(pm, transition.packageName)
                        logDistractionOnce(container, transition.packageName, label, timerState.sessionId)
                        overlayManager?.dismiss()
                        container.sessionManager.abandonWithWither(
                            "Your plant withered after switching to $label."
                        )
                    }
                }
            }
        }
    }

    private fun resolveAppLabel(pm: android.content.pm.PackageManager, pkg: String): String =
        runCatching {
            val appInfo = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg)

    private suspend fun logDistractionOnce(
        container: com.example.AppContainer,
        pkg: String,
        label: String,
        sessionId: String
    ) {
        val now = System.currentTimeMillis()
        if (pkg != lastLoggedPackage || now - lastLoggedAt > 5000L) {
            lastLoggedPackage = pkg
            lastLoggedAt = now
            container.repository.logDistractionAttempt(pkg, label, sessionId)
            container.sessionManager.recordBlockedAppDetection(label)
        }
    }

    private fun syncSoundscape() {
        val container = (application as LyserFociiApp).container
        serviceScope.launch {
            val state = container.sessionManager.state.value
            val prefs = container.repository.preferencesFlow.first()
            if (state.isRunning && !state.isPaused && state.soundPlaying && state.soundscapeId != SoundscapeId.NONE) {
                container.soundscapeEngine.start(state.soundscapeId, prefs.soundVolume)
            } else {
                container.soundscapeEngine.stop()
            }
        }
    }

    private fun stopAllLoops() {
        timerJob?.cancel()
        blockerJob?.cancel()
        usageMonitor?.clearCachedEvent()
        overlayManager?.dismiss()
        (application as LyserFociiApp).container.soundscapeEngine.stop()
    }

    private fun buildNotification(state: ActiveTimerState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val abandonIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_ABANDON },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val timeText = formatTime(state.remainingSeconds)
        val phaseLabel = if (state.phase == SessionPhase.BREAK) "Break" else state.growthState.label
        val statusText = if (state.isPaused) "Paused • $timeText" else "$phaseLabel • $timeText remaining"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("LyserFocii • ${state.activeTag.name}")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, "Abandon", abandonIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun formatTime(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopAllLoops()
        serviceScope.cancel()
        super.onDestroy()
    }
}
