package com.calendartodo.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntersectionScreen(
    itemIds: List<Long>,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: IntersectionViewModel = viewModel(factory = IntersectionViewModel.factory(app, itemIds))
    val selectedItems by viewModel.selectedItems.collectAsState()
    val intersectionDates by viewModel.intersectionDates.collectAsState()
    val unionDates by viewModel.unionDates.collectAsState()
    val mode by viewModel.mode.collectAsState()

    val displayDates = if (mode == IntersectionMode.INTERSECTION) intersectionDates else unionDates
    val displaySet = displayDates.toSet()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("${selectedItems.size} 事项 · ${mode.label}") },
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
            // 选中事项列表
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedItems.forEach { item ->
                    AssistChip(
                        onClick = {},
                        label = { Text(item.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.color))
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 模式切换
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == IntersectionMode.INTERSECTION,
                    onClick = { viewModel.setMode(IntersectionMode.INTERSECTION) },
                    label = { Text("交集 ${intersectionDates.size} 天") }
                )
                FilterChip(
                    selected = mode == IntersectionMode.UNION,
                    onClick = { viewModel.setMode(IntersectionMode.UNION) },
                    label = { Text("并集 ${unionDates.size} 天") }
                )
            }

            Spacer(Modifier.height(12.dp))

            // 热力图
            HeatmapChart(
                completedDates = displaySet,
                baseColor = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(12.dp))

            // 日期列表
            Text(
                "${mode.label}的日期（${displayDates.size} 天）",
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayDates) { dateStr ->
                    val date = runCatching {
                        com.calendartodo.app.util.DateUtils.parse(dateStr)
                    }.getOrNull()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            date?.let {
                                com.calendartodo.app.util.DateUtils.displayFull(it)
                            } ?: dateStr,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
