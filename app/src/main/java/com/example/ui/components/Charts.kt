package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters

@Composable
fun DailyExpenseAreaChart(
    data: List<Pair<String, Long>>,
    currencySymbol: String,
    modifier: Modifier = Modifier,
) {
    val lineColor = SiteLedgerColors.semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = (data.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(100_00L)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Peak: ${Formatters.formatCompactCurrency(maxVal, currencySymbol)}",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val total = data.sumOf { it.second }
            Text(
                text = "7d Total: ${Formatters.formatCompactCurrency(total, currencySymbol)}",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = lineColor
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            if (data.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val padTop = 10.dp.toPx()
            val padBot = 10.dp.toPx()
            val usableH = h - padTop - padBot

            // Grid lines
            for (g in 0..2) {
                val gy = padTop + (usableH * g / 2f)
                drawLine(color = gridColor, start = Offset(0f, gy), end = Offset(w, gy), strokeWidth = 1.dp.toPx())
            }

            val stepX = if (data.size > 1) w / (data.size - 1) else w / 2f
            val points = data.mapIndexed { idx, (_, value) ->
                val x = idx * stepX
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - ratio)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h - padBot)
                lineTo(points.first().x, h - padBot)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.01f)),
                    startY = padTop,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt, style = Stroke(width = 2.dp.toPx()))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun WeeklyCashflowBarChart(
    data: List<Triple<String, Long, Long>>,
    modifier: Modifier = Modifier,
) {
    val incomeColor = SiteLedgerColors.semantic.income
    val expenseColor = SiteLedgerColors.semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = (data.maxOfOrNull { maxOf(it.second, it.third) } ?: 0L).coerceAtLeast(100_00L)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ChartLegendDot(color = incomeColor, label = "Income")
            ChartLegendDot(color = expenseColor, label = "Expense")
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            if (data.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            for (g in 0..3) {
                val gy = h * g / 3f
                drawLine(color = gridColor, start = Offset(0f, gy), end = Offset(w, gy), strokeWidth = 1.dp.toPx())
            }
            val groupW = w / data.size
            val barW = (groupW * 0.28f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()

            data.forEachIndexed { i, (_, inc, exp) ->
                val center = groupW * i + groupW / 2f
                val incH = ((inc.toFloat() / maxVal) * h).coerceAtLeast(if (inc > 0) 4.dp.toPx() else 0f)
                val expH = ((exp.toFloat() / maxVal) * h).coerceAtLeast(if (exp > 0) 4.dp.toPx() else 0f)

                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(center - barW - gap / 2f, h - incH),
                    size = Size(barW, incH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(center + gap / 2f, h - expH),
                    size = Size(barW, expH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEach { (label, _, _) ->
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HorizontalMetricBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText,
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(5.dp))
        AnimatedProgressBar(progress = fraction, color = color, height = 8.dp)
    }
}
