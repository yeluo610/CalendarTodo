package com.calendartodo.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.createSavedStateHandle
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class ItemStatsViewModel(
    app: Application,
    private val repo: AppRepository,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {

    val itemId: Long = checkNotNull(savedStateHandle["itemId"])

    /** 事项名称 */
    private val _itemName = MutableStateFlow("")
    val itemName: StateFlow<String> = _itemName.asStateFlow()

    /** 事项颜色 */
    private val _itemColor = MutableStateFlow(0xFF6200EE.toInt())
    val itemColor: StateFlow<Int> = _itemColor.asStateFlow()

    /** 累计完成天数 */
    private val _totalDays = MutableStateFlow(0)
    val totalDays: StateFlow<Int> = _totalDays.asStateFlow()

    /** 月度完成天数：年-月 -> 天数 */
    private val _monthlyCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val monthlyCounts: StateFlow<Map<String, Int>> = _monthlyCounts.asStateFlow()

    /** 所有完成日期集合（用于热力图 + Streak） */
    private val _completedDates = MutableStateFlow<Set<String>>(emptySet())
    val completedDates: StateFlow<Set<String>> = _completedDates.asStateFlow()

    /** 当前连续打卡天数 */
    private val _currentStreak = MutableStateFlow(0)
    val currentStreak: StateFlow<Int> = _currentStreak.asStateFlow()

    /** 最长连续打卡天数 */
    private val _longestStreak = MutableStateFlow(0)
    val longestStreak: StateFlow<Int> = _longestStreak.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            val item = repo.getItemById(itemId)
            if (item != null) {
                _itemName.value = item.name
                _itemColor.value = item.color
            }

            val dates = repo.getDatesByItemId(itemId).toSet()
            _completedDates.value = dates
            _totalDays.value = dates.size

            // 月度统计：取近 12 个月
            val today = DateUtils.today()
            val monthly = mutableMapOf<String, Int>()
            for (i in 0 until 12) {
                val d = today.minusMonths(i.toLong())
                val prefix = DateUtils.monthPrefix(d.year, d.monthValue)
                val key = "${d.year}-${d.monthValue}"
                val count = dates.count { it.startsWith(prefix) }
                monthly[key] = count
            }
            _monthlyCounts.value = monthly

            // 连续打卡统计
            computeStreaks(dates)
        }
    }

    private fun computeStreaks(dateStrs: Set<String>) {
        if (dateStrs.isEmpty()) {
            _currentStreak.value = 0
            _longestStreak.value = 0
            return
        }
        val dates = dateStrs.mapNotNull { runCatching { DateUtils.parse(it) }.getOrNull() }.sorted()
        // 最长连续
        var longest = 1
        var cur = 1
        for (i in 1 until dates.size) {
            if (dates[i] == dates[i - 1].plusDays(1)) {
                cur++
                if (cur > longest) longest = cur
            } else {
                cur = 1
            }
        }
        _longestStreak.value = longest

        // 当前连续：从今天往前数
        val today = DateUtils.today()
        var streak = 0
        var d = today
        // 若今天没完成，从昨天开始数（允许今天未打卡仍保持 streak）
        if (!dates.contains(today)) d = today.minusDays(1)
        while (dates.contains(d)) {
            streak++
            d = d.minusDays(1)
        }
        _currentStreak.value = streak
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val savedStateHandle = createSavedStateHandle()
                val db = AppDatabase.getInstance(app)
                val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
                ItemStatsViewModel(app, repo, savedStateHandle)
            }
        }
    }
}
