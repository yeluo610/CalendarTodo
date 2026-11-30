package com.calendartodo.app.ui.settings

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.APPLICATION_KEY
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.DayRecord
import com.calendartodo.app.data.DayRecordItem
import com.calendartodo.app.data.Item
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

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val db = AppDatabase.getInstance(app)
                val repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
                SettingsViewModel(app, repo)
            }
        }
    }
}
