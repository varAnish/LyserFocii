package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BotanicalCatalog
import com.example.ui.components.DevelopedByFooter
import com.example.ui.components.GardenPlantThumbnail
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.AnalyticsUiState
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.DailyFocusStat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GardenAnalyticsScreen(
    uiState: AnalyticsUiState,
    viewModel: AnalyticsViewModel,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                title = "Garden & Insights",
                subtitle = "Daily goals, focus streaks, and your botanical archive"
            )

            // Daily Focus Goal with Radial Progress Indicator + Custom Goal-Setting Module
            DailyGoalAndStreakGoalCard(
                todayMinutes = uiState.todayFocusMinutes,
                dailyGoalMinutes = uiState.dailyGoalMinutes,
                goalProgress = uiState.dailyGoalProgress,
                isGoalMet = uiState.isDailyGoalMet,
                onSaveDailyGoal = { viewModel.updateDailyFocusGoal(it) }
            )

            // Daily Focus Streak Tracker Card
            DailyFocusStreakTrackerCard(
                currentStreakDays = uiState.currentStreakDays,
                longestStreakDays = uiState.longestStreakDays,
                wasExtendedViaGrace = uiState.wasExtendedViaGrace,
                activeDaysLast7 = uiState.activeDaysLast7,
                goalMetDaysLast7 = uiState.goalMetDaysLast7,
                weeklyStats = uiState.weeklyChart
            )

            // 2x2 Summary KPI Bento Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricGlassTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Today / Total",
                    value = "${uiState.todayFocusMinutes}m / ${uiState.totalFocusMinutes}m",
                    accent = glass.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Focus Streak",
                    value = "${uiState.currentStreakDays} day${if (uiState.currentStreakDays == 1) "" else "s"}",
                    accent = glass.coinGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricGlassTile(
                    icon = Icons.Rounded.Park,
                    label = "Healthy Trees",
                    value = "${uiState.completedTrees} (${uiState.witheredTrees} withered)",
                    accent = glass.accentSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassTile(
                    icon = Icons.Rounded.Shield,
                    label = "Blocked Nudges",
                    value = "${uiState.totalBlockedAttempts} saved",
                    accent = glass.witherCoral,
                    modifier = Modifier.weight(1f)
                )
            }

            // Weekly Focus Bar Chart
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "7-Day Focus Rhythm",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                WeeklyBarChart(stats = uiState.weeklyChart)
            }

            // Subject Tag Time Breakdown
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Time by Subject Tag",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.tagBreakdown.isEmpty()) {
                    Text(
                        text = "Complete a focus session to see subject breakdowns across Math, Coding, Reading, and custom tags.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.tagBreakdown.forEach { stat ->
                            val barColor = runCatching {
                                Color(android.graphics.Color.parseColor(stat.colorHex))
                            }.getOrDefault(glass.accentPrimary)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stat.tagName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        text = "${stat.minutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(glass.glassBorderEnd.copy(alpha = 0.25f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(stat.fraction)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Most Distracting Apps (Regain-style)
            if (uiState.topDistractingApps.isNotEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Top Shielded Distractions",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.topDistractingApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = app.appLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = app.category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            Text(
                                text = "${app.blockAttemptsCount} blocked",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.witherCoral
                            )
                        }
                    }
                }
            }

            // Visual Botanical Garden Archive
            SectionHeader(
                title = "Visual Terrarium",
                subtitle = "Every completed or withered session lives here"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPill(
                    selected = uiState.selectedGardenTagFilter == null,
                    onClick = { viewModel.setGardenTagFilter(null) },
                    modifier = Modifier.testTag("garden_filter_all")
                ) {
                    Text(
                        text = "All Subjects",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.selectedGardenTagFilter == null) glass.accentPrimary else glass.textSecondary
                    )
                }
                uiState.availableTags.forEach { tag ->
                    val selected = uiState.selectedGardenTagFilter == tag.id
                    GlassPill(
                        selected = selected,
                        onClick = { viewModel.setGardenTagFilter(tag.id) }
                    ) {
                        Text(
                            text = tag.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) glass.accentPrimary else glass.textSecondary
                        )
                    }
                }
            }

            if (uiState.gardenSessions.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Park,
                            contentDescription = "Empty garden",
                            tint = glass.accentPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your Terrarium Awaits Its First Seed",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Start a Pomodoro, Deep Work, or Stopwatch session to grow your living study forest.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val rows = uiState.gardenSessions.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { session ->
                                val isWithered = session.status == "WITHERED"
                                val species = BotanicalCatalog.findSpecies(session.speciesId)
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        GardenPlantThumbnail(
                                            speciesId = session.speciesId,
                                            isWithered = isWithered,
                                            modifier = Modifier.size(72.dp)
                                        )
                                        Text(
                                            text = species.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isWithered) glass.witherCoral else glass.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${(session.actualSeconds / 60).coerceAtLeast(1)}m • ${session.tagName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DevelopedByFooter()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DailyGoalAndStreakGoalCard(
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    goalProgress: Float,
    isGoalMet: Boolean,
    onSaveDailyGoal: (Int) -> Unit
) {
    val glass = LocalLyserGlassColors.current
    var showGoalEditor by remember { mutableStateOf(false) }
    var draftGoalMinutes by remember(dailyGoalMinutes) { mutableIntStateOf(dailyGoalMinutes) }
    var customInputText by remember(dailyGoalMinutes) { mutableStateOf(dailyGoalMinutes.toString()) }

    LaunchedEffect(dailyGoalMinutes) {
        draftGoalMinutes = dailyGoalMinutes
        customInputText = dailyGoalMinutes.toString()
    }

    val remainingMinutes = (dailyGoalMinutes - todayMinutes).coerceAtLeast(0)
    val bonusMinutes = (todayMinutes - dailyGoalMinutes).coerceAtLeast(0)
    val percentInt = (goalProgress * 100f).roundToInt().coerceIn(0, 100)

    GlassCard(
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_goal_progress_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DailyGoalRadialProgressIndicator(
                progress = goalProgress,
                todayMinutes = todayMinutes,
                goalMinutes = dailyGoalMinutes,
                percentInt = percentInt,
                isGoalMet = isGoalMet,
                ringSize = 132.dp,
                modifier = Modifier.testTag("daily_goal_radial_indicator")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isGoalMet) Icons.Rounded.CheckCircle else Icons.Rounded.Flag,
                        contentDescription = "Daily goal status",
                        tint = if (isGoalMet) glass.coinGold else glass.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Daily Focus Goal",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = (if (isGoalMet) glass.coinGold else glass.accentPrimary).copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        (if (isGoalMet) glass.coinGold else glass.accentPrimary).copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = if (isGoalMet) {
                            "Goal Reached • +${bonusMinutes}m bonus"
                        } else {
                            "Target: $dailyGoalMinutes min / day"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isGoalMet) glass.coinGold else glass.accentPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = if (isGoalMet) {
                        "Amazing consistency! You've hit your study target for today."
                    } else {
                        "$remainingMinutes min remaining today to complete your daily goal."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )

                OutlinedButton(
                    onClick = { showGoalEditor = !showGoalEditor },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_daily_goal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Customize daily goal",
                        tint = glass.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showGoalEditor) "Hide Goal Editor" else "Customize Goal",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentPrimary
                    )
                }
            }
        }

        // Expandable Custom Goal-Setting Module
        AnimatedVisibility(
            visible = showGoalEditor,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(glass.glassSurface.copy(alpha = if (glass.isDark) 0.45f else 0.55f))
                    .border(1.dp, glass.glassBorderEnd, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Set Custom Daily Study Target",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary
                )

                // Preset Goal Chips
                val presets = listOf(25, 45, 60, 90, 120, 180)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = draftGoalMinutes == preset
                        GlassPill(
                            selected = selected,
                            onClick = {
                                draftGoalMinutes = preset
                                customInputText = preset.toString()
                            },
                            modifier = Modifier.testTag("goal_preset_${preset}m")
                        ) {
                            Text(
                                text = "${preset}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accentPrimary else glass.textSecondary
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Slider Adjust",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary
                        )
                        Text(
                            text = "$draftGoalMinutes min (${draftGoalMinutes / 60}h ${draftGoalMinutes % 60}m)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = glass.accentPrimary
                        )
                    }
                    Slider(
                        value = draftGoalMinutes.coerceIn(15, 240).toFloat(),
                        onValueChange = { value ->
                            val snapped = ((value / 5f).roundToInt() * 5).coerceIn(15, 240)
                            draftGoalMinutes = snapped
                            customInputText = snapped.toString()
                        },
                        valueRange = 15f..240f,
                        colors = SliderDefaults.colors(
                            thumbColor = glass.accentPrimary,
                            activeTrackColor = glass.accentPrimary
                        ),
                        modifier = Modifier.testTag("daily_goal_slider")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customInputText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            customInputText = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in 10..480) {
                                    draftGoalMinutes = parsed
                                }
                            }
                        },
                        label = { Text("Custom (10–480m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_goal_minutes_input")
                    )

                    Button(
                        onClick = {
                            val finalGoal = (customInputText.toIntOrNull() ?: draftGoalMinutes).coerceIn(10, 480)
                            draftGoalMinutes = finalGoal
                            customInputText = finalGoal.toString()
                            onSaveDailyGoal(finalGoal)
                            showGoalEditor = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accentPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_daily_goal_button")
                    ) {
                        Text("Save Goal")
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyGoalRadialProgressIndicator(
    progress: Float,
    todayMinutes: Int,
    goalMinutes: Int,
    percentInt: Int,
    isGoalMet: Boolean,
    ringSize: Dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "radial_goal_progress"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcDiameter = size.minDimension - inset * 2f
            val arcSize = Size(arcDiameter, arcDiameter)
            val topLeft = Offset(inset, inset)

            // Soft radial glow behind the indicator
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isGoalMet) glass.coinGold else glass.accentPrimary).copy(alpha = 0.16f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension / 2f
            )

            // Background track ring
            drawArc(
                color = glass.glassBorderEnd.copy(alpha = 0.32f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc
            val sweepAngle = (animatedProgress * 360f).coerceIn(0f, 360f)
            if (sweepAngle > 0.5f) {
                val arcColors = if (isGoalMet) {
                    listOf(glass.accentPrimary, glass.coinGold, glass.accentSecondary, glass.accentPrimary)
                } else {
                    listOf(glass.accentSecondary, glass.accentPrimary, glass.accentSecondary)
                }
                drawArc(
                    brush = Brush.sweepGradient(arcColors),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Luminous endpoint dot
                val endRad = (-90f + sweepAngle) * (PI / 180.0)
                val radius = arcDiameter / 2f
                val centerX = size.width / 2f + (radius * cos(endRad)).toFloat()
                val centerY = size.height / 2f + (radius * sin(endRad)).toFloat()
                drawCircle(
                    color = if (isGoalMet) glass.coinGold else Color.White,
                    radius = strokePx * 0.32f,
                    center = Offset(centerX, centerY)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percentInt%",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                color = if (isGoalMet) glass.coinGold else glass.textPrimary
            )
            Text(
                text = "${todayMinutes}/${goalMinutes}m",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = glass.textSecondary
            )
            Text(
                text = if (isGoalMet) "Goal Met" else "Today",
                style = MaterialTheme.typography.labelSmall,
                color = if (isGoalMet) glass.coinGold else glass.accentPrimary
            )
        }
    }
}

@Composable
private fun DailyFocusStreakTrackerCard(
    currentStreakDays: Int,
    longestStreakDays: Int,
    wasExtendedViaGrace: Boolean,
    activeDaysLast7: Int,
    goalMetDaysLast7: Int,
    weeklyStats: List<DailyFocusStat>
) {
    val glass = LocalLyserGlassColors.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_streak_tracker_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Daily focus streak",
                    tint = glass.coinGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Focus Streak Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = glass.coinGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, glass.coinGold.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Best streak",
                            tint = glass.coinGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Best ${longestStreakDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.coinGold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 7-Day Streak Consistency Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weeklyStats.forEach { day ->
                val nodeFill = when {
                    day.metGoal -> glass.accentPrimary
                    day.hasFocus -> glass.accentPrimary.copy(alpha = 0.24f)
                    else -> glass.glassSurface.copy(alpha = 0.35f)
                }
                val nodeBorder = when {
                    day.metGoal -> glass.coinGold
                    day.isToday -> glass.accentPrimary
                    day.hasFocus -> glass.accentPrimary.copy(alpha = 0.65f)
                    else -> glass.glassBorderEnd.copy(alpha = 0.45f)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(nodeFill)
                            .border(
                                width = if (day.isToday || day.metGoal) 2.dp else 1.dp,
                                color = nodeBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            day.metGoal -> {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Goal met on ${day.dayLabel}",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            day.hasFocus -> {
                                Text(
                                    text = "${day.minutes}m",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = glass.accentPrimary
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(glass.textSecondary.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }

                    Text(
                        text = if (day.isToday) "Today" else day.dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (day.isToday) glass.accentPrimary else glass.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "$currentStreakDays-day active streak • $activeDaysLast7/7 days focused • $goalMetDaysLast7/7 daily goals met",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (wasExtendedViaGrace) {
                "1-day miss grace active — your streak was automatically extended!"
            } else {
                "Streak Protection: missing 1 day automatically extends your streak."
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (wasExtendedViaGrace) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (wasExtendedViaGrace) glass.coinGold else glass.accentPrimary
        )
    }
}

@Composable
private fun MetricGlassTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    GlassCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary
        )
    }
}

@Composable
private fun WeeklyBarChart(stats: List<DailyFocusStat>) {
    val glass = LocalLyserGlassColors.current
    val maxMin = (stats.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            if (stats.isEmpty()) return@Canvas
            val barSlot = size.width / stats.size
            val barWidth = (barSlot * 0.48f).coerceAtMost(28.dp.toPx())
            stats.forEachIndexed { idx, stat ->
                val fraction = (stat.minutes.toFloat() / maxMin).coerceIn(0.06f, 1f)
                val barHeight = size.height * fraction
                val x = idx * barSlot + (barSlot - barWidth) / 2f
                val y = size.height - barHeight
                val brush = if (stat.isToday) {
                    Brush.verticalGradient(listOf(glass.accentPrimary, glass.accentSecondary))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            glass.accentPrimary.copy(alpha = 0.55f),
                            glass.accentPrimary.copy(alpha = 0.25f)
                        )
                    )
                }
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            stats.forEach { stat ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${stat.minutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (stat.isToday) glass.accentPrimary else glass.textSecondary
                    )
                    Text(
                        text = stat.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stat.isToday) glass.textPrimary else glass.textSecondary
                    )
                }
            }
        }
    }
}
