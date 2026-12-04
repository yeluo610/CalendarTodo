package com.calendartodo.app.ui.items

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ItemsViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    val items: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 每个事项的累计完成天数（响应式）。
     * 由 items 流 + DB 完成计数流 combine 而成：
     * 任何打卡记录变更都会自动推送最新计数，UI 订阅后自动重组，无需手动 refresh。
     * 缺少打卡记录的事项补 0。
     */
    val completedCounts: StateFlow<Map<Long, Int>> =
        combine(items, repo.observeItemCounts()) { list, counts ->
            val m = counts.associate { it.itemId to it.cnt }
            list.associate { it.id to (m[it.id] ?: 0) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** UI 读取单个事项完成天数 */
    fun completedCount(itemId: Long): Int = completedCounts.value[itemId] ?: 0

    fun addItem(name: String, color: Int, isDefaultDaily: Boolean, onResult: (Boolean, String) -> Unit) {
        if (name.isBlank()) { onResult(false, "名称不能为空"); return }
        viewModelScope.launch {
            val trimmed = name.trim()
            if (repo.getItemByName(trimmed) != null) {
                onResult(false, "事项名称「$trimmed」已存在，请换一个")
                return@launch
            }
            val sortOrder = (items.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            repo.insertItem(
                Item(
                    name = trimmed,
                    color = color,
                    isDefaultDaily = isDefaultDaily,
                    sortOrder = sortOrder
                )
            )
            onResult(true, "")
        }
    }

    fun updateItem(item: Item, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val trimmed = item.name.trim()
            // 查重：排除自己
            val exist = repo.getItemByName(trimmed)
            if (exist != null && exist.id != item.id) {
                onResult(false, "事项名称「$trimmed」已存在，请换一个")
                return@launch
            }
            repo.updateItem(item)
            onResult(true, "")
        }
    }

    fun deleteItem(item: Item) {
        viewModelScope.launch { repo.deleteItem(item) }
    }

    companion object {
        fun factory(app: Application) = AndroidViewModelFactory(app) { application ->
            val db = AppDatabase.getInstance(application)
            val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
            ItemsViewModel(application, repo)
        }
    }
}
