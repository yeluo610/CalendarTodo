package com.calendartodo.app.ui.navigation

/**
 * 导航路由定义
 */
sealed class Destinations(val route: String) {
    /** 首页：每日打卡。date 为可选参数（来自日历点击跳转） */
    data object Daily : Destinations("daily?date={date}") {
        const val ROUTE = "daily?date={date}"
        fun create(date: String? = null): String =
            if (date != null) "daily?date=$date" else "daily"
    }

    /** 日历页 */
    data object Calendar : Destinations("calendar")

    /** 事项集合页 */
    data object Items : Destinations("items")

    /** 事项统计页（列表） */
    data object Stats : Destinations("stats")

    /** 单事项统计详情页 */
    data class ItemStats(val itemId: Long) : Destinations("stats/item/$itemId") {
        companion object {
            const val ROUTE = "stats/item/{itemId}"
            fun create(itemId: Long) = "stats/item/$itemId"
            fun parse(itemId: Long) = "stats/item/$itemId"
        }
    }

    /** 多事项交集分析页（选中事项 id 列表用逗号分隔） */
    data object Intersection : Destinations("stats/intersection/{itemIds}") {
        const val ROUTE = "stats/intersection/{itemIds}"
        fun create(itemIds: List<Long>) = "stats/intersection/${itemIds.joinToString(",")}"
    }

    /** 设置页 */
    data object Settings : Destinations("settings")
}
