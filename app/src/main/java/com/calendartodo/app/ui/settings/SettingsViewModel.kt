package com.calendartodo.app.ui.settings

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.DayRecord
import com.calendartodo.app.data.DayRecordItem
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.AndroidViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class BackupData(
    val items: List<ItemDto>,
    val dayRecords: List<DayRecordDto>,
    val dayRecordItems: List<DayRecordItemDto>
)

@Serializable
data class ItemDto(
    val id: Long,
    val name: String,
    val icon: String,
    val color: Int,
    val isDefaultDaily: Boolean,
    val createdAt: Long,
    val sortOrder: Int
)

@Serializable
data class DayRecordDto(
    val date: String,
    val wallpaperUrl: String?,
    val updatedAt: Long
)

@Serializable
data class DayRecordItemDto(
    val date: String,
    val itemId: Long
)

class SettingsViewModel(
    app: Application,
    private val repo: AppRepository
) : AndroidViewModel(app) {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun clearMessage() { _message.value = null }

    /** 导出数据到 Download 目录，返回文件路径 */
    fun exportData() {
        viewModelScope.launch {
            try {
                val items = withContext(Dispatchers.IO) { repo.getAllItems() }
                val dayRecords = withContext(Dispatchers.IO) { repo.getAllDayRecords() }
                val dayRecordItems = mutableListOf<DayRecordItemDto>()
                for (dr in dayRecords) {
                    val items2 = withContext(Dispatchers.IO) { repo.getDayRecordItems(dr.date) }
                    items2.forEach { dayRecordItems.add(DayRecordItemDto(dr.date, it.itemId)) }
                }
                val backup = BackupData(
                    items = items.map { ItemDto(it.id, it.name, it.icon, it.color, it.isDefaultDaily, it.createdAt, it.sortOrder) },
                    dayRecords = dayRecords.map { DayRecordDto(it.date, it.wallpaperUrl, it.updatedAt) },
                    dayRecordItems = dayRecordItems
                )
                val jsonStr = json.encodeToString(BackupData.serializer(), backup)
                val fileName = "CalendarTodo_backup_${System.currentTimeMillis()}.json"
                val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val file = File(dir, fileName)
                withContext(Dispatchers.IO) { file.writeText(jsonStr, Charsets.UTF_8) }
                _message.value = "导出成功：${file.absolutePath}"
            } catch (e: Exception) {
                _message.value = "导出失败：${e.message}"
            }
        }
    }

    /** 从 Uri 导入数据 */
    fun importData(uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonStr = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                } ?: throw Exception("无法读取文件")
                val backup = json.decodeFromString(BackupData.serializer(), jsonStr)
                // 导入事项
                for (dto in backup.items) {
                    repo.insertItem(Item(dto.id, dto.name, dto.icon, dto.color, dto.isDefaultDaily, dto.createdAt, dto.sortOrder))
                }
                // 导入每日记录
                for (dto in backup.dayRecords) {
                    repo.upsertDayRecord(DayRecord(dto.date, dto.wallpaperUrl, dto.updatedAt))
                }
                // 导入完成条目
                for (dto in backup.dayRecordItems) {
                    repo.setItemCompleted(dto.date, dto.itemId, true)
                }
                _message.value = "导入成功：${backup.items.size} 事项，${backup.dayRecords.size} 天记录"
            } catch (e: Exception) {
                _message.value = "导入失败：${e.message}"
            }
        }
    }

    /**
     * 加载示例数据：用于验证导入功能 / 体验完整效果。
     * 生成 6 个事项 + 近 30 天随机打卡记录。
     */
    fun loadSampleData() {
        viewModelScope.launch {
            try {
                // 示例事项（颜色用 ARGB Int，与 ItemColorPalette 对应）
                val sampleItems = listOf(
                    Item(name = "早起", color = 0xFFC8703C.toInt(), isDefaultDaily = true, sortOrder = 1),
                    Item(name = "运动30分钟", color = 0xFF6B7F5C.toInt(), isDefaultDaily = true, sortOrder = 2),
                    Item(name = "阅读", color = 0xFF8C4A4A.toInt(), isDefaultDaily = true, sortOrder = 3),
                    Item(name = "喝水2L", color = 0xFF4A6B5C.toInt(), isDefaultDaily = true, sortOrder = 4),
                    Item(name = "冥想", color = 0xFF7A5C3C.toInt(), isDefaultDaily = false, sortOrder = 5),
                    Item(name = "学英语", color = 0xFFB8763E.toInt(), isDefaultDaily = false, sortOrder = 6)
                )
                val itemIds = sampleItems.map { repo.insertItem(it) }

                // 近 30 天随机打卡（默认事项完成率高，非默认低）
                val today = java.time.LocalDate.now()
                var dayCount = 0
                for (i in 0 until 30) {
                    val date = today.minusDays(i.toLong())
                    val dateStr = date.toString()
                    repo.upsertDayRecord(DayRecord(date = dateStr))
                    itemIds.forEachIndexed { idx, itemId ->
                        // 默认事项（前4个）完成率 70~90%，非默认 25~40%
                        val rate = if (idx < 4) 0.75 + (idx % 3) * 0.05 else 0.25 + (idx % 3) * 0.05
                        if (Math.random() < rate) {
                            repo.setItemCompleted(dateStr, itemId, true)
                            dayCount++
                        }
                    }
                }
                _message.value = "示例数据加载成功：${sampleItems.size} 个事项，30 天打卡记录（共 $dayCount 条完成）"
            } catch (e: Exception) {
                _message.value = "示例数据加载失败：${e.message}"
            }
        }
    }

    companion object {
        fun factory(app: Application) = AndroidViewModelFactory(app) { application ->
            val db = AppDatabase.getInstance(application)
            val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
            SettingsViewModel(application, repo)
        }
    }
}
