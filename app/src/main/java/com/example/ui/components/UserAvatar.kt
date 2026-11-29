package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ProfileFrameId
import com.example.data.security.AvatarStorageHelper
import com.example.ui.theme.LocalLyserGlassColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UserAvatar(
    username: String?,
    avatarPath: String?,
    avatarBase64: String?,
    size: Dp = 42.dp,
    frameId: String = ProfileFrameId.NONE.id,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val frame = ProfileFrameId.fromId(frameId)
    val bitmap = remember(avatarPath, avatarBase64) {
        AvatarStorageHelper.decodeAvatarBitmap(avatarPath, avatarBase64)
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    val framePadding = if (frame == ProfileFrameId.NONE) 2.5.dp else (size * 0.1f).coerceAtLeast(3.5.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        AvatarFrameOverlay(
            frame = frame,
            fallbackBorderColor = glass.accentPrimary.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(framePadding)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            glass.accentPrimary.copy(alpha = 0.28f),
                            glass.accentSecondary.copy(alpha = 0.22f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!username.isNullOrBlank()) {
                Text(
                    text = username.trim().first().uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.accentPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Account avatar",
                    tint = glass.accentPrimary,
                    modifier = Modifier.size(size * 0.50f)
                )
            }
        }
    }
}

@Composable
fun ProfileFramePreview(
    frame: ProfileFrameId,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        AvatarFrameOverlay(
            frame = frame,
            fallbackBorderColor = glass.accentPrimary.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.14f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            frame.secondaryColor.copy(alpha = 0.25f),
                            glass.glassSurface.copy(alpha = 0.7f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = frame.title,
                tint = frame.primaryColor,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

@Composable
private fun AvatarFrameOverlay(
    frame: ProfileFrameId,
    fallbackBorderColor: Color,
    modifier: Modifier = Modifier
) {
    val phase = if (frame.isAnimated) {
        val transition = rememberInfiniteTransition(label = "avatar_frame_${frame.id}")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (frame) {
                        ProfileFrameId.ETERNAL_PHOENIX -> 3200
                        ProfileFrameId.CELESTIAL_NEBULA -> 4200
                        ProfileFrameId.PRISM_AURORA -> 3800
                        else -> 5000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_rotation"
        )
        angle
    } else {
        0f
    }

    val pulse = if (frame.isAnimated) {
        val transition = rememberInfiniteTransition(label = "avatar_pulse_${frame.id}")
        val p by transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "frame_pulse"
        )
        p
    } else {
        0.85f
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val strokeWidth = (size.minDimension * 0.085f).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val ringRadius = radius - strokeWidth / 2f

        when (frame) {
            ProfileFrameId.NONE -> {
                drawCircle(
                    color = fallbackBorderColor,
                    radius = radius - 1.5.dp.toPx(),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
            ProfileFrameId.BRONZE_LAUREL,
            ProfileFrameId.JADE_IMPERIAL,
            ProfileFrameId.OBSIDIAN_CROWN -> {
                drawCircle(
                    brush = Brush.linearGradient(listOf(frame.primaryColor, frame.secondaryColor, frame.primaryColor)),
                    radius = ringRadius,
                    style = Stroke(width = strokeWidth)
                )
                drawCircle(
                    color = frame.secondaryColor.copy(alpha = 0.55f),
                    radius = ringRadius - strokeWidth * 0.72f,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Four engraved gem studs at cardinal points
                for (i in 0 until 4) {
                    val rad = (i * 90.0 + 45.0) * (PI / 180.0)
                    val gx = center.x + (ringRadius * cos(rad)).toFloat()
                    val gy = center.y + (ringRadius * sin(rad)).toFloat()
                    drawCircle(
                        color = frame.secondaryColor,
                        radius = strokeWidth * 0.48f,
                        center = Offset(gx, gy)
                    )
                }
            }
            ProfileFrameId.SOLAR_HALO,
            ProfileFrameId.PRISM_AURORA,
            ProfileFrameId.CELESTIAL_NEBULA,
            ProfileFrameId.ETERNAL_PHOENIX -> {
                // Soft outer aura
                drawCircle(
                    color = frame.primaryColor.copy(alpha = 0.22f * pulse),
                    radius = radius - 0.5.dp.toPx(),
                    style = Stroke(width = strokeWidth * 1.45f)
                )
                rotate(degrees = phase, pivot = center) {
                    val colors = when (frame) {
                        ProfileFrameId.PRISM_AURORA -> listOf(
                            Color(0xFF06B6D4),
                            Color(0xFF34D399),
                            Color(0xFFA855F7),
                            Color(0xFFF472B6),
                            Color(0xFF06B6D4)
                        )
                        ProfileFrameId.ETERNAL_PHOENIX -> listOf(
                            Color(0xFFEC4899),
                            Color(0xFFFBBF24),
                            Color(0xFFF97316),
                            Color(0xFFEC4899)
                        )
                        else -> listOf(
                            frame.primaryColor,
                            frame.secondaryColor,
                            Color.White.copy(alpha = 0.9f),
                            frame.primaryColor
                        )
                    }
                    drawCircle(
                        brush = Brush.sweepGradient(colors),
                        radius = ringRadius,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    // Orbiting luminous sparkles
                    val orbCount = if (frame == ProfileFrameId.ETERNAL_PHOENIX || frame == ProfileFrameId.CELESTIAL_NEBULA) 3 else 2
                    for (k in 0 until orbCount) {
                        val rad = (k * (360.0 / orbCount)) * (PI / 180.0)
                        val ox = center.x + (ringRadius * cos(rad)).toFloat()
                        val oy = center.y + (ringRadius * sin(rad)).toFloat()
                        drawCircle(
                            color = Color.White,
                            radius = strokeWidth * 0.52f,
                            center = Offset(ox, oy)
                        )
                    }
                }
            }
        }
    }
}
