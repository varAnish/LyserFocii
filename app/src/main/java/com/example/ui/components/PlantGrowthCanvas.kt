package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BotanicalCatalog
import com.example.data.model.CanopyStyle
import com.example.data.model.PlantSpecies
import com.example.ui.theme.LocalLyserGlassColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KineticFocusPlantDial(
    speciesId: String,
    progress: Float,
    isRunning: Boolean,
    isWithered: Boolean = false,
    modifier: Modifier = Modifier,
    dialSize: Dp = 270.dp
) {
    val glass = LocalLyserGlassColors.current
    val species = BotanicalCatalog.findSpecies(speciesId)

    val infiniteTransition = rememberInfiniteTransition(label = "plant_sway")
    val sway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway_offset"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Box(
        modifier = modifier.size(dialSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val strokePx = 10.dp.toPx()
            val inset = strokePx * 1.4f
            val arcSize = Size(diameter - inset * 2, diameter - inset * 2)
            val topLeft = Offset(inset, inset)

            // Inner frosted glass disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        species.canopySecondary.copy(alpha = if (isWithered) 0.08f else 0.18f * pulse),
                        glass.glassSurface.copy(alpha = 0.25f)
                    )
                ),
                radius = (diameter - inset * 2) / 2f
            )

            // Track ring
            drawArc(
                color = glass.glassBorderEnd.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress ring
            val sweep = (progress.coerceIn(0f, 1f) * 360f).coerceAtLeast(if (isRunning) 8f else 0f)
            if (sweep > 0f) {
                val ringColors = if (isWithered) {
                    listOf(glass.witherCoral, glass.witherCoral.copy(alpha = 0.5f))
                } else {
                    listOf(species.canopySecondary, species.canopyPrimary, glass.accentPrimary)
                }
                drawArc(
                    brush = Brush.sweepGradient(ringColors),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Living Botanical Growth Illustration inside the dial
            val displayProgress = if (isRunning) progress.coerceAtLeast(0.08f) else 0.88f
            drawBotanicalPlant(
                species = species,
                growth = displayProgress,
                sway = if (isWithered) 0f else sway * 6.dp.toPx(),
                isWithered = isWithered,
                groundColor = glass.accentPrimary.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
fun GardenPlantThumbnail(
    speciesId: String,
    isWithered: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val species = BotanicalCatalog.findSpecies(speciesId)
    Canvas(modifier = modifier) {
        drawBotanicalPlant(
            species = species,
            growth = if (isWithered) 0.55f else 1.0f,
            sway = 0f,
            isWithered = isWithered,
            groundColor = glass.accentPrimary.copy(alpha = 0.2f)
        )
    }
}

private fun DrawScope.drawBotanicalPlant(
    species: PlantSpecies,
    growth: Float,
    sway: Float,
    isWithered: Boolean,
    groundColor: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val groundY = h * 0.77f

    val trunkColor = if (isWithered) Color(0xFF6B5B53) else species.trunkColor
    val leafMain = if (isWithered) Color(0xFF78716C) else species.canopyPrimary
    val leafHighlight = if (isWithered) Color(0xFFA8A29E) else species.canopySecondary
    val bloom = if (isWithered) Color(0xFFD6D3D1) else species.bloomColor

    // Soil / Terrarium mound
    drawOval(
        color = groundColor,
        topLeft = Offset(cx - w * 0.24f, groundY - h * 0.03f),
        size = Size(w * 0.48f, h * 0.07f)
    )
    drawOval(
        color = trunkColor.copy(alpha = 0.45f),
        topLeft = Offset(cx - w * 0.16f, groundY - h * 0.015f),
        size = Size(w * 0.32f, h * 0.04f)
    )

    // Stage 0: Seed only (growth < 0.14)
    if (growth < 0.14f) {
        drawOval(
            color = leafMain,
            topLeft = Offset(cx - w * 0.045f, groundY - h * 0.07f),
            size = Size(w * 0.09f, h * 0.075f)
        )
        return
    }

    val stemHeight = h * (0.14f + 0.34f * growth)
    val droopY = if (isWithered) h * 0.09f else 0f
    val tipX = cx + sway + (if (isWithered) w * 0.08f else 0f)
    val tipY = groundY - stemHeight + droopY
    val canopyRadius = w * (0.07f + 0.13f * growth)

    // Specialized silhouettes for distinct botanical species
    when {
        growth >= 0.45f && species.canopyStyle == CanopyStyle.CACTUS -> {
            val bodyW = w * 0.11f
            drawRoundRect(
                color = leafMain,
                topLeft = Offset(cx - bodyW / 2f + sway * 0.3f, tipY),
                size = Size(bodyW, groundY - tipY),
                cornerRadius = CornerRadius(bodyW / 2f, bodyW / 2f)
            )
            // Left & right saguaro arms
            val armW = bodyW * 0.65f
            drawRoundRect(
                color = leafHighlight,
                topLeft = Offset(cx - bodyW * 1.45f + sway * 0.3f, tipY + stemHeight * 0.22f),
                size = Size(armW, stemHeight * 0.36f),
                cornerRadius = CornerRadius(armW / 2f, armW / 2f)
            )
            drawRoundRect(
                color = leafHighlight,
                topLeft = Offset(cx + bodyW * 0.8f + sway * 0.3f, tipY + stemHeight * 0.34f),
                size = Size(armW, stemHeight * 0.30f),
                cornerRadius = CornerRadius(armW / 2f, armW / 2f)
            )
            if (growth >= 0.78f && !isWithered) {
                drawCircle(color = bloom, radius = 4.dp.toPx(), center = Offset(cx + sway * 0.3f, tipY - 2.dp.toPx()))
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.CONIFER -> {
            // Trunk
            drawRoundRect(
                color = trunkColor,
                topLeft = Offset(cx - w * 0.028f, groundY - stemHeight * 0.4f),
                size = Size(w * 0.056f, stemHeight * 0.4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // 3 tiered evergreen triangles
            for (tier in 0..2) {
                val tierY = groundY - stemHeight * (0.28f + tier * 0.24f) + droopY * 0.5f
                val halfW = w * (0.21f - tier * 0.045f) * growth
                val tierH = h * (0.18f - tier * 0.02f) * growth
                val path = Path().apply {
                    moveTo(tipX, tierY - tierH)
                    lineTo(tipX - halfW, tierY)
                    lineTo(tipX + halfW, tierY)
                    close()
                }
                drawPath(path, if (tier % 2 == 0) leafMain else leafHighlight)
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.BAMBOO -> {
            val offsets = listOf(-w * 0.08f to 0.85f, 0f to 1.0f, w * 0.08f to 0.75f)
            offsets.forEach { (dx, scale) ->
                val bx = cx + dx + sway * 0.5f
                val topY = groundY - stemHeight * scale + droopY
                drawLine(
                    color = leafMain,
                    start = Offset(cx + dx, groundY),
                    end = Offset(bx, topY),
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawOval(
                    color = leafHighlight,
                    topLeft = Offset(bx - w * 0.06f, topY - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.035f)
                )
                drawOval(
                    color = bloom,
                    topLeft = Offset(bx, topY + h * 0.02f),
                    size = Size(w * 0.075f, h * 0.03f)
                )
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.FUNGI -> {
            val caps = listOf(
                Triple(-w * 0.11f, stemHeight * 0.58f, w * 0.08f),
                Triple(0f, stemHeight * 0.88f, w * 0.13f),
                Triple(w * 0.11f, stemHeight * 0.50f, w * 0.07f)
            )
            caps.forEach { (dx, sh, r) ->
                val mx = cx + dx + sway * 0.4f
                val my = groundY - sh + droopY
                drawLine(
                    color = trunkColor,
                    start = Offset(cx + dx, groundY),
                    end = Offset(mx, my),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = leafMain,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(mx - r, my - r * 0.75f),
                    size = Size(r * 2f, r * 1.5f)
                )
                if (!isWithered) {
                    drawCircle(color = bloom, radius = r * 0.18f, center = Offset(mx - r * 0.35f, my - r * 0.22f))
                    drawCircle(color = leafHighlight, radius = r * 0.15f, center = Offset(mx + r * 0.32f, my - r * 0.3f))
                }
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.CRYSTAL -> {
            val shards = listOf(-w * 0.09f to 0.72f, 0f to 1.0f, w * 0.09f to 0.68f)
            shards.forEachIndexed { idx, (dx, scale) ->
                val topY = groundY - stemHeight * scale + droopY
                val shardW = w * 0.07f
                val path = Path().apply {
                    moveTo(cx + dx + sway * 0.4f, topY)
                    lineTo(cx + dx - shardW, groundY - stemHeight * 0.25f)
                    lineTo(cx + dx, groundY)
                    lineTo(cx + dx + shardW, groundY - stemHeight * 0.25f)
                    close()
                }
                drawPath(path, if (idx == 1) leafHighlight else leafMain.copy(alpha = 0.88f))
            }
            if (!isWithered) {
                drawCircle(color = bloom, radius = 4.dp.toPx(), center = Offset(tipX, tipY - 4.dp.toPx()))
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.ORCHID -> {
            // Graceful arched stem with layered star/orchid blossoms
            val archX = tipX + w * 0.04f
            drawLine(
                color = trunkColor,
                start = Offset(cx, groundY),
                end = Offset(archX, tipY + h * 0.04f),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Basal leaves
            drawOval(
                color = leafHighlight.copy(alpha = 0.7f),
                topLeft = Offset(cx - w * 0.14f, groundY - h * 0.08f),
                size = Size(w * 0.14f, h * 0.055f)
            )
            drawOval(
                color = leafHighlight.copy(alpha = 0.7f),
                topLeft = Offset(cx, groundY - h * 0.075f),
                size = Size(w * 0.14f, h * 0.055f)
            )
            val petals = 6
            val pRadius = canopyRadius * 0.75f
            for (i in 0 until petals) {
                val angle = (i * 60.0) * (Math.PI / 180.0)
                val px = archX + (pRadius * 0.72f * cos(angle)).toFloat()
                val py = (tipY + h * 0.04f) + (pRadius * 0.72f * sin(angle)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) leafMain else leafHighlight,
                    radius = pRadius * 0.42f,
                    center = Offset(px, py)
                )
            }
            if (!isWithered) {
                drawCircle(
                    color = bloom,
                    radius = pRadius * 0.28f,
                    center = Offset(archX, tipY + h * 0.04f)
                )
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.PALM -> {
            val crownX = tipX + w * 0.03f
            val crownY = tipY + h * 0.03f
            val trunkPath = Path().apply {
                moveTo(cx - w * 0.022f, groundY)
                quadraticTo(cx - w * 0.03f + sway * 0.3f, groundY - stemHeight * 0.55f, crownX, crownY)
                quadraticTo(cx + w * 0.01f + sway * 0.3f, groundY - stemHeight * 0.55f, cx + w * 0.022f, groundY)
                close()
            }
            drawPath(trunkPath, trunkColor)
            val frondCount = 6
            for (i in 0 until frondCount) {
                val angle = (-165.0 + i * 30.0) * (Math.PI / 180.0)
                val frondLen = w * 0.25f * growth
                val fx = crownX + (frondLen * cos(angle)).toFloat() + sway * 0.5f
                val fy = crownY + (frondLen * sin(angle)).toFloat() + h * 0.05f
                drawLine(
                    color = if (i % 2 == 0) leafMain else leafHighlight,
                    start = Offset(crownX, crownY),
                    end = Offset(fx, fy),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (!isWithered) {
                drawCircle(color = bloom, radius = 3.5.dp.toPx(), center = Offset(crownX - 4.dp.toPx(), crownY + 4.dp.toPx()))
                drawCircle(color = bloom, radius = 3.5.dp.toPx(), center = Offset(crownX + 4.dp.toPx(), crownY + 4.dp.toPx()))
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.BANYAN -> {
            // Wide banyan trunk + aerial prop roots
            drawRoundRect(
                color = trunkColor,
                topLeft = Offset(cx - w * 0.035f, groundY - stemHeight * 0.58f),
                size = Size(w * 0.07f, stemHeight * 0.58f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            listOf(-w * 0.14f, -w * 0.07f, w * 0.08f, w * 0.15f).forEach { rx ->
                drawLine(
                    color = trunkColor.copy(alpha = 0.72f),
                    start = Offset(tipX + rx, tipY + canopyRadius * 0.3f),
                    end = Offset(cx + rx * 0.9f, groundY),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val wideClusters = listOf(
                Offset(-w * 0.16f, canopyRadius * 0.25f) to 0.75f,
                Offset(w * 0.16f, canopyRadius * 0.25f) to 0.75f,
                Offset(-w * 0.08f, -canopyRadius * 0.22f) to 0.88f,
                Offset(w * 0.08f, -canopyRadius * 0.22f) to 0.88f,
                Offset(0f, -canopyRadius * 0.42f) to 0.95f
            )
            wideClusters.forEachIndexed { idx, (off, sc) ->
                drawCircle(
                    color = if (idx % 2 == 0) leafMain else leafHighlight,
                    radius = canopyRadius * sc * 0.72f,
                    center = Offset(tipX + off.x, tipY + off.y)
                )
            }
            return
        }
        growth >= 0.45f && species.canopyStyle == CanopyStyle.AURORA_TREE -> {
            // Luminous polar trunk + aurora ribbon canopy
            drawLine(
                color = trunkColor,
                start = Offset(cx, groundY),
                end = Offset(tipX, tipY + canopyRadius * 0.15f),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawOval(
                brush = Brush.linearGradient(listOf(leafMain.copy(alpha = 0.88f), leafHighlight.copy(alpha = 0.88f), bloom.copy(alpha = 0.75f))),
                topLeft = Offset(tipX - canopyRadius * 1.45f, tipY - canopyRadius * 0.9f),
                size = Size(canopyRadius * 2.9f, canopyRadius * 1.6f)
            )
            drawCircle(
                color = leafHighlight.copy(alpha = 0.65f),
                radius = canopyRadius * 0.78f,
                center = Offset(tipX, tipY - canopyRadius * 0.35f)
            )
            if (growth >= 0.75f && !isWithered) {
                for (i in 0 until 7) {
                    val angle = (i * 51.4) * (Math.PI / 180.0)
                    val sx = tipX + (canopyRadius * 1.05f * cos(angle)).toFloat()
                    val sy = tipY - canopyRadius * 0.1f + (canopyRadius * 0.55f * sin(angle)).toFloat()
                    drawCircle(color = bloom, radius = 3.dp.toPx(), center = Offset(sx, sy))
                }
            }
            return
        }
    }

    // Standard organic trunk & branches (Oak, Blossom, Fern, Ginkgo, Willow, Celestial)
    val stemPath = Path().apply {
        moveTo(cx - w * 0.018f, groundY)
        quadraticTo(
            cx + sway * 0.45f,
            groundY - stemHeight * 0.5f,
            tipX,
            tipY
        )
        quadraticTo(
            cx + sway * 0.45f + w * 0.024f,
            groundY - stemHeight * 0.5f,
            cx + w * 0.018f,
            groundY
        )
        close()
    }
    drawPath(path = stemPath, color = trunkColor)

    if (growth >= 0.35f) {
        val branchFactor = ((growth - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val branchOriginY = groundY - stemHeight * 0.48f
        val branchSpan = w * 0.16f * branchFactor

        drawLine(
            color = trunkColor,
            start = Offset(cx + sway * 0.4f, branchOriginY),
            end = Offset(cx - branchSpan + sway * 0.7f, branchOriginY - h * 0.08f * branchFactor + droopY),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = trunkColor,
            start = Offset(cx + sway * 0.4f, branchOriginY - h * 0.04f),
            end = Offset(cx + branchSpan + sway * 0.8f, branchOriginY - h * 0.12f * branchFactor + droopY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    if (growth < 0.45f) {
        drawCircle(
            color = leafMain,
            radius = canopyRadius * 0.75f,
            center = Offset(tipX - canopyRadius * 0.65f, tipY + canopyRadius * 0.25f)
        )
        drawCircle(
            color = leafHighlight,
            radius = canopyRadius * 0.7f,
            center = Offset(tipX + canopyRadius * 0.65f, tipY + canopyRadius * 0.15f)
        )
    } else {
        val clusterOffsets = listOf(
            Offset(-canopyRadius * 0.85f, canopyRadius * 0.35f) to 0.76f,
            Offset(canopyRadius * 0.88f, canopyRadius * 0.32f) to 0.74f,
            Offset(-canopyRadius * 0.45f, -canopyRadius * 0.35f) to 0.82f,
            Offset(canopyRadius * 0.48f, -canopyRadius * 0.30f) to 0.80f,
            Offset(0f, -canopyRadius * 0.55f) to 0.90f,
            Offset(0f, 0.05f * canopyRadius) to 1.0f
        )

        clusterOffsets.forEachIndexed { idx, (offset, scale) ->
            val center = Offset(tipX + offset.x, tipY + offset.y)
            val color = if (idx % 2 == 0) leafMain else leafHighlight
            drawCircle(
                color = color.copy(alpha = 0.92f),
                radius = canopyRadius * scale * 0.66f,
                center = center
            )
        }

        // Willow cascading vines
        if (species.canopyStyle == CanopyStyle.WILLOW && !isWithered) {
            for (v in -2..2) {
                val vx = tipX + v * canopyRadius * 0.38f
                drawLine(
                    color = leafHighlight.copy(alpha = 0.75f),
                    start = Offset(vx, tipY + canopyRadius * 0.2f),
                    end = Offset(vx + sway * 0.35f, tipY + canopyRadius * 1.15f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Blooms / Bioluminescent accents when near maturity (>= 0.78)
        if (growth >= 0.78f && !isWithered) {
            val bloomCount = if (species.canopyStyle == CanopyStyle.CELESTIAL) 8 else 6
            for (i in 0 until bloomCount) {
                val angle = (i * (360f / bloomCount)) * (Math.PI / 180.0)
                val bx = tipX + (canopyRadius * 0.72f * cos(angle)).toFloat()
                val by = tipY - canopyRadius * 0.12f + (canopyRadius * 0.52f * sin(angle)).toFloat()
                drawCircle(
                    color = bloom,
                    radius = 3.5.dp.toPx(),
                    center = Offset(bx, by)
                )
            }
        }
    }
}
