package com.calendartodo.app.ui.stats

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

class StatsViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    val items: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 每个事项的累计完成天数（响应式）。
     * items 流 + DB 完成计数流 combine，任何打卡变更自动推送，无需手动 refresh。
     */
    val completedCounts: StateFlow<Map<Long, Int>> =
        combine(items, repo.observeItemCounts()) { list, counts ->
            val m = counts.associate { it.itemId to it.cnt }
            list.associate { it.id to (m[it.id] ?: 0) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** 兼容旧调用：响应式流已自动更新，无需手动刷新 */
    fun refreshCounts() { /* 由 DB Flow 自动驱动，空实现保留兼容 */ }

    companion object {
        fun factory(app: Application) = AndroidViewModelFactory(app) { application ->
            val db = AppDatabase.getInstance(application)
            val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
            StatsViewModel(application, repo)
        }
    }
}
