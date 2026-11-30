package com.calendartodo.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.data.Item

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    onItemClick: (Long) -> Unit,
    onShowIntersection: (List<Long>) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: StatsViewModel = viewModel(factory = StatsViewModel.factory(app))
    val items by viewModel.items.collectAsState()
    val completedCounts by viewModel.completedCounts.collectAsState()

    val selectedIds = remember { mutableStateListOf<Long>() }

    LaunchedEffect(items) { viewModel.refreshCounts() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("事项统计") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            if (selectedIds.size >= 2) {
                ExtendedFloatingActionButton(
                    onClick = { onShowIntersection(selectedIds.toList()) },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    text = { Text("查看交集 (${selectedIds.size})") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedIds.isNotEmpty()) {
                item {
                    AssistChip(
                        onClick = { selectedIds.clear() },
                        label = { Text("已选 ${selectedIds.size} 项，点击清除选择") }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(items, key = { it.id }) { item ->
                val count = completedCounts[item.id] ?: 0
                val isSelected = item.id in selectedIds
                ItemStatCard(
                    item = item,
                    completedCount = count,
                    isSelected = isSelected,
                    onClick = {
                        if (isSelected) selectedIds.remove(item.id)
                        else selectedIds.add(item.id)
                    },
                    onOpenDetail = { onItemClick(item.id) }
                )
            }
        }
    }
}

@Composable
private fun ItemStatCard(
    item: Item,
    completedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(item.color))
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Medium)
                Text(
                    "累计完成 $completedCount 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenDetail) {
                Text("详情")
            }
        }
    }
}
