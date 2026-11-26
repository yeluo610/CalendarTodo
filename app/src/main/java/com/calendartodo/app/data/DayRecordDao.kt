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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DayRecord)

    @Query("DELETE FROM day_records WHERE date = :date")
    suspend fun deleteByDate(date: String)
}
