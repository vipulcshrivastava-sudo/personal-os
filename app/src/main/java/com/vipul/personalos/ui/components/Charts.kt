package com.vipul.personalos.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipul.personalos.data.CatalogData
import com.vipul.personalos.data.DailyLog
import com.vipul.personalos.data.ExerciseSessionLog
import com.vipul.personalos.data.WeightEntry
import com.vipul.personalos.ui.theme.ObsidianColors
import java.util.Locale
import kotlin.math.abs

private fun makeLabelPaint(color: Color, textSizePx: Float, align: Paint.Align = Paint.Align.LEFT): Paint {
    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        this.textSize = textSizePx
        this.textAlign = align
    }
}

private fun buildSmoothCubicPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val cx = (prev.x + curr.x) / 2f
        path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
    }
    return path
}

@Composable
fun ChartTooltipBanner(text: String?) {
    if (text != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .background(ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp))
                .border(1.dp, ObsidianColors.BorderHairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(text = text, color = ObsidianColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Graph 1: Weekly Weight Trajectory (76.3 kg -> 60.0 kg)
 */
@Composable
fun WeightTrajectoryChart(
    entries: List<WeightEntry>,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(entries) { mutableIntStateOf(-1) }
    val safeEntries = if (entries.isEmpty()) listOf(WeightEntry("today", "Start", 76.3f)) else entries
    val selected = safeEntries.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        ChartTooltipBanner(
            selected?.let { "${it.label}: ${String.format(Locale.US, "%.1f", it.weightKg)} kg" }
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(safeEntries) {
                    detectTapGestures { tap ->
                        val padL = 78f
                        val padR = 38f
                        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                        val xs = safeEntries.indices.map { i ->
                            if (safeEntries.size == 1) padL + plotW / 2f else padL + (i.toFloat() / (safeEntries.size - 1)) * plotW
                        }
                        selectedIdx = xs.indices.minByOrNull { abs(xs[it] - tap.x) } ?: -1
                    }
                }
        ) {
            val padL = 78f
            val padR = 38f
            val padT = 24f
            val padB = 42f
            val plotW = size.width - padL - padR
            val plotH = size.height - padT - padB
            val minKg = 58f
            val maxKg = (safeEntries.maxOfOrNull { it.weightKg } ?: 76.3f).coerceAtLeast(78f)

            fun yFor(kg: Float): Float {
                val n = ((kg - minKg) / (maxKg - minKg)).coerceIn(0f, 1f)
                return padT + plotH * (1f - n)
            }

            val axisPaint = makeLabelPaint(ObsidianColors.MutedText, 24f, Paint.Align.RIGHT)
            val milestonePaint = makeLabelPaint(ObsidianColors.WarmAmber, 22f, Paint.Align.LEFT)

            listOf(76f, 69f, 67f, 60f).forEach { kg ->
                val y = yFor(kg)
                drawLine(
                    color = ObsidianColors.BorderHairline.copy(alpha = 0.55f),
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = 1.5f
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "${kg.toInt()}kg",
                    padL - 10f,
                    y + 8f,
                    axisPaint
                )
            }

            // Milestone lines: 69 kg Lean Bulk peak, 67 kg Phase 1 Cut end, 60 kg Final Goal
            val milestones = listOf(
                69.0f to "69.0 Phase 2 Bulk Peak",
                67.0f to "67.0 Phase 1 Cut End",
                60.0f to "60.0 Final Goal"
            )
            milestones.forEach { (kg, label) ->
                val y = yFor(kg)
                val color = if (kg == 60.0f) ObsidianColors.NeonEmerald else ObsidianColors.WarmAmber.copy(alpha = 0.7f)
                drawLine(
                    color = color,
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = if (kg == 60.0f) 3f else 1.8f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    padL + 10f,
                    y - 6f,
                    milestonePaint.apply { this.color = color.toArgb() }
                )
            }

            val pts = safeEntries.mapIndexed { idx, entry ->
                val x = if (safeEntries.size == 1) padL + plotW / 2f else padL + (idx.toFloat() / (safeEntries.size - 1)) * plotW
                Offset(x, yFor(entry.weightKg))
            }

            val linePath = buildSmoothCubicPath(pts)
            if (pts.size >= 2) {
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, padT + plotH)
                    lineTo(pts.first().x, padT + plotH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ObsidianColors.ElectricCyan.copy(alpha = 0.36f),
                            ObsidianColors.ElectricCyan.copy(alpha = 0.0f)
                        ),
                        startY = padT,
                        endY = padT + plotH
                    )
                )
            }

            drawPath(
                path = linePath,
                color = ObsidianColors.ElectricCyan,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )

            val xAxisPaint = makeLabelPaint(ObsidianColors.MutedText, 22f, Paint.Align.CENTER)
            pts.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIdx
                drawCircle(
                    color = if (isSelected) ObsidianColors.NeonEmerald else ObsidianColors.ElectricCyan,
                    radius = if (isSelected) 10f else 6f,
                    center = pt
                )
                if (idx == 0 || idx == pts.lastIndex || idx % 2 == 0) {
                    drawContext.canvas.nativeCanvas.drawText(
                        safeEntries[idx].label,
                        pt.x,
                        size.height - 8f,
                        xAxisPaint
                    )
                }
            }
        }
    }
}

/**
 * Graph 2: Steps vs. Mood Dual Chart (7D / 30D)
 */
@Composable
fun StepsMoodDualChart(
    logs: List<DailyLog>,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(logs) { mutableIntStateOf(-1) }
    val selected = logs.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        ChartTooltipBanner(
            selected?.let {
                "${it.dateKey.takeLast(5)} · ${it.steps} steps · ${CatalogData.moodText(it.mood)}"
            }
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .pointerInput(logs) {
                    detectTapGestures { tap ->
                        if (logs.isEmpty()) return@detectTapGestures
                        val padL = 78f
                        val padR = 24f
                        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                        val stepW = plotW / logs.size
                        val idx = ((tap.x - padL) / stepW).toInt().coerceIn(0, logs.lastIndex)
                        selectedIdx = idx
                    }
                }
        ) {
            if (logs.isEmpty()) return@Canvas
            val padL = 78f
            val padR = 24f
            val padT = 36f
            val padB = 40f
            val plotW = size.width - padL - padR
            val plotH = size.height - padT - padB
            val maxSteps = 18_000f

            fun ySteps(s: Int): Float {
                val n = (s / maxSteps).coerceIn(0f, 1f)
                return padT + plotH * (1f - n)
            }

            fun yMood(m: Int): Float {
                val n = ((m - 1) / 4f).coerceIn(0f, 1f)
                return padT + plotH * (1f - n)
            }

            val axisPaint = makeLabelPaint(ObsidianColors.MutedText, 22f, Paint.Align.RIGHT)

            // 10k baseline & 15k peak lines
            listOf(10_000 to "10k", 15_000 to "15k").forEach { (goal, lbl) ->
                val y = ySteps(goal)
                drawLine(
                    color = if (goal == 10_000) ObsidianColors.ElectricCyan.copy(alpha = 0.65f) else ObsidianColors.WarmAmber.copy(alpha = 0.65f),
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawContext.canvas.nativeCanvas.drawText(lbl, padL - 10f, y + 7f, axisPaint)
            }

            val slotW = plotW / logs.size
            val barW = (slotW * 0.56f).coerceIn(8f, 34f)
            val moodPts = mutableListOf<Offset>()
            val emojiPaint = makeLabelPaint(ObsidianColors.TextPrimary, 26f, Paint.Align.CENTER)
            val xPaint = makeLabelPaint(ObsidianColors.MutedText, 20f, Paint.Align.CENTER)

            logs.forEachIndexed { idx, log ->
                val cx = padL + slotW * idx + slotW / 2f
                val topY = ySteps(log.steps)
                val barH = (padT + plotH - topY).coerceAtLeast(3f)
                val barColor = if (log.steps >= 15_000) {
                    ObsidianColors.WarmAmber
                } else if (log.steps >= 10_000) {
                    ObsidianColors.ElectricCyan
                } else {
                    ObsidianColors.ElectricCyan.copy(alpha = 0.35f)
                }

                drawRoundRect(
                    color = if (idx == selectedIdx) ObsidianColors.NeonEmerald else barColor,
                    topLeft = Offset(cx - barW / 2f, topY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val mPt = Offset(cx, yMood(log.mood))
                moodPts.add(mPt)

                if (logs.size <= 14 || idx % 4 == 0 || idx == logs.lastIndex) {
                    drawContext.canvas.nativeCanvas.drawText(
                        log.dateKey.takeLast(2),
                        cx,
                        size.height - 8f,
                        xPaint
                    )
                }
            }

            val moodPath = buildSmoothCubicPath(moodPts)
            drawPath(
                path = moodPath,
                color = ObsidianColors.NeonEmerald,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )

            moodPts.forEachIndexed { idx, pt ->
                drawCircle(color = ObsidianColors.Background, radius = 8f, center = pt)
                drawCircle(color = ObsidianColors.NeonEmerald, radius = 5f, center = pt)
                if (logs.size <= 10 || idx % 2 == 0 || idx == selectedIdx) {
                    drawContext.canvas.nativeCanvas.drawText(
                        CatalogData.moodEmoji(logs[idx].mood),
                        pt.x,
                        pt.y - 12f,
                        emojiPaint
                    )
                }
            }
        }
    }
}

/**
 * Graph 3: Gym Progressive Overload Chart (Exercise Strength or Weekly Volume)
 */
@Composable
fun ProgressiveOverloadChart(
    logs: List<ExerciseSessionLog>,
    isWeeklyVolumeMode: Boolean,
    modifier: Modifier = Modifier
) {
    data class OverloadPoint(val label: String, val value: Float, val subLabel: String)

    val points = remember(logs, isWeeklyVolumeMode) {
        if (isWeeklyVolumeMode) {
            logs.groupBy { it.dateKey.take(7) + "·" + ((it.dateKey.takeLast(2).toIntOrNull() ?: 1) - 1) / 7 }
                .entries
                .mapIndexed { idx, entry ->
                    val vol = entry.value.sumOf { it.volumeKg.toDouble() }.toFloat()
                    OverloadPoint("W${idx + 1}", vol, "${vol.toInt()} kg vol")
                }
        } else {
            logs.sortedBy { it.dateKey }.map {
                val isSeconds = it.metricType == com.vipul.personalos.data.ExerciseMetricType.SECONDS
                val primary = if (isSeconds) it.seconds.toFloat() else it.weightKg
                val unit = if (isSeconds) "${it.seconds}s hold" else "${it.weightKg}kg × ${it.reps}"
                OverloadPoint(it.dateKey.takeLast(5), primary, unit)
            }
        }
    }

    var selectedIdx by remember(points) { mutableIntStateOf(-1) }
    val selected = points.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        ChartTooltipBanner(selected?.let { "${it.label}: ${it.subLabel}" })
        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(ObsidianColors.ElevatedCard, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Log sets in Gym & Cut to chart progressive overload",
                    color = ObsidianColors.MutedText,
                    fontSize = 13.sp
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            val padL = 74f
                            val padR = 24f
                            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                            val xs = points.indices.map { i ->
                                if (points.size == 1) padL + plotW / 2f else padL + (i.toFloat() / (points.size - 1)) * plotW
                            }
                            selectedIdx = xs.indices.minByOrNull { abs(xs[it] - tap.x) } ?: -1
                        }
                    }
            ) {
                val padL = 74f
                val padR = 24f
                val padT = 24f
                val padB = 38f
                val plotW = size.width - padL - padR
                val plotH = size.height - padT - padB

                val minV = (points.minOf { it.value } * 0.8f).coerceAtLeast(0f)
                val maxV = (points.maxOf { it.value } * 1.15f).coerceAtLeast(minV + 5f)
                val axisPaint = makeLabelPaint(ObsidianColors.MutedText, 22f, Paint.Align.RIGHT)
                val xPaint = makeLabelPaint(ObsidianColors.MutedText, 20f, Paint.Align.CENTER)

                val midV = (minV + maxV) / 2f
                listOf(minV, midV, maxV).forEach { v ->
                    val n = ((v - minV) / (maxV - minV)).coerceIn(0f, 1f)
                    val y = padT + plotH * (1f - n)
                    drawLine(
                        color = ObsidianColors.BorderHairline.copy(alpha = 0.55f),
                        start = Offset(padL, y),
                        end = Offset(size.width - padR, y),
                        strokeWidth = 1.5f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${v.toInt()}",
                        padL - 10f,
                        y + 7f,
                        axisPaint
                    )
                }

                val pts = points.mapIndexed { idx, p ->
                    val x = if (points.size == 1) padL + plotW / 2f else padL + (idx.toFloat() / (points.size - 1)) * plotW
                    val n = ((p.value - minV) / (maxV - minV)).coerceIn(0f, 1f)
                    Offset(x, padT + plotH * (1f - n))
                }

                val path = buildSmoothCubicPath(pts)
                if (pts.size >= 2) {
                    val fill = Path().apply {
                        addPath(path)
                        lineTo(pts.last().x, padT + plotH)
                        lineTo(pts.first().x, padT + plotH)
                        close()
                    }
                    drawPath(
                        path = fill,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                ObsidianColors.WarmAmber.copy(alpha = 0.35f),
                                ObsidianColors.WarmAmber.copy(alpha = 0.0f)
                            ),
                            startY = padT,
                            endY = padT + plotH
                        )
                    )
                }
                drawPath(path, ObsidianColors.WarmAmber, style = Stroke(width = 5f, cap = StrokeCap.Round))

                pts.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx == selectedIdx) ObsidianColors.NeonEmerald else ObsidianColors.WarmAmber,
                        radius = if (idx == selectedIdx) 9f else 6f,
                        center = pt
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        points[idx].label,
                        pt.x,
                        size.height - 8f,
                        xPaint
                    )
                }
            }
        }
    }
}

/**
 * Graph 4: Daily Consistency / Win % Trend (14-Day)
 */
@Composable
fun WinConsistencyChart(
    items: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(items) { mutableIntStateOf(-1) }
    val selected = items.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        ChartTooltipBanner(selected?.let { "${it.first}: ${it.second}% Daily Win" })
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .pointerInput(items) {
                    detectTapGestures { tap ->
                        if (items.isEmpty()) return@detectTapGestures
                        val padL = 68f
                        val padR = 24f
                        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                        val xs = items.indices.map { i ->
                            if (items.size == 1) padL + plotW / 2f else padL + (i.toFloat() / (items.size - 1)) * plotW
                        }
                        selectedIdx = xs.indices.minByOrNull { abs(xs[it] - tap.x) } ?: -1
                    }
                }
        ) {
            if (items.isEmpty()) return@Canvas
            val padL = 68f
            val padR = 24f
            val padT = 22f
            val padB = 38f
            val plotW = size.width - padL - padR
            val plotH = size.height - padT - padB
            val axisPaint = makeLabelPaint(ObsidianColors.MutedText, 22f, Paint.Align.RIGHT)
            val xPaint = makeLabelPaint(ObsidianColors.MutedText, 20f, Paint.Align.CENTER)

            listOf(0, 50, 80, 100).forEach { pct ->
                val y = padT + plotH * (1f - pct / 100f)
                drawLine(
                    color = if (pct == 80) ObsidianColors.NeonEmerald.copy(alpha = 0.45f) else ObsidianColors.BorderHairline.copy(alpha = 0.55f),
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = if (pct == 80) 2f else 1.5f,
                    pathEffect = if (pct == 80) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
                )
                drawContext.canvas.nativeCanvas.drawText("$pct%", padL - 10f, y + 7f, axisPaint)
            }

            val pts = items.mapIndexed { idx, (_, win) ->
                val x = if (items.size == 1) padL + plotW / 2f else padL + (idx.toFloat() / (items.size - 1)) * plotW
                Offset(x, padT + plotH * (1f - win.coerceIn(0, 100) / 100f))
            }

            val path = buildSmoothCubicPath(pts)
            if (pts.size >= 2) {
                val fill = Path().apply {
                    addPath(path)
                    lineTo(pts.last().x, padT + plotH)
                    lineTo(pts.first().x, padT + plotH)
                    close()
                }
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ObsidianColors.NeonEmerald.copy(alpha = 0.38f),
                            ObsidianColors.NeonEmerald.copy(alpha = 0.0f)
                        ),
                        startY = padT,
                        endY = padT + plotH
                    )
                )
            }

            drawPath(path, ObsidianColors.NeonEmerald, style = Stroke(width = 5.5f, cap = StrokeCap.Round))

            pts.forEachIndexed { idx, pt ->
                drawCircle(
                    color = if (idx == selectedIdx) ObsidianColors.ElectricCyan else ObsidianColors.NeonEmerald,
                    radius = if (idx == selectedIdx) 9f else 5.5f,
                    center = pt
                )
                if (idx % 2 == 0 || idx == pts.lastIndex) {
                    drawContext.canvas.nativeCanvas.drawText(
                        items[idx].first.takeLast(2),
                        pt.x,
                        size.height - 8f,
                        xPaint
                    )
                }
            }
        }
    }
}
