package com.calendartodo.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 每日完成条目 DAO
 * 用于高效精确查询：某事项在哪些天完成、多事项交集。
 */
@Dao
interface DayRecordItemDao {

    @Query("SELECT * FROM day_record_items WHERE date = :date")
    fun observeByDate(date: String): Flow<List<DayRecordItem>>

    @Query("SELECT * FROM day_record_items WHERE date = :date")
    suspend fun getByDate(date: String): List<DayRecordItem>

    @Query("SELECT * FROM day_record_items WHERE itemId = :itemId")
    suspend fun getByItemId(itemId: Long): List<DayRecordItem>

    @Query("SELECT DISTINCT date FROM day_record_items WHERE itemId = :itemId ORDER BY date DESC")
    suspend fun getDatesByItemId(itemId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: DayRecordItem): Long

    @Query("DELETE FROM day_record_items WHERE date = :date AND itemId = :itemId")
    suspend fun delete(date: String, itemId: Long)

    @Query("DELETE FROM day_record_items WHERE date = :date")
    suspend fun deleteByDate(date: String)

    /**
     * 查询同时完成给定多个事项的日期（交集）
     * 返回同时包含所有给定 itemId 的 date 列表。
     */
    @Query(
        """
        SELECT date FROM day_record_items
        WHERE itemId IN (:itemIds)
        GROUP BY date
        HAVING COUNT(DISTINCT itemId) = :count
        ORDER BY date DESC
        """
    )
    suspend fun getIntersectionDates(itemIds: List<Long>, count: Int): List<String>

    /**
     * 查询完成给定多个事项中至少一个的日期（并集）
     */
    @Query(
        """
        SELECT DISTINCT date FROM day_record_items
        WHERE itemId IN (:itemIds)
        ORDER BY date DESC
        """
    )
    suspend fun getUnionDates(itemIds: List<Long>): List<String>

    /**
     * 查询某事项在某年某月完成的日期（用于月度柱状图）
     */
    @Query(
        """
        SELECT DISTINCT date FROM day_record_items
        WHERE itemId = :itemId AND date LIKE :monthPrefix
        ORDER BY date ASC
        """
    )
    suspend fun getDatesByItemIdAndMonth(itemId: Long, monthPrefix: String): List<String>

    /**
     * 获取所有有完成记录的日期（用于日历空缺提醒）
     */
    @Query("SELECT DISTINCT date FROM day_record_items ORDER BY date ASC")
    suspend fun getAllRecordedDates(): List<String>

    /**
     * 响应式：每个事项的累计完成天数。
     * 任何打卡记录变更都会自动推送最新计数，无需手动 refresh。
     * 返回 (itemId, cnt) 投影列表。
     */
    @Query("SELECT itemId, COUNT(DISTINCT date) AS cnt FROM day_record_items GROUP BY itemId")
    fun observeItemCounts(): Flow<List<ItemCount>>
}

/**
 * 事项完成计数投影（itemId -> 完成天数）
 */
data class ItemCount(val itemId: Long, val cnt: Int)
