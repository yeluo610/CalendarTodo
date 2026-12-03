package com.calendartodo.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 待办事项 DAO
 */
@Dao
interface ItemDao {

    @Query("SELECT * FROM items ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<Item>>

    @Query("SELECT * FROM items ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<Item>

    @Query("SELECT * FROM items WHERE isDefaultDaily = 1 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeDefaultDaily(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: Long): Item?

    @Query("SELECT * FROM items WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Item?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Item): Long

    @Update
    suspend fun update(item: Item)

    @Delete
    suspend fun delete(item: Item)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
