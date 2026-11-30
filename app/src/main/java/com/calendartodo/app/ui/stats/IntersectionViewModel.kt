package com.calendartodo.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import com.calendartodo.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class IntersectionViewModel(
    app: Application,
    private val repo: AppRepository,
    val itemIds: List<Long>
) : AndroidViewModel(app) {

    /** 选中事项的详情列表 */
    private val _selectedItems = MutableStateFlow<List<Item>>(emptyList())
    val selectedItems: StateFlow<List<Item>> = _selectedItems.asStateFlow()

    /** 交集日期（同时完成所有选中事项的天） */
    private val _intersectionDates = MutableStateFlow<List<String>>(emptyList())
    val intersectionDates: StateFlow<List<String>> = _intersectionDates.asStateFlow()

    /** 并集日期（至少完成一项的天） */
    private val _unionDates = MutableStateFlow<List<String>>(emptyList())
    val unionDates: StateFlow<List<String>> = _unionDates.asStateFlow()

    /** 显示模式：交集 / 并集 */
    private val _mode = MutableStateFlow(IntersectionMode.INTERSECTION)
    val mode: StateFlow<IntersectionMode> = _mode.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            _selectedItems.value = itemIds.mapNotNull { repo.getItemById(it) }
            _intersectionDates.value = repo.getIntersectionDates(itemIds)
            _unionDates.value = repo.getUnionDates(itemIds)
        }
    }

    fun setMode(m: IntersectionMode) { _mode.value = m }

    companion object {
        fun factory(app: Application, itemIds: List<Long>) =
            AndroidViewModelFactory(app) { application ->
                val db = AppDatabase.getInstance(application)
                val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
                IntersectionViewModel(application, repo, itemIds)
            }
    }
}

enum class IntersectionMode(val label: String) {
    INTERSECTION("交集（同时完成）"),
    UNION("并集（至少完成一项）")
}
