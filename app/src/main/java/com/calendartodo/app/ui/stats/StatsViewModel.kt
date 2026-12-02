package com.calendartodo.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatsViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    val items: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 每个事项的累计完成天数 */
    private val _completedCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val completedCounts: StateFlow<Map<Long, Int>> = _completedCounts.asStateFlow()

    init {
        // 监听 items 变化，每次 items 更新就重新计算完成天数（问题3修复）
        viewModelScope.launch {
            items.collect { list ->
                refreshCounts(list)
            }
        }
    }

    private suspend fun refreshCounts(list: List<Item>) {
        val map = mutableMapOf<Long, Int>()
        for (item in list) {
            map[item.id] = repo.getDatesByItemId(item.id).size
        }
        _completedCounts.value = map
    }

    fun refreshCounts() {
        viewModelScope.launch { refreshCounts(items.value) }
    }

    companion object {
        fun factory(app: Application) = AndroidViewModelFactory(app) { application ->
            val db = AppDatabase.getInstance(application)
            val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
            StatsViewModel(application, repo)
        }
    }
}
