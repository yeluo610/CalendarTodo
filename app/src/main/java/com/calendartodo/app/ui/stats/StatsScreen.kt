package com.calendartodo.app.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.data.Item
import com.calendartodo.app.ui.components.WallpaperBackground
import com.calendartodo.app.ui.components.neumorphicCard
import com.calendartodo.app.ui.theme.InkBrown
import com.calendartodo.app.ui.theme.InkBrownLight
import com.calendartodo.app.ui.theme.InkBrownMuted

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

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(wallpaperPath = null)

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("事项统计", color = InkBrown) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = selectedIds.size >= 2,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { onShowIntersection(selectedIds.toList()) },
                        icon = { Icon(Icons.Default.CompareArrows, contentDescription = null) },
                        text = { Text("查看交集 (${selectedIds.size})") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            },
            containerColor = Color.Transparent
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 选中提示
                if (selectedIds.isNotEmpty()) {
                    item {
                        AssistChip(
                            onClick = { selectedIds.clear() },
                            label = { Text("已选 ${selectedIds.size} 项，点击清除选择") }
                        )
                        Spacer(Modifier.height(4.dp))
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
                            // 单个事项：点击直接进详情（问题4修复）
                            // 选中模式下：点击切换选中
                            if (selectedIds.isNotEmpty()) {
                                if (isSelected) selectedIds.remove(item.id)
                                else selectedIds.add(item.id)
                            } else {
                                onItemClick(item.id)
                            }
                        },
                        onLongClick = {
                            // 长按进入多选模式
                            if (isSelected) selectedIds.remove(item.id)
                            else selectedIds.add(item.id)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ItemStatCard(
    item: Item,
    completedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(100), label = "card")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .neumorphicCard(cornerRadius = 18.dp, elevation = 4.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surface,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                 else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(item.color))
                    .shadow(2.dp, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Medium, color = InkBrown, fontSize = 16.sp)
                Text(
                    "累计完成 $completedCount 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownMuted
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = InkBrownLight, modifier = Modifier.size(20.dp))
        }
    }
}
