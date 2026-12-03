package com.calendartodo.app.ui.daily

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.data.Item
import com.calendartodo.app.ui.components.WallpaperBackground
import com.calendartodo.app.ui.components.neumorphicCard
import com.calendartodo.app.ui.theme.CardWarm
import com.calendartodo.app.ui.theme.InkBrown
import com.calendartodo.app.ui.theme.InkBrownLight
import com.calendartodo.app.ui.theme.InkBrownMuted
import com.calendartodo.app.ui.theme.SageGreen
import com.calendartodo.app.util.DateUtils
import com.calendartodo.app.util.LunarUtils
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScreen(
    initialDate: LocalDate? = null,
    onNavigateToItems: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: DailyViewModel = viewModel(factory = DailyViewModel.factory(app))

    // 进入页面时跳到指定日期（来自日历点击）
    LaunchedEffect(initialDate) {
        if (initialDate != null) viewModel.selectDate(initialDate)
    }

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

    val displayItems by remember(allItems, todayExtraItemIds) {
        derivedStateOf {
            allItems.filter { it.isDefaultDaily || todayExtraItemIds.contains(it.id) }
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 淡化壁纸背景
        WallpaperBackground(wallpaperPath = wallpaperFile)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // 顶部日期卡片
            DateHeader(
                date = selectedDate,
                lunarStr = lunarStr,
                festival = festival,
                isToday = selectedDate == today,
                onPrev = { viewModel.selectDate(selectedDate.minusDays(1)) },
                onNext = { viewModel.selectDate(selectedDate.plusDays(1)) },
                onToday = { viewModel.selectDate(today) },
                onPickDate = { showDatePicker = true }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 历史日期只读提示
            AnimatedVisibility(
                visible = !isEditable,
                enter = fadeIn() + scaleIn(initialScale = 0.95f),
                exit = fadeOut() + scaleOut(targetScale = 0.95f)
            ) {
                ReadOnlyBanner()
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 事项列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                if (isEditable && isEditing) {
                    item {
                        AddTodayItemButton(onClick = { showAddDialog = true })
                    }
                }
            }

            // 底部操作
            if (isEditable) {
                Spacer(modifier = Modifier.height(8.dp))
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

    if (showAddDialog) {
        AddItemDialog(
            allItems = allItems,
            excludeIds = run {
                val base = completedItemIds + todayExtraItemIds
                if (isEditing) editingItemIds + base else base
            },
            onAdd = { item ->
                viewModel.addTodayItem(item.id)
                if (isEditing) viewModel.toggleEdit(item.id)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    // 日期选择器：直接跳任意日期，避免一天天翻
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.toEpochDay() * 24L * 60L * 60L * 1000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val days = millis / (24L * 60L * 60L * 1000L)
                        viewModel.selectDate(LocalDate.ofEpochDay(days))
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DateHeader(
    date: LocalDate,
    lunarStr: String,
    festival: String?,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPickDate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicCard(cornerRadius = 24.dp, elevation = 8.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(icon = Icons.Default.ChevronLeft, onClick = onPrev)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPickDate() }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${date.monthValue}月${date.dayOfMonth}日",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown
                    )
                    Text(
                        text = "${date.year}年 · ${DateUtils.weekdayCn(date)} · 点击选日期",
                        fontSize = 13.sp,
                        color = InkBrownLight
                    )
                }
                CircleIconButton(icon = Icons.Default.ChevronRight, onClick = onNext)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (festival != null) "$lunarStr · $festival" else lunarStr,
                    fontSize = 13.sp,
                    color = if (festival != null) MaterialTheme.colorScheme.error else InkBrownMuted
                )
                if (!isToday) {
                    Spacer(Modifier.width(12.dp))
                    TextButton(onClick = onToday, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Text("回到今天", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, tween(120), label = "btn")
    Box(
        modifier = Modifier
            .size(40.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ReadOnlyBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = InkBrownMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("历史日期，仅可查看", fontSize = 13.sp, color = InkBrownLight)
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(100), label = "todo")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .then(
                if (enabled) Modifier.clickable(interactionSource = interaction, indication = null) { onToggle() }
                else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Material 3 规范 Checkbox：勾选色用事项颜色
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(item.color),
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                )
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = item.name,
                fontSize = 16.sp,
                color = InkBrown,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AddTodayItemButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(100), label = "add")
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("添加今日事项", color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
        }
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(text = "编辑今日", icon = Icons.Default.Edit, onClick = onEdit, modifier = Modifier.weight(1f))
            SecondaryButton(icon = Icons.Default.Wallpaper, onClick = onChangeWallpaper)
            SecondaryButton(icon = Icons.Default.List, onClick = onManageItems)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(text = "提交", icon = Icons.Default.Check, onClick = onSubmit, modifier = Modifier.weight(1f))
            SecondaryButton(text = "取消", onClick = onCancel)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(120), label = "primary")
    Button(
        onClick = onClick,
        modifier = modifier.scale(scale),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SecondaryButton(icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit, text: String? = null) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, tween(120), label = "secondary")
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.scale(scale),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = if (text == null) 16.dp else 20.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        if (text != null) {
            if (icon != null) Spacer(Modifier.width(6.dp))
            Text(text, color = MaterialTheme.colorScheme.primary)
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
        shape = RoundedCornerShape(20.dp),
        title = { Text("添加今日事项", fontWeight = FontWeight.Bold) },
        text = {
            if (available.isEmpty()) {
                Text("没有可添加的事项了。\n请先在「事项集合」中创建新事项。")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(available, key = { it.id }) { item ->
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(100), label = "item")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .clickable(interactionSource = interaction, indication = null) { onAdd(item) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.color))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(item.name, color = InkBrown)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}
