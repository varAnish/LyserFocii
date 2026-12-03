package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DailyGiftClaimResult
import com.example.data.model.DailyGiftReward
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiSpeck(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val color: Color
)

@Composable
fun DailyGiftRewardModal(
    claimed: DailyGiftClaimResult.Claimed,
    onDismiss: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val reward = claimed.reward

    var revealed by remember(claimed) { mutableStateOf(false) }
    val chestShake = remember(claimed) { Animatable(0f) }
    val chestScale = remember(claimed) { Animatable(0.82f) }
    val confettiProgress = remember(claimed) { Animatable(0f) }

    LaunchedEffect(claimed) {
        chestScale.animateTo(1.08f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        repeat(3) { idx ->
            chestShake.animateTo(if (idx % 2 == 0) 9f else -9f, tween(75))
        }
        chestShake.animateTo(0f, tween(60))
        revealed = true
        confettiProgress.animateTo(1f, animationSpec = tween(1050, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "daily_gift_celebration")
    val sunRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "sun_rays_rot"
    )
    val emblemPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(1100, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "emblem_pulse"
    )

    val accentColor = when (reward) {
        is DailyGiftReward.Coins -> if (reward.isJackpot) Color(0xFFF59E0B) else glass.coinGold
        is DailyGiftReward.UnlockedTheme -> reward.theme.previewColor
        is DailyGiftReward.UnlockedSound -> if (reward.sound.isBinaural) Color(0xFF06B6D4) else glass.accentPrimary
    }

    val confettiPalette = remember(accentColor) {
        listOf(
            accentColor,
            Color(0xFFFBBF24),
            Color(0xFF34D399),
            Color(0xFF38BDF8),
            Color(0xFFF472B6),
            Color(0xFFA78BFA)
        )
    }

    val specks = remember(claimed, confettiPalette) {
        List(26) { i ->
            val angle = ((i / 26f) * 2f * PI).toFloat() + (i % 3) * 0.11f
            val dist = 0.55f + ((i * 19) % 45) / 100f
            val rad = 3.2f + (i % 4) * 1.1f
            ConfettiSpeck(
                angleRad = angle,
                distanceFactor = dist,
                radiusDp = rad,
                color = confettiPalette[i % confettiPalette.size]
            )
        }
    }

    val targetCoinCount = if (reward is DailyGiftReward.Coins) reward.amount else 0
    val animatedCoins by animateIntAsState(
        targetValue = if (revealed) targetCoinCount else 0,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "coin_rollup"
    )

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            elevated = true,
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_gift_reward_modal"),
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when (reward) {
                                is DailyGiftReward.Coins -> if (reward.isJackpot) "10% JACKPOT DROP" else "DAILY MYSTERY CHEST"
                                is DailyGiftReward.UnlockedTheme -> "10% RARE THEME DROP"
                                is DailyGiftReward.UnlockedSound -> "10% RARE MUSIC DROP"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Animated Center Celebration Canvas
                Box(
                    modifier = Modifier.size(176.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension * 0.48f

                        if (revealed) {
                            // Subtle radiant aura
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.34f),
                                        accentColor.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = maxRadius
                                ),
                                radius = maxRadius,
                                center = center
                            )

                            // Rotating sunburst rays
                            val rayCount = 12
                            for (i in 0 until rayCount) {
                                val deg = sunRotation + (i * (360f / rayCount))
                                val rad = (deg * PI / 180.0).toFloat()
                                val start = Offset(
                                    center.x + cos(rad) * (maxRadius * 0.42f),
                                    center.y + sin(rad) * (maxRadius * 0.42f)
                                )
                                val end = Offset(
                                    center.x + cos(rad) * (maxRadius * 0.90f),
                                    center.y + sin(rad) * (maxRadius * 0.90f)
                                )
                                drawLine(
                                    color = accentColor.copy(alpha = 0.32f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 4f,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Confetti burst
                            val p = confettiProgress.value
                            val alpha = (1f - (p * 0.72f)).coerceIn(0.15f, 1f)
                            specks.forEach { speck ->
                                val dist = maxRadius * speck.distanceFactor * (0.28f + 0.78f * p)
                                val pt = Offset(
                                    center.x + cos(speck.angleRad) * dist,
                                    center.y + sin(speck.angleRad) * dist
                                )
                                drawCircle(
                                    color = speck.color.copy(alpha = alpha),
                                    radius = speck.radiusDp.dp.toPx() * (1f - p * 0.25f),
                                    center = pt
                                )
                            }
                        }
                    }

                    if (!revealed) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(chestScale.value)
                                .rotate(chestShake.value)
                                .clip(RoundedCornerShape(26.dp))
                                .background(glass.coinGold.copy(alpha = 0.20f))
                                .border(2.dp, glass.coinGold.copy(alpha = 0.7f), RoundedCornerShape(26.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Opening daily gift chest",
                                tint = glass.coinGold,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = revealed,
                        enter = fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.35f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .scale(emblemPulse)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f))
                                .border(2.5.dp, accentColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            when (reward) {
                                is DailyGiftReward.Coins -> {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = "Coins reward",
                                        tint = accentColor,
                                        modifier = Modifier.size(50.dp)
                                    )
                                }
                                is DailyGiftReward.UnlockedTheme -> {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(reward.theme.previewColor)
                                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = "Unlocked theme",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                is DailyGiftReward.UnlockedSound -> {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Unlocked soundscape",
                                        tint = accentColor,
                                        modifier = Modifier.size(50.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when (reward) {
                        is DailyGiftReward.Coins -> "+$animatedCoins Coins"
                        is DailyGiftReward.UnlockedTheme -> reward.theme.title
                        is DailyGiftReward.UnlockedSound -> reward.sound.title
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = if (reward is DailyGiftReward.Coins) JetBrainsMonoFontFamily else MaterialTheme.typography.headlineMedium.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = claimed.summaryMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("dismiss_daily_gift_reward_modal")
                ) {
                    Text(
                        text = if (revealed) "Collect Reward" else "Opening...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}
