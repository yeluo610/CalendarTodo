package com.calendartodo.app.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.APPLICATION_KEY
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class CalendarViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    private val _displayedYear = MutableStateFlow(DateUtils.today().year)
    val displayedYear: StateFlow<Int> = _displayedYear.asStateFlow()

    private val _displayedMonth = MutableStateFlow(DateUtils.today().monthValue)
    val displayedMonth: StateFlow<Int> = _displayedMonth.asStateFlow()

    /** 当月各日期的完成情况：dateStr -> 完成事项数 */
    private val _completionMap = MutableStateFlow<Map<String, Int>>(emptyMap())
    val completionMap: StateFlow<Map<String, Int>> = _completionMap.asStateFlow()

    /** 当月各日期的总默认事项数（用于判断是否全完成） */
    private val _defaultItemCount = MutableStateFlow(0)
    val defaultItemCount: StateFlow<Int> = _defaultItemCount.asStateFlow()

    /** 有完成记录的日期集合（用于空缺提醒：判断某天是否完全没记录） */
    private val _recordedDates = MutableStateFlow<Set<String>>(emptySet())
    val recordedDates: StateFlow<Set<String>> = _recordedDates.asStateFlow()

    init {
        loadMonthData()
    }

    fun changeMonth(delta: Int) {
        var y = _displayedYear.value
        var m = _displayedMonth.value + delta
        while (m < 1) { m += 12; y -= 1 }
        while (m > 12) { m -= 12; y += 1 }
        _displayedYear.value = y
        _displayedMonth.value = m
        loadMonthData()
    }

    /** 跳到今天所在月份 */
    fun goToToday() {
        val t = DateUtils.today()
        _displayedYear.value = t.year
        _displayedMonth.value = t.monthValue
        loadMonthData()
    }

    private fun loadMonthData() {
        viewModelScope.launch {
            val year = _displayedYear.value
            val month = _displayedMonth.value
            val days = DateUtils.daysOfMonth(year, month)

            // 默认事项数
            val defaults = repo.observeAllItems()
            // 这里简单同步拿一次默认事项数
            val allItems = withContext(Dispatchers.IO) { repo.getAllItems() }
            _defaultItemCount.value = allItems.count { it.isDefaultDaily }

            // 查询当月每天的完成数
            val map = mutableMapOf<String, Int>()
            val recorded = mutableSetOf<String>()
            for (day in days) {
                val ds = DateUtils.format(day)
                val items = repo.getDayRecordItems(ds)
                if (items.isNotEmpty()) {
                    map[ds] = items.size
                    recorded.add(ds)
                }
            }
            _completionMap.value = map
            _recordedDates.value = recorded
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val db = AppDatabase.getInstance(app)
                val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
                CalendarViewModel(app, repo)
            }
        }
    }
}
