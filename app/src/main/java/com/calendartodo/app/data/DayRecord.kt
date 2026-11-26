package com.calendartodo.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 每日记录实体
 * 一天一条记录，记录当天的元信息（如壁纸）。
 * 实际完成的事项列表存在 day_record_items 关联表中。
 *
 * 业务规则：只允许编辑当天记录，历史日期只读（业务层校验，防止用户篡改）。
 *
 * @param date 日期，格式 yyyy-MM-dd（主键）
 * @param wallpaperUrl 当天使用的壁纸 URL（可选）
 * @param updatedAt 最后更新时间戳
 */
@Entity(tableName = "day_records")
data class DayRecord(
    @PrimaryKey val date: String,
    val wallpaperUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
