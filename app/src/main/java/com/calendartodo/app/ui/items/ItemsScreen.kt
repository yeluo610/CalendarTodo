package com.calendartodo.app.ui.items

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.data.Item
import com.calendartodo.app.ui.components.neumorphicCard
import com.calendartodo.app.ui.theme.InkBrown
import com.calendartodo.app.ui.theme.InkBrownLight
import com.calendartodo.app.ui.theme.InkBrownMuted
import com.calendartodo.app.ui.theme.ItemColorPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: ItemsViewModel = viewModel(factory = ItemsViewModel.factory(app))
    val items by viewModel.items.collectAsState()

    // 进入页面强制刷新完成天数（打卡页提交后数据更新）
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refreshCounts() }

    LaunchedEffect(items) { viewModel.refreshCounts() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Item?>(null) }
    var deletingItem by remember { mutableStateOf<Item?>(null) }
    var addErrorMsg by remember { mutableStateOf("") }
    var editErrorMsg by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("事项集合", color = MaterialTheme.colorScheme.primary) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "新建事项")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("还没有事项，点右下角 + 创建一个吧", color = InkBrownMuted)
                    }
                }
            }
            items(items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    completedCount = viewModel.completedCount(item.id),
                    onEdit = { editingItem = item },
                    onDelete = { deletingItem = item },
                    onToggleDefault = {
                        viewModel.updateItem(item.copy(isDefaultDaily = !item.isDefaultDaily)) { _, _ -> }
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        ItemEditDialog(
            item = null,
            errorMsg = addErrorMsg,
            onConfirm = { name, color, isDefault ->
                viewModel.addItem(name, color, isDefault) { ok, msg ->
                    if (ok) {
                        showAddDialog = false
                        addErrorMsg = ""
                    } else {
                        addErrorMsg = msg
                    }
                }
            },
            onDismiss = {
                showAddDialog = false
                addErrorMsg = ""
            }
        )
    }
    editingItem?.let { item ->
        ItemEditDialog(
            item = item,
            errorMsg = editErrorMsg,
            onConfirm = { name, color, isDefault ->
                viewModel.updateItem(item.copy(name = name, color = color, isDefaultDaily = isDefault)) { ok, msg ->
                    if (ok) {
                        editingItem = null
                        editErrorMsg = ""
                    } else {
                        editErrorMsg = msg
                    }
                }
            },
            onDismiss = {
                editingItem = null
                editErrorMsg = ""
            }
        )
    }
    // 删除确认框（问题5：删除前确认，并提示会删除相关打卡记录）
    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("删除事项", fontWeight = FontWeight.Bold) },
            text = {
                Text("确定删除「${item.name}」吗？\n\n该事项的所有打卡记录也会被一并删除，此操作不可撤销。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteItem(item)
                        deletingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { deletingItem = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun ItemCard(
    item: Item,
    completedCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleDefault: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(100), label = "card")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .neumorphicCard(cornerRadius = 18.dp, elevation = 4.dp)
            .clickable(interactionSource = interaction, indication = null) { onEdit() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 颜色圆点
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(item.color))
                    .shadow(2.dp, CircleShape)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Medium, color = InkBrown, fontSize = 16.sp)
                Text(
                    "已完成 $completedCount 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownMuted
                )
            }
            // 每日默认标识
            val chipInteraction = remember { MutableInteractionSource() }
            val chipPressed by chipInteraction.collectIsPressedAsState()
            val chipScale by animateFloatAsState(if (chipPressed) 0.93f else 1f, tween(100), label = "chip")
            FilterChip(
                selected = item.isDefaultDaily,
                onClick = onToggleDefault,
                modifier = Modifier.scale(chipScale),
                label = { Text(if (item.isDefaultDaily) "每日默认" else "非默认", style = MaterialTheme.typography.labelSmall) }
            )
            Spacer(Modifier.width(6.dp))
            // 已使用事项（completedCount > 0）不能删除
            if (completedCount > 0) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "已使用，不可删除",
                    tint = InkBrownMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp)
                )
            } else {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemEditDialog(
    item: Item?,
    errorMsg: String,
    onConfirm: (name: String, color: Int, isDefault: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var selectedColorIndex by remember {
        mutableStateOf(
            item?.color?.let { c ->
                ItemColorPalette.indexOfFirst { it.toArgb() == c }.takeIf { it >= 0 } ?: 0
            } ?: 0
        )
    }
    var isDefault by remember { mutableStateOf(item?.isDefaultDaily ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(if (item == null) "新建事项" else "编辑事项", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("事项名称") },
                    singleLine = true,
                    isError = errorMsg.isNotBlank(),
                    supportingText = {
                        if (errorMsg.isNotBlank()) {
                            Text(errorMsg, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
                Text("选择颜色", style = MaterialTheme.typography.bodyMedium, color = InkBrown)
                // 颜色选择：选中色块内部白色对勾（标准色板样式，干净）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ItemColorPalette.forEachIndexed { i, color ->
                        val isSelected = selectedColorIndex == i
                        val colorInteraction = remember { MutableInteractionSource() }
                        val colorPressed by colorInteraction.collectIsPressedAsState()
                        val colorScale by animateFloatAsState(if (colorPressed) 0.88f else 1f, tween(100), label = "color")
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .scale(colorScale)
                                .clip(CircleShape)
                                .background(color)
                                .clickable(interactionSource = colorInteraction, indication = null) { selectedColorIndex = i },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("每日默认显示", color = InkBrownLight)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), ItemColorPalette[selectedColorIndex].toArgb(), isDefault) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp)
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
