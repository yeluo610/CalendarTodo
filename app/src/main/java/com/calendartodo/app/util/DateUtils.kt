package com.calendartodo.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * 日期工具类
 */
object DateUtils {

    private val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    /** LocalDate -> "yyyy-MM-dd" */
    fun format(date: LocalDate): String = date.format(formatter)

    /** "yyyy-MM-dd" -> LocalDate */
    fun parse(text: String): LocalDate = LocalDate.parse(text, formatter)

    /** 今天 */
    fun today(): LocalDate = LocalDate.now()

    /** 今天格式化字符串 */
    fun todayStr(): String = format(today())

    /** 判断是否是今天 */
    fun isToday(date: LocalDate): Boolean = date == today()

    /** 判断是否是历史日期（今天之前） */
    fun isPast(date: LocalDate): Boolean = date.isBefore(today())

    /** 判断是否是未来日期（今天之后） */
    fun isFuture(date: LocalDate): Boolean = date.isAfter(today())

    /** 是否可编辑（仅今天可编辑） */
    fun isEditable(date: LocalDate): Boolean = isToday(date)

    /** 月份前缀，用于数据库 LIKE 查询，如 "2026-11-" */
    fun monthPrefix(year: Int, month: Int): String =
        String.format("%04d-%02d-", year, month)

    /** 获取某月所有天 */
    fun daysOfMonth(year: Int, month: Int): List<LocalDate> {
        val ym = YearMonth.of(year, month)
        val start = ym.atDay(1)
        val end = ym.atEndOfMonth()
        val result = mutableListOf<LocalDate>()
        var d = start
        while (!d.isAfter(end)) {
            result.add(d)
            d = d.plusDays(1)
        }
        return result
    }

    /** 获取某月日历网格所需的所有日期（含上月末尾与下月开头，补齐成 6 行 42 格） */
    fun calendarGridDays(year: Int, month: Int): List<LocalDate> {
        val firstDayOfMonth = LocalDate.of(year, month, 1)
        // 周一作为一周第一天
        val gridStart = firstDayOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val result = mutableListOf<LocalDate>()
        var d = gridStart
        repeat(42) {
            result.add(d)
            d = d.plusDays(1)
        }
        return result
    }

    /** 中文星期几 */
    fun weekdayCn(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }

    /** 格式化为显示用："2026年11月26日 周四" */
    fun displayFull(date: LocalDate): String {
        return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 ${weekdayCn(date)}"
    }

    /** 格式化为显示用："2026年11月" */
    fun displayMonth(year: Int, month: Int): String = "${year}年${month}月"
}
