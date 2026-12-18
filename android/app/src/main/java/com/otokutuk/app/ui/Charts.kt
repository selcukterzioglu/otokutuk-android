package com.otokutuk.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.domain.MonthTotal
import com.otokutuk.app.domain.monthName
import com.otokutuk.app.domain.monthShort

@Composable
fun Donut(slices: List<Pair<Double, Color>>, modifier: Modifier = Modifier, center: @Composable ColumnScope.() -> Unit) {
    val empty = LocalPalette.current.surface2
    val gap = LocalPalette.current.surface
    Box(modifier, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = size.minDimension * 0.15f
            val arc = Size(size.minDimension - width, size.minDimension - width)
            val origin = Offset(width / 2, width / 2)
            val total = slices.sumOf { it.first }
            if (total <= 0) {
                drawArc(empty, 0f, 360f, false, origin, arc, style = Stroke(width))
                return@Canvas
            }
            var start = -90f
            slices.forEach { (value, color) ->
                val sweep = (value / total * 360).toFloat()
                drawArc(color, start, sweep, false, origin, arc, style = Stroke(width))
                if (slices.size > 1) drawArc(gap, start + sweep - 0.8f, 1.6f, false, origin, arc, style = Stroke(width + 2))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = center)
    }
}

/** Six month bar chart; tapping a bar shows that month's total. */
@Composable
fun TrendChart(trend: List<MonthTotal>, money: (Double) -> String) {
    val p = LocalPalette.current
    var selected by remember(trend) { mutableIntStateOf(trend.lastIndex) }
    val max = trend.maxOf { it.total }.coerceAtLeast(1.0)
    Column {
        Label("${monthName(trend[selected].month)}: ${money(trend[selected].total)}", 12, FontWeight.Bold, p.accent)
        Canvas(
            Modifier.fillMaxWidth().height(104.dp).padding(top = 8.dp).pointerInput(trend) {
                detectTapGestures { selected = (it.x / size.width * trend.size).toInt().coerceIn(0, trend.lastIndex) }
            },
        ) {
            val slot = size.width / trend.size
            val bar = minOf(26.dp.toPx(), slot * 0.6f)
            for (i in 0..3) {
                val y = size.height * i / 3
                drawLine(p.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            trend.forEachIndexed { i, m ->
                val h = (m.total / max).toFloat() * size.height
                if (h <= 0) return@forEachIndexed
                drawRoundRect(
                    if (i == selected) p.accent else p.accent.copy(alpha = 0.33f),
                    Offset(slot * i + (slot - bar) / 2, size.height - h), Size(bar, h), CornerRadius(8.dp.toPx()),
                )
            }
        }
        Row(Modifier.padding(top = 4.dp)) {
            trend.forEach {
                Box(Modifier.weight(1f), Alignment.Center) { Muted(monthShort(it.month), 11, weight = FontWeight.SemiBold) }
            }
        }
    }
}
