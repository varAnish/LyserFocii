package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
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
        private const val WAKE_LOCK_TAG = "LyserFocii::FocusTimerLock"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var blockerJob: Job? = null
    private var overlayManager: FocusOverlayManager? = null
    private var usageMonitor: UsageStatsMonitor? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastLoggedPackage: String? = null
    private var lastLoggedAt: Long = 0L
    private var lastEjectionAtMs: Long = 0L
    private var lastNotifiedSecond: Int = -1
    private var lastNotifiedPaused: Boolean? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val container = (application as LyserFociiApp).container
        usageMonitor = UsageStatsMonitor(this)
        overlayManager = FocusOverlayManager(this) {
            if (container.sessionManager.state.value.canExitEarly) {
                container.sessionManager.abandonWithWither("Session abandoned from Focus Shield.")
            }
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
                if (container.sessionManager.state.value.canExitEarly) {
                    container.sessionManager.abandonWithWither()
                    stopAllLoops()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            ACTION_SYNC_AUDIO -> {
                syncSoundscape()
                syncWakeLock(container.sessionManager.state.value)
                return START_STICKY
            }
            ACTION_START, null -> {
                usageMonitor?.clearCachedEvent()
                lastEjectionAtMs = 0L
                lastNotifiedSecond = -1
                lastNotifiedPaused = null
                val initialState = container.sessionManager.state.value
                startForegroundCompat(buildNotification(initialState))
                syncWakeLock(initialState)
                startTimerLoop()
                startBlockerLoop()
                syncSoundscape()
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        if (!started) {
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }
    }

    private fun syncWakeLock(state: ActiveTimerState) {
        if (state.isRunning && !state.isPaused) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val lock = wakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
                setReferenceCounted(false)
            }.also { wakeLock = it }
            // Max cap 4 hours to safely cover marathon sessions without leaking forever.
            lock.acquire(4 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }

    private fun startTimerLoop() {
        if (timerJob?.isActive == true) return
        val container = (application as LyserFociiApp).container
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        timerJob = serviceScope.launch {
            while (isActive) {
                delay(500L)
                val current = container.sessionManager.state.value
                if (!current.isRunning) {
                    stopAllLoops()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                syncWakeLock(current)
                container.sessionManager.syncFromClock()
                val updated = container.sessionManager.state.value
                if (updated.isRunning) {
                    val remaining = updated.remainingSeconds
                    if (remaining != lastNotifiedSecond || updated.isPaused != lastNotifiedPaused) {
                        lastNotifiedSecond = remaining
                        lastNotifiedPaused = updated.isPaused
                        notifManager.notify(NOTIFICATION_ID, buildNotification(updated))
                    }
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
                delay(200L)
                val timerState = container.sessionManager.state.value
                if (!timerState.isRunning || timerState.isPaused || timerState.phase == SessionPhase.BREAK) {
                    overlayManager?.dismiss()
                    continue
                }

                if (!InstalledAppsHelper.hasUsageStatsPermission(this@FocusForegroundService)) {
                    continue
                }

                val latestEvent = usageMonitor?.getLatestForegroundEvent(minTimestampMs = timerState.startedAt)
                val blockedSet = container.repository.getBlockedPackageNames()
                val hasOverlay = InstalledAppsHelper.hasOverlayPermission(this@FocusForegroundService)
                val prefs = container.repository.preferencesFlow.first()

                when (
                    val transition = container.sessionManager.growthEngine.evaluateUsageEvent(
                        growthState = timerState.growthState,
                        event = latestEvent,
                        blockedPackages = blockedSet,
                        selfPackage = packageName,
                        hasOverlayPermission = hasOverlay,
                        strictShieldLock = true
                    )
                ) {
                    BotanicalTransitionResult.KeepGrowing -> {
                        // Both LyserFocii itself and unblocked productive apps keep growing without interrupting timer.
                        overlayManager?.dismiss()
                    }
                    is BotanicalTransitionResult.ShowShieldWarning -> {
                        val label = resolveAppLabel(pm, transition.packageName)
                        logDistractionOnce(container, transition.packageName, label, timerState.sessionId)
                        container.sessionManager.notifyBlockedAppIntercepted(label, transition.packageName)

                        if (hasOverlay) {
                            overlayManager?.showOrUpdate(
                                appLabel = label,
                                remainingFormatted = formatTime(timerState.remainingSeconds),
                                strictMode = prefs.strictBlockingEnabled,
                                strictSession = timerState.isStrictSession
                            )
                        }

                        val now = System.currentTimeMillis()
                        if (now - lastEjectionAtMs >= 1_000L) {
                            lastEjectionAtMs = now
                            overlayManager?.launchMainActivity(
                                blockedAppLabel = label,
                                blockedPkg = transition.packageName
                            )
                        }
                    }
                    is BotanicalTransitionResult.WitherPlant -> {
                        val label = resolveAppLabel(pm, transition.packageName)
                        logDistractionOnce(container, transition.packageName, label, timerState.sessionId)
                        overlayManager?.dismiss()
                        if (timerState.canExitEarly) {
                            container.sessionManager.abandonWithWither(
                                "Your plant withered after switching to $label."
                            )
                        }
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
        releaseWakeLock()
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
        val phaseLabel = when {
            state.phase == SessionPhase.BREAK -> "Break"
            state.isStrictSession -> "Strict Deep Work"
            else -> state.growthState.label
        }
        val statusText = if (state.isPaused) "Paused • $timeText" else "$phaseLabel • $timeText remaining"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("LyserFocii • ${state.activeTag.name}")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .apply {
                if (state.canExitEarly) {
                    addAction(0, "Abandon", abandonIntent)
                }
            }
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
