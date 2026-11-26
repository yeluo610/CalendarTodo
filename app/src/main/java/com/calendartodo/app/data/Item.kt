package com.calendartodo.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 待办事项实体
 * @param id 主键
 * @param name 事项名称
 * @param icon 图标标识（Material Icon 名称）
 * @param color 颜色值（ARGB Int）
 * @param isDefaultDaily 是否每日默认显示（true 则会自动出现在每天首页默认勾选列表）
 * @param createdAt 创建时间戳
 * @param sortOrder 排序顺序
 */
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "default",
    val color: Int = 0xFF6200EE.toInt(),
    val isDefaultDaily: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)
