package com.calendartodo.app.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendartodo.app.util.DateUtils
import java.time.LocalDate

/**
 * 月度柱状图：近 12 个月每月完成天数
 * @param monthlyCounts key 为 "yyyy-M"，value 为完成天数
 */
@Composable
fun MonthlyBarChart(
    monthlyCounts: Map<String, Int>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    if (monthlyCounts.isEmpty()) {
        Box(modifier.height(180.dp)) { Text("暂无数据") }
        return
    }

    val maxCount = (monthlyCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    val entries = monthlyCounts.entries.toList()
    // 数据按时间正序（最早在最左）
    val sorted = entries.sortedBy { e ->
        val parts = e.key.split("-")
        parts[0].toInt() * 12 + parts[1].toInt()
    }

    Column(modifier = modifier.fillMaxWidth().padding(8.dp)) {
        Text(
            "近 12 个月完成天数",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val labelH = 24f
            val chartH = canvasH - labelH
            val barAreaW = canvasW / sorted.size
            val barW = barAreaW * 0.6f

            sorted.forEachIndexed { i, entry ->
                val parts = entry.key.split("-")
                val month = parts[1].toInt()
                val count = entry.value
                val barH = (count.toFloat() / maxCount) * chartH
                val xLeft = i * barAreaW + (barAreaW - barW) / 2
                val yTop = chartH - barH
                // 柱
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(xLeft, yTop),
                    size = Size(barW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
                // 数值
                drawContext.canvas.nativeCanvas.drawText(
                    count.toString(),
                    xLeft + barW / 2,
                    yTop - 6f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 20f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                )
                // 月份标签
                drawContext.canvas.nativeCanvas.drawText(
                    "${month}月",
                    xLeft + barW / 2,
                    canvasH - 4f,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 22f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                )
            }
        }
    }
}

/**
 * 热力图：一年内每天是否完成（类似 GitHub contribution graph）
 * @param completedDates 完成的日期集合（yyyy-MM-dd）
 * @param baseColor 基础色（完成用），未完成用浅灰
 */
@Composable
fun HeatmapChart(
    completedDates: Set<String>,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val today = DateUtils.today()
    // 取近 365 天，按周排列（每周一列，53 列 × 7 行）
    val days = (0 until 365).map { today.minusDays((364 - it).toLong()) }
    // 把日期按周分组：找到最早的周一
    val firstDay = days.first()
    val gridStart = firstDay.minusDays(firstDay.dayOfWeek.value - 1L)
    val totalWeeks = ((today.toEpochDay() - gridStart.toEpochDay()) / 7 + 1).toInt()
    val weekCount = totalWeeks.coerceIn(1, 53)

    Column(modifier = modifier.fillMaxWidth().padding(8.dp)) {
        Text(
            "近一年打卡热力图",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            val cellSize = (size.width / weekCount).coerceAtMost(14f)
            val gap = 2f
            // 从 gridStart 开始，按周列 × 7 行绘制
            var week = 0
            var day = gridStart
            while (week < weekCount && !day.isAfter(today)) {
                for (row in 0 until 7) {
                    val d = day
                    if (!d.isAfter(today)) {
                        val dateStr = DateUtils.format(d)
                        val isCompleted = completedDates.contains(dateStr)
                        val color = if (isCompleted) baseColor else Color(0xFFE0E0E0)
                        drawRect(
                            color = color,
                            topLeft = Offset(week * (cellSize + gap), row * (cellSize + gap)),
                            size = Size(cellSize, cellSize)
                        )
                    }
                    day = day.plusDays(1)
                }
                week++
            }
        }
    }
}

/**
 * Streak 段图：每月内连续打卡段，横线长度=连续天数
 * 注意：若某月大量 1~2 天短段导致不好看，则不渲染（按计划约定）。
 *
 * @param completedDates 完成日期集合
 * @param baseColor 基础色
 */
@Composable
fun StreakSegmentChart(
    completedDates: Set<String>,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val today = DateUtils.today()
    // 取近 12 个月
    val months = (0 until 12).map { today.minusMonths(it.toLong()) }.reversed()

    // 计算每月连续段
    data class Segment(val monthKey: String, val length: Int)
    val monthSegments = mutableListOf<MutableList<Int>>()
    val monthLabels = mutableListOf<String>()

    for (m in months) {
        val prefix = DateUtils.monthPrefix(m.year, m.monthValue)
        val monthDates = completedDates
            .filter { it.startsWith(prefix) }
            .mapNotNull { runCatching { DateUtils.parse(it) }.getOrNull() }
            .sorted()
        val segs = mutableListOf<Int>()
        if (monthDates.isNotEmpty()) {
            var cur = 1
            for (i in 1 until monthDates.size) {
                if (monthDates[i] == monthDates[i - 1].plusDays(1)) cur++
                else { segs.add(cur); cur = 1 }
            }
            segs.add(cur)
        }
        monthSegments.add(segs)
        monthLabels.add("${m.year}-${m.monthValue}")
    }

    // 判断是否渲染：若超过 60% 的段长度 ≤ 2，则认为「不好看」，不渲染
    val allSegs = monthSegments.flatten()
    if (allSegs.isEmpty()) {
        Box(modifier.fillMaxWidth().padding(16.dp)) {
            Text("暂无连续打卡数据")
        }
        return
    }
    val shortRatio = allSegs.count { it <= 2 }.toFloat() / allSegs.size
    if (shortRatio > 0.6f) {
        Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "连续打卡段图",
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "近期打卡较分散，暂不展示连续段图（多为 1~2 天短段，展示效果不佳）。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxLen = (allSegs.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth().padding(8.dp)) {
        Text(
            "每月连续打卡段",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val rowH = canvasH / 12
            val labelW = 60f
            val segAreaW = canvasW - labelW
            val gap = 4f

            monthSegments.forEachIndexed { row, segs ->
                val y = row * rowH + rowH / 2
                // 月份标签
                drawContext.canvas.nativeCanvas.drawText(
                    monthLabels[row],
                    0f,
                    y,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 22f
                    }
                )
                // 段
                var x = labelW
                for (len in segs) {
                    val w = (len.toFloat() / maxLen) * (segAreaW * 0.8f) + 10f
                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(x, y - rowH / 3),
                        size = Size(w, rowH / 1.5f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                    )
                    // 段长度标注
                    drawContext.canvas.nativeCanvas.drawText(
                        len.toString(),
                        x + w + 4f,
                        y + 4f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.DKGRAY
                            textSize = 20f
                        }
                    )
                    x += w + gap + 20f
                }
            }
        }
    }
}
