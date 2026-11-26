package com.calendartodo.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 每日完成记录条目（关联表）
 * 一天一条记录 (DayRecord) 下挂多个完成事项条目 (DayRecordItem)。
 * 这样可以高效精确地查询某个事项在哪些天完成，以及多个事项的交集。
 *
 * @param id 主键
 * @param date 完成日期 yyyy-MM-dd（外键关联 DayRecord.date）
 * @param itemId 完成的事项 ID（外键关联 Item.id）
 */
@Entity(
    tableName = "day_record_items",
    foreignKeys = [
        ForeignKey(
            entity = DayRecord::class,
            parentColumns = ["date"],
            childColumns = ["date"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Item::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("date"),
        Index("itemId"),
        // date + itemId 唯一，防止重复
        Index(value = ["date", "itemId"], unique = true)
    ]
)
data class DayRecordItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val itemId: Long
)
