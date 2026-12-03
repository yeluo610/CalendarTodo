package com.calendartodo.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * App 数据库
 *
 * 表结构：
 * - items: 待办事项集合
 * - day_records: 每日记录（一天一条，存壁纸等信息）
 * - day_record_items: 每日完成的事项条目（关联表，用于精确查询某事项完成的天数、多事项交集）
 */
@Database(
    entities = [Item::class, DayRecord::class, DayRecordItem::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun dayRecordItemDao(): DayRecordItemDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calendartodo.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
