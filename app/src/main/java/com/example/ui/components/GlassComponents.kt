package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLyserGlassColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class LandscapeScene(val title: String) {
    MISTY_VALLEY("Misty Pine Valley"),
    ALPINE_MEADOW("Sunlit Alpine Meadow"),
    COASTAL_TWILIGHT("Twilight Coastal Cliffs"),
    BAMBOO_DAWN("Dawn Bamboo Grove"),
    DESERT_OASIS("Starlit Desert Oasis"),
    CONSERVATORY_RAIN("Glasshouse Rain")
}

@Composable
fun AnimatedBotanicalBackdrop(
    isFocusActive: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val scenes = LandscapeScene.entries
    val tenMinMs = 10 * 60 * 1000L

    var sceneIndex by remember {
        mutableIntStateOf(((System.currentTimeMillis() / tenMinMs) % scenes.size).toInt())
    }

    // Automatically rotate landscape every 10 minutes
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            val nextIdx = ((System.currentTimeMillis() / tenMinMs) % scenes.size).toInt()
            if (nextIdx != sceneIndex) {
                sceneIndex = nextIdx
            }
        }
    }

    val currentScene = scenes[sceneIndex]
    val (skyTopTarget, skyBottomTarget, ridgeBackTarget, ridgeFrontTarget) = when (currentScene) {
        LandscapeScene.MISTY_VALLEY -> if (glass.isDark) {
            listOf(Color(0xFF07130E), Color(0xFF122C21), Color(0xFF14382A), Color(0xFF0C241B))
        } else {
            listOf(Color(0xFFE7F2EC), Color(0xFFD0E7DA), Color(0xFF9AC5AF), Color(0xFF6BA68A))
        }
        LandscapeScene.ALPINE_MEADOW -> if (glass.isDark) {
            listOf(Color(0xFF0A141E), Color(0xFF152A26), Color(0xFF1B3A2F), Color(0xFF10281F))
        } else {
            listOf(Color(0xFFEDF6E9), Color(0xFFD9EED6), Color(0xFFA2CE9B), Color(0xFF72B078))
        }
        LandscapeScene.COASTAL_TWILIGHT -> if (glass.isDark) {
            listOf(Color(0xFF0B1020), Color(0xFF14243B), Color(0xFF18314A), Color(0xFF0D2030))
        } else {
            listOf(Color(0xFFEAF2FA), Color(0xFFD4E5F5), Color(0xFF91B8D9), Color(0xFF5D92BE))
        }
        LandscapeScene.BAMBOO_DAWN -> if (glass.isDark) {
            listOf(Color(0xFF0E1610), Color(0xFF1D2E1D), Color(0xFF203A24), Color(0xFF122616))
        } else {
            listOf(Color(0xFFF5F3E6), Color(0xFFE4ECD2), Color(0xFFABC794), Color(0xFF779F65))
        }
        LandscapeScene.DESERT_OASIS -> if (glass.isDark) {
            listOf(Color(0xFF120F1E), Color(0xFF241B35), Color(0xFF2A213F), Color(0xFF181429))
        } else {
            listOf(Color(0xFFFAF0E4), Color(0xFFF2DFC9), Color(0xFFDDB793), Color(0xFFC2946C))
        }
        LandscapeScene.CONSERVATORY_RAIN -> if (glass.isDark) {
            listOf(Color(0xFF071316), Color(0xFF0F262C), Color(0xFF123338), Color(0xFF092125))
        } else {
            listOf(Color(0xFFE8F4F4), Color(0xFFCFE6E7), Color(0xFF8EC1C5), Color(0xFF5F9EA3))
        }
    }

    val animSpec = tween<Color>(durationMillis = 1600)
    val skyTop by animateColorAsState(skyTopTarget, animSpec, label = "sky_top")
    val skyBottom by animateColorAsState(skyBottomTarget, animSpec, label = "sky_bottom")
    val ridgeBack by animateColorAsState(ridgeBackTarget, animSpec, label = "ridge_back")
    val ridgeFront by animateColorAsState(ridgeFrontTarget, animSpec, label = "ridge_front")

    val transition = rememberInfiniteTransition(label = "backdrop_drift")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFocusActive) 12000 else 18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_angle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(skyTop, skyBottom, skyTop)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Sun / Moon celestial halo
            val celestialCenter = Offset(
                x = w * (0.76f + 0.04f * cos(drift * 0.4f)),
                y = h * (0.16f + 0.02f * sin(drift * 0.4f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.meshOrbSecondary.copy(alpha = 0.42f),
                        glass.meshOrbPrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = celestialCenter,
                    radius = w * 0.46f
                ),
                center = celestialCenter,
                radius = w * 0.46f
            )

            // Scene-specific landscape silhouette layers
            drawLandscapeLayers(
                scene = currentScene,
                w = w,
                h = h,
                drift = drift,
                ridgeBack = ridgeBack,
                ridgeFront = ridgeFront,
                accentColor = glass.accentPrimary,
                isDark = glass.isDark
            )

            // Ambient floating pollen / mist motes
            val moteCount = if (isFocusActive) 14 else 8
            for (i in 0 until moteCount) {
                val seed = i * 1.37f
                val mx = ((0.12f * i + 0.08f * sin(drift + seed)) % 1f + 1f) % 1f
                val my = ((0.19f * i + 0.06f * cos(drift * 0.7f + seed)) % 1f + 1f) % 1f
                drawCircle(
                    color = glass.accentPrimary.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                    radius = (2.5f + (i % 3) * 1.5f).dp.toPx(),
                    center = Offset(mx * w, my * h)
                )
            }
        }
        content()
    }
}

private fun DrawScope.drawLandscapeLayers(
    scene: LandscapeScene,
    w: Float,
    h: Float,
    drift: Float,
    ridgeBack: Color,
    ridgeFront: Color,
    accentColor: Color,
    isDark: Boolean
) {
    val sway = 14.dp.toPx() * sin(drift * 0.5f)

    // Distant horizon mountain / dune curve
    val backPath = Path().apply {
        moveTo(0f, h * 0.76f)
        when (scene) {
            LandscapeScene.MISTY_VALLEY, LandscapeScene.ALPINE_MEADOW -> {
                cubicTo(w * 0.25f, h * 0.65f + sway * 0.3f, w * 0.55f, h * 0.74f, w, h * 0.63f)
            }
            LandscapeScene.COASTAL_TWILIGHT -> {
                cubicTo(w * 0.32f, h * 0.72f, w * 0.68f, h * 0.70f, w, h * 0.73f)
            }
            LandscapeScene.DESERT_OASIS -> {
                cubicTo(w * 0.28f, h * 0.67f, w * 0.65f, h * 0.77f, w, h * 0.68f)
            }
            LandscapeScene.BAMBOO_DAWN, LandscapeScene.CONSERVATORY_RAIN -> {
                cubicTo(w * 0.35f, h * 0.70f, w * 0.72f, h * 0.66f, w, h * 0.72f)
            }
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = backPath, color = ridgeBack.copy(alpha = 0.55f))

    // Foreground rolling ridge
    val frontPath = Path().apply {
        moveTo(0f, h * 0.85f)
        cubicTo(
            w * 0.30f,
            h * 0.79f - sway * 0.25f,
            w * 0.66f,
            h * 0.88f,
            w,
            h * 0.81f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = frontPath, color = ridgeFront.copy(alpha = 0.65f))

    // Scene accents (stars, bamboo stalks, or rain streaks)
    when (scene) {
        LandscapeScene.DESERT_OASIS, LandscapeScene.COASTAL_TWILIGHT -> {
            if (isDark) {
                for (i in 0 until 12) {
                    val sx = ((i * 0.083f + 0.04f) * w)
                    val sy = ((i * 0.047f + 0.05f) * h * 0.55f)
                    val twinkle = 0.25f + 0.25f * sin(drift + i)
                    drawCircle(
                        color = Color.White.copy(alpha = twinkle),
                        radius = 1.6.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }
        LandscapeScene.BAMBOO_DAWN -> {
            for (i in 0 until 4) {
                val bx = w * (0.10f + i * 0.27f)
                drawLine(
                    color = ridgeFront.copy(alpha = 0.28f),
                    start = Offset(bx, h),
                    end = Offset(bx + sway * 0.4f, h * 0.42f),
                    strokeWidth = (4 + (i % 2) * 2).dp.toPx()
                )
            }
        }
        LandscapeScene.CONSERVATORY_RAIN -> {
            for (i in 0 until 10) {
                val rx = ((i * 0.11f + 0.03f * sin(drift + i)) % 1f) * w
                val ry = (((i * 0.14f + drift * 0.16f) % 0.85f)) * h
                drawLine(
                    color = accentColor.copy(alpha = 0.16f),
                    start = Offset(rx, ry),
                    end = Offset(rx - 4.dp.toPx(), ry + 18.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
        else -> Unit
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            if (elevated) glass.glassElevated else glass.glassSurface,
            glass.glassSurface.copy(alpha = if (glass.isDark) 0.42f else 0.78f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(glass.glassBorderStart, glass.glassBorderEnd)
    )

    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Column(
        modifier = modifier
            .then(clickMod)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 50.dp,
    content: @Composable () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            glass.accentPrimary.copy(alpha = if (glass.isDark) 0.28f else 0.18f)
        } else {
            glass.glassSurface.copy(alpha = if (glass.isDark) 0.45f else 0.72f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) glass.accentPrimary else glass.glassBorderEnd,
        animationSpec = tween(durationMillis = 220),
        label = "pill_border"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pill_scale"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize(),
        shape = shape,
        color = bgColor,
        tonalElevation = if (selected) 3.dp else 0.dp,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun LyserGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedIcon: ImageVector = Icons.Rounded.Check,
    uncheckedIcon: ImageVector = Icons.Rounded.Close
) {
    val glass = LocalLyserGlassColors.current
    val interactionSource = remember { MutableInteractionSource() }

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 28.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "switch_thumb_offset"
    )
    val trackStart by animateColorAsState(
        targetValue = if (checked) glass.accentPrimary else glass.glassSurface.copy(alpha = if (glass.isDark) 0.65f else 0.85f),
        animationSpec = tween(220),
        label = "switch_track_start"
    )
    val trackEnd by animateColorAsState(
        targetValue = if (checked) glass.accentSecondary else glass.glassBorderEnd.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "switch_track_end"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) glass.accentPrimary.copy(alpha = 0.85f) else glass.glassBorderEnd,
        animationSpec = tween(220),
        label = "switch_border"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 28.dp),
                onValueChange = onCheckedChange
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(trackStart, trackEnd)))
                .border(1.2.dp, borderColor, CircleShape),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(elevation = if (checked) 4.dp else 1.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(if (checked) Color.White else glass.glassElevated)
                    .border(
                        width = 1.dp,
                        color = if (checked) glass.accentPrimary.copy(alpha = 0.25f) else glass.glassBorderEnd,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (checked) checkedIcon else uncheckedIcon,
                    contentDescription = null,
                    tint = if (checked) glass.accentPrimary else glass.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun <T> LyserSegmentedToggle(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    iconProvider: ((T) -> ImageVector?)? = null,
    tagProvider: ((T) -> String)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(glass.glassSurface.copy(alpha = if (glass.isDark) 0.45f else 0.65f))
            .border(1.dp, glass.glassBorderEnd, RoundedCornerShape(20.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val pillBg by animateColorAsState(
                targetValue = if (selected) glass.accentPrimary else Color.Transparent,
                animationSpec = tween(220),
                label = "seg_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) Color.White else glass.textSecondary,
                animationSpec = tween(220),
                label = "seg_text"
            )
            val tagMod = if (tagProvider != null) Modifier.testTag(tagProvider(option)) else Modifier

            Surface(
                onClick = { onSelect(option) },
                shape = RoundedCornerShape(16.dp),
                color = pillBg,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .then(tagMod)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val icon = iconProvider?.invoke(option)
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = labelProvider(option),
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun CoinBadge(
    coins: Int,
    isInfinite: Boolean = false,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(glass.coinGold.copy(alpha = if (glass.isDark) 0.22f else 0.16f))
            .border(1.2.dp, glass.coinGold.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isInfinite) Icons.Rounded.AllInclusive else Icons.Rounded.MonetizationOn,
            contentDescription = if (isInfinite) "Infinite Owner Coins" else "Focus coins",
            tint = glass.coinGold,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isInfinite) "∞" else coins.toString(),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = glass.coinGold
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}
