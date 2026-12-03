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
import com.calendartodo.app.wallpaper.WallpaperManager
import com.calendartodo.app.wallpaper.WallpaperService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 首页（每日打卡页）ViewModel
 *
 * 数据流：
 * - 当前选中日期 (_selectedDate)
 * - 该日期下的 DayRecord（壁纸等元信息）
 * - 该日期下完成的事项 ID 集合
 * - 所有事项列表（用于勾选与展示）
 *
 * 业务规则：
 * - 仅今天可编辑；历史/未来日期只读
 * - 添加今日事项只能从已有事项集合中选
 */
class DailyViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    private val _selectedDate = MutableStateFlow(DateUtils.today())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 当前选中的日期是否可编辑（仅今天可编辑） */
    private val _isEditable = MutableStateFlow(true)
    val isEditable: StateFlow<Boolean> = _isEditable.asStateFlow()

    /** 全部事项列表（用于勾选展示与添加事项时挑选） */
    val allItems: StateFlow<List<Item>> = repo.observeAllItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 当前日期完成的事项 ID 集合 */
    private val _completedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val completedItemIds: StateFlow<Set<Long>> = _completedItemIds.asStateFlow()

    /** 当前日期临时编辑中的勾选集合（编辑时基于已有记录增删，提交后保存） */
    private val _editingItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val editingItemIds: StateFlow<Set<Long>> = _editingItemIds.asStateFlow()

    /** 是否处于编辑模式（今天点击「编辑」后进入，加载当前记录到编辑集合） */
    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    /** 当日显示的事项列表：默认事项 + 用户当天添加的非默认事项 */
    private val _todayExtraItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val todayExtraItemIds: StateFlow<Set<Long>> = _todayExtraItemIds.asStateFlow()

    /** 壁纸文件路径（本地缓存文件，可为 null 用默认图） */
    private val _wallpaperFile = MutableStateFlow<String?>(null)
    val wallpaperFile: StateFlow<String?> = _wallpaperFile.asStateFlow()

    private val wallpaperService = WallpaperService()
    private val wallpaperManager = WallpaperManager(app)

    init {
        // 监听日期变化，加载当天数据
        viewModelScope.launch {
            _selectedDate.collect { date -> loadDateData(date) }
        }
    }

    /** 切换日期 */
    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _isEditing.value = false
        _editingItemIds.value = emptySet()
        _todayExtraItemIds.value = emptySet()
    }

    /** 加载某天的数据：完成事项、壁纸 */
    private suspend fun loadDateData(date: LocalDate) {
        val dateStr = DateUtils.format(date)
        val completed = repo.getDayRecordItems(dateStr).map { it.itemId }.toSet()
        _completedItemIds.value = completed

        // 可编辑状态：仅今天
        _isEditable.value = DateUtils.isToday(date)

        // 加载壁纸：优先当天缓存，其次拉取必应当日壁纸，失败用最近缓存
        loadWallpaper(date)
    }

    private suspend fun loadWallpaper(date: LocalDate) {
        val dateStr = DateUtils.format(date)
        try {
            val cached = wallpaperManager.getCachedFile(date)
            if (cached != null && cached.exists() && cached.length() > 0) {
                android.util.Log.i("DailyVM", "壁纸命中缓存: ${cached.absolutePath} (${cached.length()}B)")
                _wallpaperFile.value = cached.absolutePath
                return
            }
            // 下载必应当日壁纸
            android.util.Log.i("DailyVM", "开始下载壁纸: $dateStr")
            val wp = wallpaperService.fetchBingDailyWallpaper(dateStr)
            if (wp != null) {
                val file = wallpaperManager.downloadAndCache(wp.url, date)
                if (file != null && file.exists() && file.length() > 0) {
                    android.util.Log.i("DailyVM", "壁纸下载成功: ${file.absolutePath} (${file.length()}B)")
                    _wallpaperFile.value = file.absolutePath
                } else {
                    android.util.Log.w("DailyVM", "壁纸下载失败，用最近缓存")
                    _wallpaperFile.value = wallpaperManager.getLatestCachedFile()?.absolutePath
                }
            } else {
                android.util.Log.w("DailyVM", "必应壁纸接口失败，用最近缓存")
                _wallpaperFile.value = wallpaperManager.getLatestCachedFile()?.absolutePath
            }
        } catch (e: Exception) {
            android.util.Log.e("DailyVM", "壁纸加载异常: ${e.message}")
            _wallpaperFile.value = wallpaperManager.getLatestCachedFile()?.absolutePath
        }
    }

    /** 进入编辑模式：以当前完成状态为基础 */
    fun startEditing() {
        if (!DateUtils.isToday(_selectedDate.value)) return
        _editingItemIds.value = _completedItemIds.value.toSet()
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

    /** 提交保存今日勾选（基于已有记录增删，非覆盖） */
    fun submitToday() {
        if (!DateUtils.isToday(_selectedDate.value)) return
        val dateStr = DateUtils.format(_selectedDate.value)
        viewModelScope.launch {
            val before = _completedItemIds.value
            val after = _editingItemIds.value
            // 增加
            val toAdd = after - before
            // 删除
            val toRemove = before - after
            // 先确保 day_records 有该日期记录（外键约束：DayRecordItem 依赖 DayRecord.date）
            repo.upsertDayRecord(com.calendartodo.app.data.DayRecord(date = dateStr))
            for (id in toAdd) repo.setItemCompleted(dateStr, id, true)
            for (id in toRemove) repo.setItemCompleted(dateStr, id, false)
            _completedItemIds.value = after
            _isEditing.value = false
            _todayExtraItemIds.value = emptySet()
        }
    }

    /** 手动换一张壁纸（Unsplash，若有 key；否则用必应随机 idx） */
    fun changeWallpaper() {
        viewModelScope.launch {
            val date = _selectedDate.value
            val dateStr = DateUtils.format(date)
            // 先尝试 Unsplash
            val wp = wallpaperService.fetchUnsplashWallpaper("nature", dateStr)
                ?: wallpaperService.fetchBingDailyWallpaper(dateStr)
            if (wp != null) {
                val file = wallpaperManager.downloadAndCache(wp.url, date)
                _wallpaperFile.value = file?.absolutePath ?: _wallpaperFile.value
            }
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
