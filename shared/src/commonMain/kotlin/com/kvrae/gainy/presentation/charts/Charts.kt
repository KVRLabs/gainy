package com.kvrae.gainy.presentation.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** One point of a time series. [x] is any increasing number (e.g. epoch millis). */
data class ChartPoint(val x: Double, val y: Double, val xLabel: String, val yLabel: String)

data class ChartBar(val label: String, val value: Double, val valueLabel: String, val tooltipLabel: String = label)

private object ChartDefaults {
    val YAxisWidth = 40.dp
    val XAxisHeight = 20.dp
    val LineWidth = 2.dp
    val DotRadius = 4.dp
    val RingWidth = 2.dp
    val MaxBarWidth = 24.dp
    val BarCorner = 4.dp
}

@Composable
private fun axisStyle() = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Chart in a card with a title and a toggle between the chart and a table of its values. */
@Composable
fun ChartCard(
    title: String,
    subtitle: String?,
    tableRows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    chart: @Composable () -> Unit,
) {
    var showTable by remember { mutableStateOf(false) }
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
                if (tableRows.isNotEmpty()) {
                    TextButton(onClick = { showTable = !showTable }) { Text(if (showTable) "Chart" else "Table") }
                }
            }
            when {
                tableRows.isEmpty() -> Text(
                    "Not enough data yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                showTable -> Column(Modifier.padding(top = 8.dp)) {
                    tableRows.forEach { (label, value) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider()
                    }
                }
                else -> chart()
            }
        }
    }
}

/**
 * Single-series line chart: 2dp line over a 10% area wash, ringed end dot labelled with the last value,
 * hairline grid on clean ticks. Drag or tap to inspect a point.
 */
@Composable
fun LineChart(points: List<ChartPoint>, modifier: Modifier = Modifier, height: Dp = 180.dp) {
    if (points.isEmpty()) return
    val color = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val grid = MaterialTheme.colorScheme.outlineVariant
    val textColor = MaterialTheme.colorScheme.onSurface
    val tooltipBg = MaterialTheme.colorScheme.inverseSurface
    val tooltipText = MaterialTheme.colorScheme.inverseOnSurface
    val axis = axisStyle()
    val measurer = rememberTextMeasurer()
    var selected by remember(points) { mutableStateOf<Int?>(null) }

    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    // Start near the data rather than at zero so progress is visible; ticks stay clean.
    val ticks = niceTicks(minY - (maxY - minY) * 0.1, maxY + (maxY - minY) * 0.1)
    val minX = points.first().x
    val maxX = points.last().x

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                contentDescription = "Line chart, ${points.size} points, from ${points.first().yLabel} " +
                    "on ${points.first().xLabel} to ${points.last().yLabel} on ${points.last().xLabel}"
            }
            .pointerInput(points) {
                fun pick(x: Float) {
                    val left = ChartDefaults.YAxisWidth.toPx()
                    val plotWidth = size.width - left - ChartDefaults.DotRadius.toPx() * 2
                    selected = points.indices.minByOrNull { i -> abs(xFor(points[i].x, minX, maxX, left, plotWidth) - x) }
                }
                detectTapGestures { pick(it.x) }
            }
            .pointerInput(points) {
                fun pick(x: Float) {
                    val left = ChartDefaults.YAxisWidth.toPx()
                    val plotWidth = size.width - left - ChartDefaults.DotRadius.toPx() * 2
                    selected = points.indices.minByOrNull { i -> abs(xFor(points[i].x, minX, maxX, left, plotWidth) - x) }
                }
                detectDragGestures(onDragEnd = { selected = null }) { change, _ -> pick(change.position.x) }
            }
    ) {
        val left = ChartDefaults.YAxisWidth.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - ChartDefaults.XAxisHeight.toPx()
        val plotWidth = size.width - left - ChartDefaults.DotRadius.toPx() * 2
        val yMin = ticks.first()
        val yMax = ticks.last()
        fun y(value: Double) = (bottom - (value - yMin) / (yMax - yMin) * (bottom - top)).toFloat()
        fun x(value: Double) = xFor(value, minX, maxX, left, plotWidth)

        drawGrid(ticks, ::y, left, measurer, axis, grid)
        drawXLabels(points.first().xLabel, points.last().xLabel, bottom, left, measurer, axis)

        val offsets = points.map { Offset(x(it.x), y(it.y)) }
        if (offsets.size > 1) {
            val area = Path().apply {
                moveTo(offsets.first().x, bottom)
                offsets.forEach { lineTo(it.x, it.y) }
                lineTo(offsets.last().x, bottom)
                close()
            }
            drawPath(area, color.copy(alpha = 0.1f))
            val line = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                line,
                color,
                style = Stroke(ChartDefaults.LineWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        val highlight = selected ?: offsets.lastIndex
        drawRingedDot(offsets[highlight], color, surface)
        if (selected == null) {
            // Direct label on the last value only.
            val label = measurer.measure(points.last().yLabel, axis.copy(color = textColor, fontWeight = FontWeight.SemiBold))
            val pos = offsets.last()
            drawText(
                label,
                topLeft = Offset(
                    (pos.x - label.size.width).coerceAtLeast(left),
                    (pos.y - label.size.height - 6.dp.toPx()).coerceAtLeast(0f),
                ),
            )
        } else {
            val pos = offsets[highlight]
            drawLine(grid, Offset(pos.x, top), Offset(pos.x, bottom), strokeWidth = 1.dp.toPx())
            drawRingedDot(pos, color, surface)
            drawTooltip("${points[highlight].xLabel} • ${points[highlight].yLabel}", pos, measurer, axis, tooltipBg, tooltipText)
        }
    }
}

/** Single-series column chart. Tap a column to see its value. */
@Composable
fun ColumnChart(bars: List<ChartBar>, modifier: Modifier = Modifier, height: Dp = 180.dp) {
    if (bars.isEmpty()) return
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val tooltipBg = MaterialTheme.colorScheme.inverseSurface
    val tooltipText = MaterialTheme.colorScheme.inverseOnSurface
    val axis = axisStyle()
    val measurer = rememberTextMeasurer()
    var selected by remember(bars) { mutableStateOf<Int?>(null) }
    val ticks = niceTicks(0.0, bars.maxOf { it.value }.coerceAtLeast(1.0))

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                contentDescription = "Column chart: " + bars.joinToString { "${it.tooltipLabel} ${it.valueLabel}" }
            }
            .pointerInput(bars) {
                detectTapGestures { tap ->
                    val left = ChartDefaults.YAxisWidth.toPx()
                    val slot = (size.width - left) / bars.size
                    val index = ((tap.x - left) / slot).toInt()
                    selected = if (index in bars.indices && index != selected) index else null
                }
            }
    ) {
        val left = ChartDefaults.YAxisWidth.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - ChartDefaults.XAxisHeight.toPx()
        val yMax = ticks.last()
        fun y(value: Double) = (bottom - value / yMax * (bottom - top)).toFloat()

        drawGrid(ticks, ::y, left, measurer, axis, grid)
        val slot = (size.width - left) / bars.size
        val barWidth = minOf(ChartDefaults.MaxBarWidth.toPx(), slot * 0.6f)
        val corner = ChartDefaults.BarCorner.toPx()
        // Label every nth column so labels never collide.
        val maxLabelWidth = bars.maxOf { measurer.measure(it.label, axis).size.width }
        val labelEvery = maxOf(1, kotlin.math.ceil((maxLabelWidth + 8.dp.toPx()) / slot).toInt())
        bars.forEachIndexed { index, bar ->
            val centerX = left + slot * index + slot / 2
            val barTop = y(bar.value)
            if (bar.value > 0) {
                // Rounded data end, square at the baseline.
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = centerX - barWidth / 2,
                            top = barTop,
                            right = centerX + barWidth / 2,
                            bottom = bottom,
                            topLeftCornerRadius = CornerRadius(corner),
                            topRightCornerRadius = CornerRadius(corner),
                        )
                    )
                }
                drawPath(path, if (selected == null || selected == index) color else color.copy(alpha = 0.4f))
            }
            if (index % labelEvery == 0 || index == bars.lastIndex && bars.size % labelEvery == 1) {
                val label = measurer.measure(bar.label, axis)
                drawText(label, topLeft = Offset(centerX - label.size.width / 2, bottom + 4.dp.toPx()))
            }
        }
        selected?.let { index ->
            val bar = bars[index]
            val anchor = Offset(left + slot * index + slot / 2, y(bar.value))
            drawTooltip("${bar.tooltipLabel} • ${bar.valueLabel}", anchor, measurer, axis, tooltipBg, tooltipText)
        }
    }
}

private fun xFor(value: Double, minX: Double, maxX: Double, left: Float, plotWidth: Float): Float =
    if (maxX == minX) left + plotWidth / 2 else (left + (value - minX) / (maxX - minX) * plotWidth).toFloat()

private fun DrawScope.drawGrid(
    ticks: List<Double>,
    y: (Double) -> Float,
    left: Float,
    measurer: TextMeasurer,
    style: TextStyle,
    color: Color,
) {
    ticks.forEach { tick ->
        val yPos = y(tick)
        drawLine(color, Offset(left, yPos), Offset(size.width, yPos), strokeWidth = 1.dp.toPx())
        val label = measurer.measure(formatTick(tick), style)
        drawText(label, topLeft = Offset(left - label.size.width - 6.dp.toPx(), yPos - label.size.height / 2))
    }
}

private fun DrawScope.drawXLabels(
    first: String,
    last: String,
    bottom: Float,
    left: Float,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    val start = measurer.measure(first, style)
    drawText(start, topLeft = Offset(left, bottom + 4.dp.toPx()))
    if (last != first) {
        val end = measurer.measure(last, style)
        drawText(end, topLeft = Offset(size.width - end.size.width, bottom + 4.dp.toPx()))
    }
}

private fun DrawScope.drawRingedDot(center: Offset, color: Color, surface: Color) {
    drawCircle(surface, radius = (ChartDefaults.DotRadius + ChartDefaults.RingWidth).toPx(), center = center)
    drawCircle(color, radius = ChartDefaults.DotRadius.toPx(), center = center)
}

private fun DrawScope.drawTooltip(
    text: String,
    anchor: Offset,
    measurer: TextMeasurer,
    style: TextStyle,
    background: Color,
    textColor: Color,
) {
    val layout = measurer.measure(text, style.copy(color = textColor, fontWeight = FontWeight.SemiBold))
    val padding = 6.dp.toPx()
    val boxSize = Size(layout.size.width + padding * 2, layout.size.height + padding * 2)
    val x = (anchor.x - boxSize.width / 2).coerceIn(0f, size.width - boxSize.width)
    val y = (anchor.y - boxSize.height - 10.dp.toPx()).coerceAtLeast(0f)
    drawRoundRect(background, topLeft = Offset(x, y), size = boxSize, cornerRadius = CornerRadius(6.dp.toPx()))
    drawText(layout, topLeft = Offset(x + padding, y + padding))
}

/**
 * Ranked horizontal bars for categories (e.g. sets per muscle): label, a bar no thicker than 24dp
 * with a rounded end, and the value at the tip. Text stays in text colors; only the bar is colored.
 */
@Composable
fun HorizontalBars(bars: List<ChartBar>, modifier: Modifier = Modifier) {
    if (bars.isEmpty()) return
    val color = MaterialTheme.colorScheme.primary
    val max = bars.maxOf { it.value }.coerceAtLeast(1.0)
    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        bars.forEach { bar ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 3.dp).semantics { contentDescription = "${bar.label}: ${bar.valueLabel}" },
            ) {
                Text(bar.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.35f))
                BoxWithConstraints(Modifier.weight(0.65f)) {
                    // The longest bar takes 75% of the space so its value label always fits after it.
                    val barWidth = maxWidth * 0.75f * (bar.value / max).toFloat().coerceIn(0.02f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.width(barWidth).height(16.dp)) {
                            val corner = ChartDefaults.BarCorner.toPx()
                            val path = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = 0f, top = 0f, right = size.width, bottom = size.height,
                                        topRightCornerRadius = CornerRadius(corner),
                                        bottomRightCornerRadius = CornerRadius(corner),
                                    )
                                )
                            }
                            drawPath(path, color)
                        }
                        Text(
                            bar.valueLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
