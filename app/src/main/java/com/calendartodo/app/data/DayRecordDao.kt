package com.calendartodo.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 每日记录 DAO
 */
@Dao
interface DayRecordDao {

    @Query("SELECT * FROM day_records ORDER BY date DESC")
    fun observeAll(): Flow<List<DayRecord>>

    @Query("SELECT * FROM day_records WHERE date = :date")
    fun observeByDate(date: String): Flow<DayRecord?>

    @Query("SELECT * FROM day_records WHERE date = :date")
    suspend fun getByDate(date: String): DayRecord?

    @Query("SELECT * FROM day_records")
    suspend fun getAll(): List<DayRecord>

    /**
     * 插入每日记录：仅确保父行存在。
     * 注意：必须用 IGNORE 而非 REPLACE。
     * 因为 day_record_items 对 day_records.date 有 ON DELETE CASCADE 外键，
     * 若用 REPLACE，已存在的行会先被删除 → 触发 CASCADE 删除该日所有完成记录 → 数据丢失！
     * IGNORE 仅在不存在时插入，已存在则不动，避免级联删除。
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: DayRecord)

    /** 更新已存在记录的 updatedAt 时间戳（不触发 cascade） */
    @Query("UPDATE day_records SET updatedAt = :updatedAt WHERE date = :date")
    suspend fun touchUpdatedAt(date: String, updatedAt: Long)

    @Query("DELETE FROM day_records WHERE date = :date")
    suspend fun deleteByDate(date: String)
}
