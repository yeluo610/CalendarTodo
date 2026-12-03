package com.calendartodo.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.util.DateUtils
import com.calendartodo.app.util.LunarUtils
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onDateClick: (LocalDate) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.factory(app))
    val year by viewModel.displayedYear.collectAsState()
    val month by viewModel.displayedMonth.collectAsState()
    val completionMap by viewModel.completionMap.collectAsState()
    val defaultItemCount by viewModel.defaultItemCount.collectAsState()
    val recordedDates by viewModel.recordedDates.collectAsState()

    val today = DateUtils.today()
    val gridDays = remember(year, month) { DateUtils.calendarGridDays(year, month) }

    // 周历：当前周（以今天为中心）
    val weekStart = remember(today) { today.with(DayOfWeek.MONDAY) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(DateUtils.displayMonth(year, month), color = MaterialTheme.colorScheme.primary) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.changeMonth(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "上一月")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.changeMonth(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "下一月")
                    }
                    IconButton(onClick = { viewModel.goToToday() }) {
                        Icon(Icons.Default.Today, contentDescription = "今天")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // 内容容器：统一卡片底色，与其他页面风格一致
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // 周历视图
                    Text("本周", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    WeekRow(weekDays, today, completionMap, defaultItemCount, onDateClick)

                    Spacer(Modifier.height(16.dp))

                    // 月历视图
                    WeekdayHeader()
                    Spacer(Modifier.height(4.dp))
                    // 6 行 7 列网格
                    gridDays.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            week.forEach { day ->
                                DayCell(
                                    day = day,
                                    isCurrentMonth = day.monthValue == month,
                                    isToday = day == today,
                                    today = today,
                                    completedCount = completionMap[DateUtils.format(day)],
                                    defaultCount = defaultItemCount,
                                    isRecorded = recordedDates.contains(DateUtils.format(day)),
                                    onDateClick = onDateClick,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    Spacer(Modifier.height(8.dp))
                    // 图例
                    CalendarLegend()
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        weekdays.forEach { w ->
            Text(
                text = w,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeekRow(
    days: List<LocalDate>,
    today: LocalDate,
    completionMap: Map<String, Int>,
    defaultCount: Int,
    onDateClick: (LocalDate) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { day ->
            DayCell(
                day = day,
                isCurrentMonth = true,
                isToday = day == today,
                today = today,
                completedCount = completionMap[DateUtils.format(day)],
                defaultCount = defaultCount,
                isRecorded = completionMap.containsKey(DateUtils.format(day)),
                onDateClick = onDateClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    today: LocalDate,
    completedCount: Int?,
    defaultCount: Int,
    isRecorded: Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val (lunarStr, festival) = remember(day) { LunarUtils.solarToLunar(day) }

    val bgColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        isRecorded && completedCount != null -> {
            // 部分完成=浅色，全完成=深色
            if (defaultCount > 0 && completedCount >= defaultCount)
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        }
        else -> Color.Transparent
    }

    val textColor = when {
        isToday -> MaterialTheme.colorScheme.onPrimary
        !isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isToday) 2.dp else 0.dp,
                color = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onDateClick(day) }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${day.dayOfMonth}",
                color = textColor,
                fontSize = 14.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
            )
            // 农历/节日显示
            Text(
                text = festival ?: lunarStr.takeLast(2),
                color = if (festival != null) Color(0xFFE53935) else textColor.copy(alpha = 0.7f),
                fontSize = 9.sp,
                maxLines = 1
            )
            // 完成情况指示点
            if (isRecorded && completedCount != null) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (defaultCount > 0 && completedCount >= defaultCount)
                                Color(0xFF4CAF50)
                            else Color(0xFFFFC107)
                        )
                )
            } else if (day.isBefore(today) && !isToday) {
                // 空缺提醒：过去日期无记录，显示灰色小点
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(Color.Gray.copy(alpha = 0.4f))
                )
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(Color(0xFF4CAF50), "全部完成")
        Spacer(Modifier.width(16.dp))
        LegendItem(Color(0xFFFFC107), "部分完成")
        Spacer(Modifier.width(16.dp))
        LegendItem(Color.Gray.copy(alpha = 0.4f), "未记录")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
