package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BotanicalCatalog
import com.example.data.model.SessionPhase
import com.example.data.model.SoundscapeId
import com.example.data.model.TimerMode
import com.example.service.BotanicalGrowthState
import com.example.ui.components.CoinBadge
import com.example.ui.components.DailyGiftRewardModal
import com.example.ui.components.DevelopedByFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.KineticFocusPlantDial
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.FocusUiState
import com.example.ui.viewmodel.FocusViewModel
import java.util.Locale

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    viewModel: FocusViewModel,
    onOpenBlocker: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val timer = uiState.timerState
    var showNewTagDialog by remember { mutableStateOf(false) }
    var showSpeciesDialog by remember { mutableStateOf(false) }
    var showAbandonConfirm by remember { mutableStateOf(false) }

    val activeSpecies = BotanicalCatalog.findSpecies(
        if (timer.isRunning) timer.speciesId else uiState.preferences.activeSpeciesId
    )
    val activeSound = SoundscapeId.fromId(
        if (timer.isRunning) timer.soundscapeId.id else uiState.preferences.activeSoundId
    )

    val displayedSeconds = if (timer.isRunning) {
        timer.remainingSeconds
    } else {
        when (uiState.selectedMode) {
            TimerMode.POMODORO -> uiState.preferences.pomodoroWorkMin * 60
            TimerMode.DEEP_WORK -> uiState.preferences.deepWorkMin * 60
            TimerMode.STOPWATCH -> 0
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(
                        username = uiState.preferences.username,
                        avatarPath = uiState.preferences.avatarPath,
                        avatarBase64 = uiState.preferences.avatarBase64,
                        frameId = uiState.preferences.activeFrameId,
                        size = 42.dp,
                        onClick = onOpenAccount,
                        modifier = Modifier.testTag("home_avatar_button")
                    )
                    Column {
                        Text(
                            text = uiState.preferences.username?.let { "Hi, $it" } ?: "LyserFocii",
                            style = MaterialTheme.typography.headlineMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = when {
                                timer.isRunning && timer.phase == SessionPhase.BREAK -> "Mindful Rest Phase"
                                timer.isRunning -> "${timer.growthState.label} • ${activeSpecies.name}"
                                timer.growthState == BotanicalGrowthState.PLANT_WITHERED -> "Plant Withered • Regrow your focus"
                                timer.growthState == BotanicalGrowthState.PLANT_MATURED -> "Plant Matured • Harvested to garden"
                                uiState.preferences.isOwner -> "Developer Owner • Ready"
                                else -> "Choose mode & plant session"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (timer.growthState == BotanicalGrowthState.PLANT_WITHERED && !timer.isRunning) {
                                glass.witherCoral
                            } else {
                                glass.textSecondary
                            }
                        )
                    }
                }
                CoinBadge(
                    coins = uiState.preferences.coinBalance,
                    isInfinite = uiState.preferences.isOwner
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedVisibility(visible = !timer.isRunning && uiState.canClaimDailyGift) {
                GlassCard(
                    elevated = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = { viewModel.claimDailyGift() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("home_daily_gift_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Claim Daily Gift",
                                tint = glass.coinGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Daily Mystery Gift Ready!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "80% 20c • 10% 100c • 10% Theme or Music",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.claimDailyGift() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = glass.coinGold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_claim_gift_button")
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1F2937)
                            )
                        }
                    }
                }
            }

            // Mode Switcher Pills (disabled while session running)
            if (!timer.isRunning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimerMode.entries.forEach { mode ->
                        val selected = uiState.selectedMode == mode
                        GlassPill(
                            selected = selected,
                            onClick = { viewModel.selectMode(mode) },
                            modifier = Modifier.testTag("mode_pill_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) glass.accentPrimary else glass.textSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Kinetic Botanical Growth Dial Card
            GlassCard(
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 20.dp, horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Shield Status Badge + Species Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenBlocker,
                            shape = CircleShape,
                            color = glass.accentPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.3f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "App Blocker Shield",
                                    tint = glass.accentPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${uiState.blockedAppCount} Blocked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.textPrimary
                                )
                            }
                        }

                        Surface(
                            onClick = { if (!timer.isRunning) showSpeciesDialog = true },
                            shape = CircleShape,
                            color = glass.glassSurface,
                            border = BorderStroke(1.dp, glass.glassBorderStart),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("species_selector_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Eco,
                                    contentDescription = "Select plant species",
                                    tint = activeSpecies.canopyPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = activeSpecies.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val isWitheredState = timer.growthState == BotanicalGrowthState.PLANT_WITHERED
                    val growthBadgeColor = when (timer.growthState) {
                        BotanicalGrowthState.PLANT_GROWING -> glass.accentPrimary
                        BotanicalGrowthState.PLANT_WITHERED -> glass.witherCoral
                        BotanicalGrowthState.PLANT_MATURED -> glass.accentSecondary
                        BotanicalGrowthState.IDLE -> glass.textSecondary
                    }

                    // Animated Plant Dial
                    KineticFocusPlantDial(
                        speciesId = activeSpecies.id,
                        progress = when {
                            timer.isRunning -> timer.progress
                            isWitheredState -> timer.progress.coerceAtLeast(0.22f)
                            else -> 0.85f
                        },
                        isRunning = timer.isRunning,
                        isWithered = isWitheredState,
                        dialSize = 236.dp
                    )

                    Surface(
                        shape = CircleShape,
                        color = growthBadgeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, growthBadgeColor.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("botanical_growth_state_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (timer.growthState) {
                                    BotanicalGrowthState.PLANT_WITHERED -> Icons.Rounded.WarningAmber
                                    BotanicalGrowthState.PLANT_MATURED -> Icons.Rounded.CheckCircle
                                    else -> Icons.Rounded.Eco
                                },
                                contentDescription = timer.growthState.label,
                                tint = growthBadgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = timer.growthState.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = growthBadgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Tabular Digital Countdown Readout
                    val mins = displayedSeconds / 60
                    val secs = displayedSeconds % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 46.sp
                        ),
                        color = glass.textPrimary,
                        modifier = Modifier.testTag("timer_display")
                    )

                    Text(
                        text = when {
                            timer.isRunning && timer.isPaused -> "Paused • Keep going"
                            timer.isRunning && timer.phase == SessionPhase.BREAK -> "Rest & hydrate"
                            timer.isRunning && !timer.canExitEarly -> "Strict Deep Work Active • Cannot exit early"
                            timer.isRunning -> "Stay in app • Blocked apps exit immediately"
                            isWitheredState -> "Withered from distraction or early exit • Start fresh"
                            else -> uiState.selectedMode.subtitle
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isWitheredState && !timer.isRunning) glass.witherCoral else glass.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    // Duration Sliders when Idle & Countdown Mode
                    AnimatedVisibility(visible = !timer.isRunning && uiState.selectedMode != TimerMode.STOPWATCH) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (uiState.selectedMode == TimerMode.POMODORO) {
                                Text(
                                    text = "Focus ${uiState.preferences.pomodoroWorkMin}m  •  Break ${uiState.preferences.pomodoroBreakMin}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accentPrimary
                                )
                                Slider(
                                    value = uiState.preferences.pomodoroWorkMin.toFloat(),
                                    onValueChange = { viewModel.updatePomodoroWorkMinutes(it.toInt()) },
                                    valueRange = 15f..60f,
                                    steps = 8,
                                    colors = SliderDefaults.colors(
                                        thumbColor = glass.accentPrimary,
                                        activeTrackColor = glass.accentPrimary
                                    ),
                                    modifier = Modifier.testTag("pomodoro_work_slider")
                                )
                            } else if (uiState.selectedMode == TimerMode.DEEP_WORK) {
                                Text(
                                    text = "Deep Work Duration: ${uiState.preferences.deepWorkMin} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.accentPrimary
                                )
                                Slider(
                                    value = uiState.preferences.deepWorkMin.toFloat(),
                                    onValueChange = { viewModel.updateDeepWorkMinutes(it.toInt()) },
                                    valueRange = 10f..120f,
                                    steps = 21,
                                    colors = SliderDefaults.colors(
                                        thumbColor = glass.accentPrimary,
                                        activeTrackColor = glass.accentPrimary
                                    ),
                                    modifier = Modifier.testTag("deep_work_slider")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (uiState.preferences.strictDeepWorkSession) {
                                        glass.accentPrimary.copy(alpha = 0.14f)
                                    } else {
                                        glass.glassSurface.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (uiState.preferences.strictDeepWorkSession) {
                                            glass.accentPrimary.copy(alpha = 0.45f)
                                        } else {
                                            glass.glassBorderEnd
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Strict session toggle",
                                                tint = if (uiState.preferences.strictDeepWorkSession) {
                                                    glass.accentPrimary
                                                } else {
                                                    glass.textSecondary
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Strict Session",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = glass.textPrimary
                                                )
                                                Text(
                                                    text = "Lock Deep Work so it cannot be exited early",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.textSecondary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = uiState.preferences.strictDeepWorkSession,
                                            onCheckedChange = { viewModel.setStrictDeepWorkSession(it) },
                                            modifier = Modifier.testTag("strict_deep_work_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary Action Controls
                    AnimatedContent(
                        targetState = timer.isRunning,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(Spring.DampingRatioMediumBouncy)))
                                .togetherWith(fadeOut())
                        },
                        label = "timer_controls"
                    ) { running ->
                        if (!running) {
                            Button(
                                onClick = { viewModel.startFocusSession() },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = glass.accentPrimary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_focus_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Start focus session"
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.selectedMode == TimerMode.STOPWATCH) {
                                        "Start Flow Stopwatch"
                                    } else {
                                        "Plant ${activeSpecies.name} & Focus"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.togglePause() },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.2.dp, glass.accentPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("pause_resume_button")
                                ) {
                                    Icon(
                                        imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (timer.isPaused) "Resume timer" else "Pause timer",
                                        tint = glass.accentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (timer.isPaused) "Resume" else "Pause",
                                        color = glass.accentPrimary
                                    )
                                }

                                if (timer.mode == TimerMode.STOPWATCH) {
                                    Button(
                                        onClick = { viewModel.finishStopwatch() },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = glass.accentPrimary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("finish_stopwatch_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Finish stopwatch"
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Harvest")
                                    }
                                } else if (!timer.canExitEarly) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = glass.accentPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.2.dp, glass.accentPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("strict_session_locked_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Strict session locked",
                                                tint = glass.accentPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Strict Lock",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = glass.accentPrimary
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { showAbandonConfirm = true },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, glass.witherCoral),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("abandon_focus_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = "Abandon session",
                                            tint = glass.witherCoral
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Give Up", color = glass.witherCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subject Tags Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subject Tag",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    TextButton(
                        onClick = { showNewTagDialog = true },
                        enabled = !timer.isRunning,
                        modifier = Modifier.testTag("add_tag_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add custom tag",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Tag")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.tags.forEach { tag ->
                        val isSelected = if (timer.isRunning) {
                            timer.activeTag.id == tag.id
                        } else {
                            uiState.selectedTagId == tag.id
                        }
                        val dotColor = runCatching {
                            Color(android.graphics.Color.parseColor(tag.colorHex))
                        }.getOrDefault(glass.accentPrimary)

                        GlassPill(
                            selected = isSelected,
                            onClick = { if (!timer.isRunning) viewModel.selectTag(tag.id) },
                            modifier = Modifier.testTag("tag_chip_${tag.name.lowercase().replace(" ", "_")}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = tag.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) glass.textPrimary else glass.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Ambient Soundscapes Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Ambient soundscapes",
                            tint = glass.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ambient Soundscape",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    Text(
                        text = activeSound.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoundscapeId.entries.forEach { sound ->
                        val unlocked = sound.id in uiState.unlockedSoundIds
                        val selected = activeSound == sound
                        GlassPill(
                            selected = selected,
                            onClick = {
                                if (unlocked) {
                                    viewModel.selectSoundscape(sound)
                                } else {
                                    onOpenShop()
                                }
                            },
                            modifier = Modifier.testTag("sound_pill_${sound.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!unlocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked soundscape",
                                        tint = glass.coinGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                                Text(
                                    text = if (sound.isBinaural) "${sound.title} •Hz" else sound.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) glass.accentPrimary else glass.textSecondary
                                )
                            }
                        }
                    }
                }

                if (activeSound != SoundscapeId.NONE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Sound volume",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = uiState.preferences.soundVolume,
                            onValueChange = { viewModel.updateSoundVolume(it) },
                            valueRange = 0.1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = glass.accentPrimary,
                                activeTrackColor = glass.accentPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DevelopedByFooter()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Create Custom Tag Dialog
    if (showNewTagDialog) {
        var tagName by remember { mutableStateOf("") }
        val palette = listOf("#16A34A", "#2563EB", "#D97706", "#7C3AED", "#DB2777", "#0D9488")
        var selectedHex by remember { mutableStateOf(palette.first()) }

        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            title = { Text("Create Subject Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = tagName,
                        onValueChange = { tagName = it },
                        label = { Text("Subject name (e.g., Physics, Design)") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_tag_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        palette.forEach { hex ->
                            val c = Color(android.graphics.Color.parseColor(hex))
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .clickable { selectedHex = hex }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedHex == hex) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tagName.isNotBlank()) {
                            viewModel.createTag(tagName, selectedHex)
                            showNewTagDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_new_tag_button")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTagDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Species Picker Dialog
    if (showSpeciesDialog) {
        AlertDialog(
            onDismissRequest = { showSpeciesDialog = false },
            title = { Text("Choose Botanical Species") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotanicalCatalog.species.forEach { sp ->
                        val unlocked = sp.id in uiState.unlockedSpeciesIds
                        val selected = uiState.preferences.activeSpeciesId == sp.id
                        GlassCard(
                            elevated = selected,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                if (unlocked) {
                                    viewModel.selectSpecies(sp.id)
                                    showSpeciesDialog = false
                                } else {
                                    showSpeciesDialog = false
                                    onOpenShop()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sp.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        text = sp.botanicalName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                }
                                if (unlocked) {
                                    Text(
                                        text = if (selected) "Active" else "Select",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.accentPrimary
                                    )
                                } else {
                                    CoinBadge(coins = sp.priceCoins)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeciesDialog = false }) { Text("Close") }
            }
        )
    }

    // Confirm Abandon Dialog
    if (showAbandonConfirm && timer.canExitEarly) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Warning",
                    tint = glass.witherCoral
                )
            },
            title = { Text("Wither Your Plant?") },
            text = {
                Text("Ending this session early will wither your growing ${activeSpecies.name} in your visual garden and earn 0 coins.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAbandonConfirm = false
                        viewModel.abandonSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.witherCoral)
                ) {
                    Text("Abandon Session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirm = false }) { Text("Keep Growing") }
            }
        )
    }

    // Session Outcome Dialog (Completed / Withered)
    val outcome = timer.lastOutcome
    if (outcome != null) {
        val isWin = outcome.status == "COMPLETED"
        AlertDialog(
            onDismissRequest = { viewModel.dismissOutcome() },
            title = {
                Text(
                    text = if (isWin) "Session Harvested!" else "Plant Withered",
                    color = if (isWin) glass.accentPrimary else glass.witherCoral
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KineticFocusPlantDial(
                        speciesId = outcome.speciesId,
                        progress = if (isWin) 1f else 0.55f,
                        isRunning = false,
                        isWithered = !isWin,
                        dialSize = 150.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isWin) {
                            "Planted in ${outcome.tagName} (+${outcome.coinsEarned} coins earned)"
                        } else {
                            outcome.reason ?: "Session ended before completion."
                        },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            },
            confirmButton = {
                if (isWin && timer.mode == TimerMode.POMODORO) {
                    Button(onClick = { viewModel.startBreak() }) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = "Start break",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start ${uiState.preferences.pomodoroBreakMin}m Break")
                    }
                } else {
                    Button(onClick = { viewModel.dismissOutcome() }) {
                        Text("Awesome")
                    }
                }
            },
            dismissButton = {
                if (isWin && timer.mode == TimerMode.POMODORO) {
                    TextButton(onClick = { viewModel.dismissOutcome() }) {
                        Text("Done")
                    }
                }
            }
        )
    }

    uiState.claimedDailyGift?.let { claimed ->
        DailyGiftRewardModal(
            claimed = claimed,
            onDismiss = { viewModel.dismissClaimedDailyGift() }
        )
    }

    if (uiState.dailyGiftMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDailyGiftMessage() },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Daily gift reward",
                    tint = glass.coinGold,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = { Text("Daily Mystery Gift") },
            text = {
                Text(
                    text = uiState.dailyGiftMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissDailyGiftMessage() },
                    modifier = Modifier.testTag("home_dismiss_gift_dialog_button")
                ) {
                    Text("Awesome")
                }
            }
        )
    }
}
