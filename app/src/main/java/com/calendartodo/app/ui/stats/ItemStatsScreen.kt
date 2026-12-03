package com.calendartodo.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.ui.charts.HeatmapChart
import com.calendartodo.app.ui.charts.MonthlyBarChart
import com.calendartodo.app.ui.charts.StreakSegmentChart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemStatsScreen(
    itemId: Long,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: ItemStatsViewModel = viewModel(factory = ItemStatsViewModel.factory(app, itemId))
    val itemName by viewModel.itemName.collectAsState()
    val itemColor by viewModel.itemColor.collectAsState()
    val totalDays by viewModel.totalDays.collectAsState()
    val monthlyCounts by viewModel.monthlyCounts.collectAsState()
    val completedDates by viewModel.completedDates.collectAsState()
    val currentStreak by viewModel.currentStreak.collectAsState()
    val longestStreak by viewModel.longestStreak.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(itemName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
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
            // 顶部摘要卡片
            SummaryCard(
                itemName = itemName,
                itemColor = Color(itemColor),
                totalDays = totalDays,
                currentStreak = currentStreak,
                longestStreak = longestStreak
            )
            Spacer(Modifier.height(16.dp))

            // 月度柱状图
            MonthlyBarChart(
                monthlyCounts = monthlyCounts,
                barColor = Color(itemColor)
            )
            Spacer(Modifier.height(16.dp))

            // Streak 段图（内部判断是否渲染）
            StreakSegmentChart(
                completedDates = completedDates,
                baseColor = Color(itemColor)
            )
            Spacer(Modifier.height(16.dp))

            // 热力图
            HeatmapChart(
                completedDates = completedDates,
                baseColor = Color(itemColor)
            )
        }
    }
}

@Composable
private fun SummaryCard(
    itemName: String,
    itemColor: Color,
    totalDays: Int,
    currentStreak: Int,
    longestStreak: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = itemColor.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(itemColor)
                )
                Spacer(Modifier.width(12.dp))
                Text(itemName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem("累计完成", "$totalDays 天", Modifier.weight(1f))
                StatItem("当前连续", "$currentStreak 天", Modifier.weight(1f), iconColor = Color(0xFFFF9800))
                StatItem("最长连续", "$longestStreak 天", Modifier.weight(1f), iconColor = Color(0xFFFF5722))
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, modifier: Modifier, iconColor: Color? = null) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (iconColor != null) {
            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = iconColor)
        }
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
