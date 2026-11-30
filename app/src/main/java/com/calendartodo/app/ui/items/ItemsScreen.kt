package com.calendartodo.app.ui.items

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendartodo.app.data.Item
import com.calendartodo.app.ui.theme.ItemColorPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: ItemsViewModel = viewModel(factory = ItemsViewModel.factory(app))
    val items by viewModel.items.collectAsState()

    // 首次加载刷新完成天数
    LaunchedEffect(items) { viewModel.refreshCounts() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Item?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("事项集合") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "新建事项")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("还没有事项，点右下角 + 创建一个吧", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    completedCount = viewModel.completedCount(item.id),
                    onEdit = { editingItem = item },
                    onDelete = { viewModel.deleteItem(item) },
                    onToggleDefault = {
                        viewModel.updateItem(item.copy(isDefaultDaily = !item.isDefaultDaily))
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        ItemEditDialog(
            item = null,
            onConfirm = { name, color, isDefault ->
                viewModel.addItem(name, color, isDefault)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
    editingItem?.let { item ->
        ItemEditDialog(
            item = item,
            onConfirm = { name, color, isDefault ->
                viewModel.updateItem(item.copy(name = name, color = color, isDefaultDaily = isDefault))
                editingItem = null
            },
            onDismiss = { editingItem = null }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEdit() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(item.color))
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Medium)
                Text(
                    "已完成 $completedCount 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // 默认事项标识
            FilterChip(
                selected = item.isDefaultDaily,
                onClick = onToggleDefault,
                label = { Text(if (item.isDefaultDaily) "每日默认" else "非默认", style = MaterialTheme.typography.labelSmall) }
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ItemEditDialog(
    item: Item?,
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
        title = { Text(if (item == null) "新建事项" else "编辑事项") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("事项名称") },
                    singleLine = true
                )
                Text("选择颜色", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ItemColorPalette.forEachIndexed { i, color ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(color)
                                .clickable { selectedColorIndex = i }
                                .then(
                                    if (selectedColorIndex == i) Modifier.padding(2.dp)
                                    else Modifier
                                )
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("每日默认显示")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), ItemColorPalette[selectedColorIndex].toArgb(), isDefault) },
                enabled = name.isNotBlank()
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
