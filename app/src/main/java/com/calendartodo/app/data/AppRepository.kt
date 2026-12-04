package com.calendartodo.app.data

import com.calendartodo.app.data.DayRecordItemDao
import com.calendartodo.app.data.ItemCount
import kotlinx.coroutines.flow.Flow

/**
 * 数据仓库，统一数据访问入口。
 * 封装 DAO 操作，供 ViewModel 调用。
 */
class AppRepository(
    private val itemDao: ItemDao,
    private val dayRecordDao: DayRecordDao,
    private val dayRecordItemDao: DayRecordItemDao
) {
    // ===== 待办事项 =====
    fun observeAllItems(): Flow<List<Item>> = itemDao.observeAll()
    fun observeDefaultDailyItems(): Flow<List<Item>> = itemDao.observeDefaultDaily()
    suspend fun getAllItems(): List<Item> = itemDao.getAll()
    suspend fun getItemById(id: Long): Item? = itemDao.getById(id)
    suspend fun getItemByName(name: String): Item? = itemDao.getByName(name.trim())
    suspend fun insertItem(item: Item): Long = itemDao.insert(item)
    suspend fun updateItem(item: Item) = itemDao.update(item)
    suspend fun deleteItem(item: Item) = itemDao.delete(item)

    // ===== 每日记录 =====
    fun observeDayRecord(date: String): Flow<DayRecord?> = dayRecordDao.observeByDate(date)
    suspend fun getDayRecord(date: String): DayRecord? = dayRecordDao.getByDate(date)
    suspend fun upsertDayRecord(record: DayRecord) {
        // 用 INSERT IGNORE 确保父行存在，再 touch updatedAt。
        // 绝不用 REPLACE——会触发 CASCADE 删除该日所有完成记录（数据丢失元凶）。
        dayRecordDao.insert(record)
        dayRecordDao.touchUpdatedAt(record.date, record.updatedAt)
    }
    suspend fun getAllDayRecords(): List<DayRecord> = dayRecordDao.getAll()

    // ===== 每日完成事项 =====
    fun observeDayRecordItems(date: String): Flow<List<DayRecordItem>> =
        dayRecordItemDao.observeByDate(date)

    suspend fun getDayRecordItems(date: String): List<DayRecordItem> =
        dayRecordItemDao.getByDate(date)

    suspend fun getDatesByItemId(itemId: Long): List<String> =
        dayRecordItemDao.getDatesByItemId(itemId)

    suspend fun getDatesByItemIdAndMonth(itemId: Long, monthPrefix: String): List<String> =
        dayRecordItemDao.getDatesByItemIdAndMonth(itemId, monthPrefix)

    suspend fun getIntersectionDates(itemIds: List<Long>): List<String> =
        if (itemIds.isEmpty()) emptyList()
        else dayRecordItemDao.getIntersectionDates(itemIds, itemIds.size)

    suspend fun getUnionDates(itemIds: List<Long>): List<String> =
        if (itemIds.isEmpty()) emptyList()
        else dayRecordItemDao.getUnionDates(itemIds)

    /**
     * 设置某天某事项的完成状态（仅当天允许，业务层需校验）。
     */
    suspend fun setItemCompleted(date: String, itemId: Long, completed: Boolean) {
        if (completed) {
            dayRecordItemDao.insert(DayRecordItem(date = date, itemId = itemId))
        } else {
            dayRecordItemDao.delete(date, itemId)
        }
    }

    /**
     * 获取所有有记录的日期集合（用于日历显示空缺提醒）
     */
    suspend fun getAllRecordedDates(): List<String> =
        dayRecordItemDao.getAllRecordedDates()

    /**
     * 响应式：每个事项的累计完成天数（任何打卡变更自动推送）
     */
    fun observeItemCounts(): Flow<List<ItemCount>> =
        dayRecordItemDao.observeItemCounts()
}
