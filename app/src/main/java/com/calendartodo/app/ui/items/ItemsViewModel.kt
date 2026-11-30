package com.calendartodo.app.ui.items

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.APPLICATION_KEY
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

    fun addItem(name: String, color: Int, isDefaultDaily: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val sortOrder = (items.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            repo.insertItem(
                Item(
                    name = name.trim(),
                    color = color,
                    isDefaultDaily = isDefaultDaily,
                    sortOrder = sortOrder
                )
            )
        }
    }

    fun updateItem(item: Item) {
        viewModelScope.launch { repo.updateItem(item) }
    }

    fun deleteItem(item: Item) {
        viewModelScope.launch { repo.deleteItem(item) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val db = AppDatabase.getInstance(app)
                val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
                ItemsViewModel(app, repo)
            }
        }
    }
}
