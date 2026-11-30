package com.calendartodo.app.ui.daily

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.DateUtils
import com.calendartodo.app.util.LunarUtils
import java.io.File
import java.time.LocalDate

/**
 * 首页（每日打卡页）
 *
 * 布局：
 * - 顶部：日期切换（左右箭头，历史只读）
 * - 壁纸背景
 * - 当日待办勾选列表（默认事项 + 已添加的非默认事项）
 * - 编辑模式：勾选 → 提交
 * - 添加事项（从事项集合中选）
 */
@Composable
fun DailyScreen(
    onNavigateToItems: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: DailyViewModel = viewModel(factory = DailyViewModel.factory(app))
    val selectedDate by viewModel.selectedDate.collectAsState()
    val allItems by viewModel.allItems.collectAsState()
    val completedItemIds by viewModel.completedItemIds.collectAsState()
    val editingItemIds by viewModel.editingItemIds.collectAsState()
    val isEditing by viewModel.isEditing.collectAsState()
    val todayExtraItemIds by viewModel.todayExtraItemIds.collectAsState()
    val wallpaperFile by viewModel.wallpaperFile.collectAsState()
    val isEditable by viewModel.isEditable.collectAsState()

    val today = DateUtils.today()
    val (lunarStr, festival) = remember(selectedDate) {
        LunarUtils.solarToLunar(selectedDate)
    }

    // 当日显示的事项：默认事项 + 用户额外添加的事项
    val displayItems by remember(allItems, todayExtraItemIds) {
        derivedStateOf {
            allItems.filter { it.isDefaultDaily || todayExtraItemIds.contains(it.id) }
        }
    }

    // 添加事项弹窗
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 壁纸背景
        WallpaperBackground(filePath = wallpaperFile)

        // 半透明渐变遮罩，提升可读性
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        // 内容
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // 顶部日期切换
            DateHeader(
                date = selectedDate,
                lunarStr = lunarStr,
                festival = festival,
                onPrev = { viewModel.selectDate(selectedDate.minusDays(1)) },
                onNext = { viewModel.selectDate(selectedDate.plusDays(1)) },
                onToday = { viewModel.selectDate(today) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 提示：历史日期只读
            if (!isEditable) {
                ReadOnlyBanner()
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 事项列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayItems, key = { it.id }) { item ->
                    val checked = if (isEditing) editingItemIds.contains(item.id)
                                  else completedItemIds.contains(item.id)
                    TodoRow(
                        item = item,
                        checked = checked,
                        enabled = isEditable && isEditing,
                        onToggle = { viewModel.toggleEdit(item.id) }
                    )
                }
                // 编辑模式下显示「添加事项」按钮
                if (isEditable && isEditing) {
                    item {
                        TextButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("添加今日事项", color = Color.White)
                        }
                    }
                }
            }

            // 底部操作按钮
            if (isEditable) {
                BottomActions(
                    isEditing = isEditing,
                    onEdit = { viewModel.startEditing() },
                    onCancel = { viewModel.cancelEditing() },
                    onSubmit = { viewModel.submitToday() },
                    onChangeWallpaper = { viewModel.changeWallpaper() },
                    onManageItems = onNavigateToItems
                )
            }
        }
    }

    // 添加事项弹窗
    if (showAddDialog) {
        AddItemDialog(
            allItems = allItems,
            excludeIds = run {
                val base = completedItemIds + todayExtraItemIds
                if (isEditing) editingItemIds + base else base
            },
            onAdd = { item ->
                viewModel.addTodayItem(item.id)
                // 添加后自动勾选（编辑模式）
                if (isEditing) viewModel.toggleEdit(item.id)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun WallpaperBackground(filePath: String?) {
    if (filePath != null) {
        AsyncImage(
            model = File(filePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        // 默认背景（内置占位色，后续可替换为内置默认图）
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A237E)))
    }
}

@Composable
private fun DateHeader(
    date: LocalDate,
    lunarStr: String,
    festival: String?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "前一天", tint = Color.White)
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = DateUtils.displayFull(date),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (festival != null) "$lunarStr · $festival" else lunarStr,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "后一天", tint = Color.White)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        TextButton(onClick = onToday) {
            Text("回到今天", color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun ReadOnlyBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("历史日期，仅可查看", color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
private fun TodoRow(
    item: Item,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(enabled = enabled) { onToggle() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = Color(item.color),
                uncheckedColor = Color.White,
                checkmarkColor = Color.White
            )
        )
        Spacer(Modifier.width(8.dp))
        Text(item.name, color = Color.White, fontSize = 16.sp)
    }
}

@Composable
private fun BottomActions(
    isEditing: Boolean,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
    onChangeWallpaper: () -> Unit,
    onManageItems: () -> Unit
) {
    if (!isEditing) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("编辑今日")
            }
            OutlinedButton(onClick = onChangeWallpaper) {
                Icon(Icons.Default.Wallpaper, contentDescription = null, tint = Color.White)
            }
            OutlinedButton(onClick = onManageItems) {
                Icon(Icons.Default.List, contentDescription = null, tint = Color.White)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onSubmit, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("提交")
            }
            OutlinedButton(onClick = onCancel) {
                Text("取消", color = Color.White)
            }
        }
    }
}

@Composable
private fun AddItemDialog(
    allItems: List<Item>,
    excludeIds: Set<Long>,
    onAdd: (Item) -> Unit,
    onDismiss: () -> Unit
) {
    val available = allItems.filter { it.id !in excludeIds }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加今日事项") },
        text = {
            if (available.isEmpty()) {
                Text("没有可添加的事项了。\n请先在「事项集合」中创建新事项。")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(available, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAdd(item) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(item.color))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(item.name)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}
