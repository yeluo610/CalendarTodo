package com.calendartodo.app.ui.daily

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import com.calendartodo.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 首页（每日打卡页）ViewModel
 *
 * 核心设计：`completedItemIds` 是【DB 响应式视图】——
 * 由 `observeByDate(选中日期)` Flow 驱动，永远等于该日期在 DB 中的真实完成集，
 * 不会过期、不会跨日期串数据。任何写操作都以这个真值为基准，杜绝误删。
 *
 * 业务规则：
 * - 仅今天可编辑；历史/未来日期只读
 * - 提交时 `before` 用 DB 真值、`after` 用用户编辑集，diff 永远正确
 */
class DailyViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    private val _selectedDate = MutableStateFlow(DateUtils.today())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 当前选中日期是否可编辑（仅今天）—— 由选中日期派生，永远准确 */
    val isEditable: StateFlow<Boolean> = _selectedDate
        .map { DateUtils.isToday(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 全部事项列表（用于勾选展示与添加事项时挑选） */
    val allItems: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 当前日期完成的事项 ID 集合 —— 【DB 响应式视图】。
     * flatMapLatest：切换日期时自动取消上一个日期的订阅，订阅新日期，
     * 任何 DB 变更都会自动推送最新值，永不过期、永不串日期。
     */
    val completedItemIds: StateFlow<Set<Long>> = _selectedDate
        .flatMapLatest { date -> repo.observeDayRecordItems(DateUtils.format(date)) }
        .map { list -> list.map { it.itemId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** 编辑中的勾选集合（编辑时基于已有记录增删，提交后保存） */
    private val _editingItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val editingItemIds: StateFlow<Set<Long>> = _editingItemIds.asStateFlow()

    /** 是否处于编辑模式 */
    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    /** 当日临时添加的非默认事项（编辑模式下用） */
    private val _todayExtraItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val todayExtraItemIds: StateFlow<Set<Long>> = _todayExtraItemIds.asStateFlow()

    /** 切换日期：只需改 _selectedDate，completedItemIds 会自动重新订阅新日期的 DB 数据 */
    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _isEditing.value = false
        _editingItemIds.value = emptySet()
        _todayExtraItemIds.value = emptySet()
    }

    /** 进入编辑模式：以当前完成状态为基础。
     *  completedItemIds 是 DB 响应式真值，所以编辑起点永远是真实状态，无竞态。 */
    fun startEditing() {
        if (!DateUtils.isToday(_selectedDate.value)) return
        _editingItemIds.value = completedItemIds.value.toSet()
        _isEditing.value = true
    }

    /** 取消编辑 */
    fun cancelEditing() {
        _isEditing.value = false
        _editingItemIds.value = emptySet()
        _todayExtraItemIds.value = emptySet()
    }

    /** 编辑模式下勾选/取消勾选某事项 */
    fun toggleEdit(itemId: Long) {
        val cur = _editingItemIds.value.toMutableSet()
        if (cur.contains(itemId)) cur.remove(itemId) else cur.add(itemId)
        _editingItemIds.value = cur
    }

    /** 添加今日事项（只能从已有事项集合选） */
    fun addTodayItem(itemId: Long) {
        val cur = _todayExtraItemIds.value.toMutableSet()
        cur.add(itemId)
        _todayExtraItemIds.value = cur
    }

    /** 提交保存今日勾选。
     *  数据安全设计：
     *  1. `after`（用户期望集）在调用时同步捕获，避免异步竞态；
     *  2. `before` 在 launch 内重读 DB 真值（双保险，防多实例并发）；
     *  3. diff 针对 DB 真值：只增用户要的、只删 DB 有但用户不要的，绝不误删。
     *  写入后 completedItemIds 由 Flow 自动刷新，无需手动设。 */
    fun submitToday() {
        if (!DateUtils.isToday(_selectedDate.value)) return
        val dateStr = DateUtils.format(_selectedDate.value)
        val after = _editingItemIds.value.toSet()
        viewModelScope.launch {
            val before = repo.getDayRecordItems(dateStr).map { it.itemId }.toSet()
            val toAdd = after - before
            val toRemove = before - after
            repo.upsertDayRecord(com.calendartodo.app.data.DayRecord(date = dateStr))
            for (id in toAdd) repo.setItemCompleted(dateStr, id, true)
            for (id in toRemove) repo.setItemCompleted(dateStr, id, false)
            _isEditing.value = false
            _todayExtraItemIds.value = emptySet()
            // completedItemIds 由 observeByDate Flow 自动推送最新值，无需手动设
        }
    }

    companion object {
        fun factory(app: Application) = AndroidViewModelFactory(app) { application ->
            val db = AppDatabase.getInstance(application)
            val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
            DailyViewModel(application, repo)
        }
    }
}
