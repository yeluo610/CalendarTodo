package com.calendartodo.app.ui.items

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ItemsViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    val items: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 缓存每个事项的完成天数 */
    private val _completedCounts = mutableMapOf<Long, Int>()
    fun completedCount(itemId: Long): Int = _completedCounts[itemId] ?: 0

    /** 错误事件（如重名），UI 用 Snackbar 展示 */
    private val _errorEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errorEvent: SharedFlow<String> = _errorEvent.asSharedFlow()

    /** 刷新所有事项的完成天数 */
    fun refreshCounts() {
        viewModelScope.launch {
            _completedCounts.clear()
            items.value.forEach { item ->
                val cnt = repo.getDatesByItemId(item.id).size
                _completedCounts[item.id] = cnt
            }
        }
    }

    fun addItem(name: String, color: Int, isDefaultDaily: Boolean, onResult: (Boolean, String) -> Unit) {
        if (name.isBlank()) { onResult(false, "名称不能为空"); return }
        viewModelScope.launch {
            val trimmed = name.trim()
            if (repo.getItemByName(trimmed) != null) {
                val msg = "事项名称「$trimmed」已存在，请换一个"
                _errorEvent.emit(msg)
                onResult(false, msg)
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
                val msg = "事项名称「$trimmed」已存在，请换一个"
                _errorEvent.emit(msg)
                onResult(false, msg)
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
