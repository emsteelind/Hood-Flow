package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DuctShape
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodType
import com.example.domain.StandardCalculationResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import java.util.Locale
import kotlin.math.sin

@Composable
fun HoodDiagramCanvas(
    input: HoodCalculationInput,
    result: StandardCalculationResult,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "airflow_anim")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )

    val royalStart = engColors.royalStart
    val royalEnd = engColors.royalEnd
    val goldAccent = engColors.royalGold
    val sapphireGlow = Color(0xFF7CA7FF)
    val crispLabel = Color(0xFFE5ECF9)
    val gridColor = Color(0xFF8AA8E6).copy(alpha = 0.12f)
    val hoodFill = Color(0xFF314D8F).copy(alpha = 0.42f)

    val shape = RoundedCornerShape(16.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(shape)
            .border(1.dp, goldAccent.copy(alpha = 0.45f), shape)
            .semantics {
                contentDescription = "Interactive kitchen hood schematic showing length ${String.format(Locale.US, "%.2f", input.hoodLengthM)} meters, clearance ${String.format(Locale.US, "%.2f", input.clearanceHeightM)} meters, and airflow plumes"
            }
    ) {
        val w = size.width
        val h = size.height

        // Royal Sapphire architectural viewport background
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(royalStart, royalEnd),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldAccent.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        // Fine CAD Grid
        val step = 22.dp.toPx()
        var gx = 0f
        while (gx < w) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += step
        }

        val centerX = w * 0.5f
        val wallX = w * 0.14f
        val isWall = input.hoodType == HoodType.WALL_CANOPY ||
            input.hoodType == HoodType.BACKSHELF ||
            input.hoodType == HoodType.CONDENSATE_HOOD
        val isVentCeiling = input.hoodType == HoodType.VENTILATED_CEILING

        val floorY = h * 0.85f
        val rangeTopY = h * 0.67f
        val hoodWidthPx = if (isVentCeiling) {
            (w * 0.72f).coerceAtMost(350.dp.toPx())
        } else {
            (w * 0.54f).coerceAtMost(290.dp.toPx())
        }
        val hoodLeft = if (isWall) wallX + 6.dp.toPx() else centerX - hoodWidthPx / 2f
        val hoodRight = hoodLeft + hoodWidthPx

        if (isWall) {
            drawLine(
                color = goldAccent.copy(alpha = 0.65f),
                start = Offset(wallX, h * 0.08f),
                end = Offset(wallX, floorY),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        // Floor datum line
        drawLine(
            color = crispLabel.copy(alpha = 0.40f),
            start = Offset(w * 0.08f, floorY),
            end = Offset(w * 0.92f, floorY),
            strokeWidth = 1.4.dp.toPx()
        )

        val clearanceNorm = ((input.clearanceHeightM - 0.5) / 1.8).coerceIn(0.0, 1.0).toFloat()
        val canopyBottomY = if (isVentCeiling) {
            h * 0.25f
        } else {
            rangeTopY - (26.dp.toPx() + clearanceNorm * 24.dp.toPx())
        }
        val canopyTopY = if (isVentCeiling) h * 0.14f else canopyBottomY - 24.dp.toPx()

        // Exhaust Duct Collar & Riser
        val ductWidthPx = if (input.ductShape == DuctShape.CIRCULAR) 42.dp.toPx() else 52.dp.toPx()
        val ductCenterX = if (isWall) hoodLeft + hoodWidthPx * 0.36f else centerX
        drawRect(
            color = hoodFill,
            topLeft = Offset(ductCenterX - ductWidthPx / 2f, h * 0.04f),
            size = Size(ductWidthPx, canopyTopY - h * 0.04f)
        )
        drawRect(
            color = sapphireGlow,
            topLeft = Offset(ductCenterX - ductWidthPx / 2f, h * 0.04f),
            size = Size(ductWidthPx, canopyTopY - h * 0.04f),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Canopy / Ventilated Ceiling / Condensate Hood Profile
        if (isVentCeiling) {
            drawRect(
                color = hoodFill,
                topLeft = Offset(hoodLeft, canopyTopY),
                size = Size(hoodWidthPx, canopyBottomY - canopyTopY)
            )
            drawRect(
                color = crispLabel.copy(alpha = 0.92f),
                topLeft = Offset(hoodLeft, canopyTopY),
                size = Size(hoodWidthPx, canopyBottomY - canopyTopY),
                style = Stroke(width = 2.dp.toPx())
            )
            // Modular extract/supply ceiling cassette dividers
            val cassettes = 5
            for (c in 1 until cassettes) {
                val cx = hoodLeft + (hoodWidthPx * c / cassettes)
                drawLine(
                    color = goldAccent.copy(alpha = 0.8f),
                    start = Offset(cx, canopyTopY),
                    end = Offset(cx, canopyBottomY),
                    strokeWidth = 1.4.dp.toPx()
                )
            }
        } else {
            val canopyPath = Path().apply {
                if (input.hoodType == HoodType.BACKSHELF) {
                    moveTo(hoodLeft, canopyTopY)
                    lineTo(hoodLeft + hoodWidthPx * 0.72f, canopyTopY)
                    lineTo(hoodLeft + hoodWidthPx * 0.88f, canopyBottomY)
                    lineTo(hoodLeft, canopyBottomY)
                    close()
                } else {
                    val topInset = if (isWall) 0f else 18.dp.toPx()
                    moveTo(hoodLeft + topInset, canopyTopY)
                    lineTo(hoodRight - 18.dp.toPx(), canopyTopY)
                    lineTo(hoodRight, canopyBottomY)
                    lineTo(hoodLeft, canopyBottomY)
                    close()
                }
            }
            drawPath(canopyPath, color = hoodFill)
            drawPath(canopyPath, color = crispLabel.copy(alpha = 0.92f), style = Stroke(width = 2.dp.toPx()))

            if (input.hoodType == HoodType.CONDENSATE_HOOD) {
                // Perimeter condensate drip gutter lip + vertical drain pipe along wall
                drawLine(
                    color = sapphireGlow,
                    start = Offset(hoodLeft + 2.dp.toPx(), canopyBottomY - 4.dp.toPx()),
                    end = Offset(hoodRight - 2.dp.toPx(), canopyBottomY - 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = sapphireGlow.copy(alpha = 0.8f),
                    start = Offset(hoodLeft + 4.dp.toPx(), canopyBottomY),
                    end = Offset(hoodLeft + 4.dp.toPx(), floorY),
                    strokeWidth = 1.6.dp.toPx()
                )
            } else {
                // Baffle grease filter inside hood
                drawLine(
                    color = goldAccent,
                    start = Offset(hoodLeft + 14.dp.toPx(), canopyBottomY - 5.dp.toPx()),
                    end = Offset(hoodLeft + hoodWidthPx * 0.45f, canopyTopY + 5.dp.toPx()),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Appliance block underneath with overhang inset
        val overhangInset = (input.overhangM / 0.6).coerceIn(0.05, 0.35).toFloat() * 34.dp.toPx()
        val appLeft = if (isWall) hoodLeft + 2.dp.toPx() else hoodLeft + overhangInset
        val appRight = hoodRight - overhangInset
        drawRoundRect(
            color = goldAccent.copy(alpha = 0.22f),
            topLeft = Offset(appLeft, rangeTopY),
            size = Size((appRight - appLeft).coerceAtLeast(30.dp.toPx()), floorY - rangeTopY),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            color = goldAccent,
            topLeft = Offset(appLeft, rangeTopY),
            size = Size((appRight - appLeft).coerceAtLeast(30.dp.toPx()), floorY - rangeTopY),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Animated rising thermal plume streamlines
        val streamCount = 4
        val appSpan = (appRight - appLeft).coerceAtLeast(30.dp.toPx())
        for (i in 0 until streamCount) {
            val frac = (i + 0.5f) / streamCount
            val startX = appLeft + appSpan * frac
            val waveOffset = sin((flowPhase * 2f * Math.PI + i * 1.3).toDouble()).toFloat() * 4.dp.toPx()
            val plumeBrush = Brush.verticalGradient(
                colors = listOf(sapphireGlow, goldAccent),
                startY = canopyBottomY,
                endY = rangeTopY
            )
            val streamPath = Path().apply {
                moveTo(startX, rangeTopY - 3.dp.toPx())
                cubicTo(
                    startX + waveOffset,
                    (rangeTopY + canopyBottomY) * 0.55f,
                    startX - waveOffset,
                    (rangeTopY + canopyBottomY) * 0.35f,
                    startX + (ductCenterX - startX) * 0.25f,
                    canopyBottomY + 2.dp.toPx()
                )
            }
            drawPath(
                path = streamPath,
                brush = plumeBrush,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(8.dp.toPx(), 6.dp.toPx()),
                        phase = -flowPhase * 28.dp.toPx()
                    )
                )
            )
        }

        // Animated upward arrow in duct
        val arrowY = canopyTopY - 6.dp.toPx() - flowPhase * (canopyTopY - h * 0.14f).coerceAtLeast(12.dp.toPx())
        drawLine(
            color = goldAccent,
            start = Offset(ductCenterX, arrowY + 12.dp.toPx()),
            end = Offset(ductCenterX, arrowY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Clearance dimension callout on right side
        val dimX = hoodRight + 14.dp.toPx()
        if (dimX < w - 42.dp.toPx()) {
            drawLine(
                color = goldAccent.copy(alpha = 0.85f),
                start = Offset(dimX, canopyBottomY),
                end = Offset(dimX, rangeTopY),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(goldAccent, Offset(dimX - 4.dp.toPx(), canopyBottomY), Offset(dimX + 4.dp.toPx(), canopyBottomY), 1.2.dp.toPx())
            drawLine(goldAccent, Offset(dimX - 4.dp.toPx(), rangeTopY), Offset(dimX + 4.dp.toPx(), rangeTopY), 1.2.dp.toPx())

            val hLabel = "H=${String.format(Locale.US, "%.2f", input.clearanceHeightM)}m"
            val measured = textMeasurer.measure(
                text = hLabel,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = goldAccent
                )
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(dimX + 5.dp.toPx(), (canopyBottomY + rangeTopY) / 2f - measured.size.height / 2f)
            )
        }

        // Duct velocity badge label inside top right
        val ductBadgeText = "V_duct: ${String.format(Locale.US, "%.2f", result.ductVelocityMs)} m/s"
        val ductMeasure = textMeasurer.measure(
            text = ductBadgeText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = sapphireGlow
            )
        )
        drawText(
            textLayoutResult = ductMeasure,
            topLeft = Offset(
                (ductCenterX + ductWidthPx / 2f + 8.dp.toPx()).coerceAtMost(w - ductMeasure.size.width - 8.dp.toPx()),
                h * 0.08f
            )
        )

        // Hood Length & Position footer label
        val posText = input.hoodPositionNumber.ifBlank { "POS-01" }
        val lenLabel = "$posText • L=${String.format(Locale.US, "%.2f", input.hoodLengthM)}m × W=${String.format(Locale.US, "%.2f", input.hoodDepthM)}m (${input.hoodType.shortLabel}, ${input.kitchenLayout.shortLabel})"
        val lenMeasure = textMeasurer.measure(
            text = lenLabel,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                color = crispLabel.copy(alpha = 0.88f)
            )
        )
        drawText(
            textLayoutResult = lenMeasure,
            topLeft = Offset(centerX - lenMeasure.size.width / 2f, floorY + 5.dp.toPx())
        )
    }
}
