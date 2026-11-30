package com.calendartodo.app.util

import java.time.LocalDate

/**
 * 农历工具（简化版，覆盖 1900-2100 年常用范围）
 * 包含农历日期、节气、传统节日。
 *
 * 实现基于天文计算表，适用于日常使用。
 */
object LunarUtils {

    // 农历信息表 1900-2100
    // 每个元素：高 4 位为闰月月份(0=无闰月)，低 12 位为每月大小(1=30天,0=29天)
    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900-1909
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910-1919
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920-1929
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930-1939
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940-1949
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950-1959
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960-1969
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970-1979
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980-1989
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0, // 1990-1999
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000-2009
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010-2019
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020-2029
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030-2039
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040-2049
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0, // 2050-2059
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060-2069
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070-2079
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080-2089
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090-2099
        0x0d520                                                                              // 2100
    )

    private val lunarMonths = arrayOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )
    private val lunarDays = arrayOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )
    private val solarTerms = arrayOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分",
        "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分",
        "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"
    )

    /** 传入农历年获取这一年的总天数 */
    private fun yearDays(year: Int): Int {
        var sum = 348
        var i = 0x8000
        var info = LUNAR_INFO[year - 1900]
        repeat(12) {
            sum += if (info.and(i) != 0) 1 else 0
            i = i shr 1
        }
        return sum + leapDays(year)
    }

    /** 闰月天数 */
    private fun leapDays(year: Int): Int =
        if (leapMonth(year) == 0) 0 else if (LUNAR_INFO[year - 1900].and(0x10000) != 0) 30 else 29

    /** 闰月月份 */
    private fun leapMonth(year: Int): Int = LUNAR_INFO[year - 1900].and(0xf000).shr(12)

    /** 某月天数 */
    private fun monthDays(year: Int, month: Int): Int =
        if (LUNAR_INFO[year - 1900].and(0x10000.shr(month)) != 0) 30 else 29

    /**
     * 公历日期转农历显示字符串，如 "冬月廿六" 或 "腊月初一"。
     * 同时附带节日/节气信息（在 [extra] 中返回，可为 null）。
     *
     * @return Pair(农历字符串, 节日/节气或 null)
     */
    fun solarToLunar(date: LocalDate): Pair<String, String?> {
        // 基于 1900-01-31 (农历正月初一) 计算
        val baseDate = LocalDate.of(1900, 1, 31)
        var offset: Int = (date.toEpochDay() - baseDate.toEpochDay()).toInt()

        var temp = 0
        var lunarYear = 1900
        while (lunarYear < 2101 && offset > 0) {
            temp = yearDays(lunarYear)
            offset -= temp
            lunarYear++
        }
        if (offset < 0) {
            offset += temp
            lunarYear--
        }

        var leap = leapMonth(lunarYear)
        var isLeap = false
        var lunarMonth = 1
        while (lunarMonth < 13 && offset > 0) {
            if (leap > 0 && lunarMonth == leap + 1 && !isLeap) {
                lunarMonth--
                isLeap = true
                temp = leapDays(lunarYear)
            } else {
                temp = monthDays(lunarYear, lunarMonth)
            }
            if (isLeap && lunarMonth == leap + 1) isLeap = false
            offset -= temp
            lunarMonth++
        }
        if (offset == 0 && leap > 0 && lunarMonth == leap + 1) {
            if (isLeap) isLeap = false else { isLeap = true; lunarMonth-- }
        }
        if (offset < 0) { offset += temp; lunarMonth-- }

        val lunarDay = offset + 1
        val monthStr = (if (isLeap) "闰" else "") + lunarMonths[lunarMonth - 1]
        val dayStr = lunarDays[lunarDay - 1]
        val lunarStr = "$monthStr$dayStr"

        // 节日判断
        val festival = getFestival(date, lunarMonth, lunarDay, isLeap)
        val term = getSolarTerm(date)
        val extra = festival ?: term
        return Pair(lunarStr, extra)
    }

    /** 节日（公历 + 农历） */
    private fun getFestival(solar: LocalDate, lunarMonth: Int, lunarDay: Int, isLeap: Boolean): String? {
        // 公历节日
        val solarFest = when {
            solar.monthValue == 1 && solar.dayOfMonth == 1 -> "元旦"
            solar.monthValue == 2 && solar.dayOfMonth == 14 -> "情人节"
            solar.monthValue == 3 && solar.dayOfMonth == 8 -> "妇女节"
            solar.monthValue == 3 && solar.dayOfMonth == 12 -> "植树节"
            solar.monthValue == 5 && solar.dayOfMonth == 1 -> "劳动节"
            solar.monthValue == 5 && solar.dayOfMonth == 4 -> "青年节"
            solar.monthValue == 6 && solar.dayOfMonth == 1 -> "儿童节"
            solar.monthValue == 7 && solar.dayOfMonth == 1 -> "建党节"
            solar.monthValue == 8 && solar.dayOfMonth == 1 -> "建军节"
            solar.monthValue == 9 && solar.dayOfMonth == 10 -> "教师节"
            solar.monthValue == 10 && solar.dayOfMonth == 1 -> "国庆节"
            solar.monthValue == 12 && solar.dayOfMonth == 25 -> "圣诞节"
            else -> null
        }
        if (solarFest != null) return solarFest
        if (isLeap) return null
        // 农历节日
        return when {
            lunarMonth == 1 && lunarDay == 1 -> "春节"
            lunarMonth == 1 && lunarDay == 15 -> "元宵节"
            lunarMonth == 5 && lunarDay == 5 -> "端午节"
            lunarMonth == 7 && lunarDay == 7 -> "七夕节"
            lunarMonth == 8 && lunarDay == 15 -> "中秋节"
            lunarMonth == 9 && lunarDay == 9 -> "重阳节"
            lunarMonth == 12 && lunarDay == 8 -> "腊八节"
            else -> null
        }
    }

    /**
     * 简化节气计算：每个节气在该月中的近似日期（基于地球公转近似公式）。
     * 21 世纪与 20 世纪略有偏差，这里用近似值，足够日常参考。
     */
    private val solarTermBaseDay = intArrayOf(
        6, 20, 4, 19, 6, 21, 5, 20, 6, 21, 6, 22,
        7, 23, 8, 23, 8, 23, 8, 23, 7, 22, 7, 22
    )

    private fun getSolarTerm(date: LocalDate): String? {
        val idx = (date.monthValue - 1) * 2
        val base = solarTermBaseDay[idx]
        val base2 = solarTermBaseDay[idx + 1]
        return when (date.dayOfMonth) {
            base -> solarTerms[idx]
            base2 -> solarTerms[idx + 1]
            else -> null
        }
    }
}
