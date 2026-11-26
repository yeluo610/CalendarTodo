package com.calendartodo.app.wallpaper

/**
 * 壁纸数据
 */
data class Wallpaper(
    val url: String,           // 图片实际 URL
    val source: WallpaperSource, // 来源
    val date: String            // 壁纸对应日期 yyyy-MM-dd（必应每日壁纸用）
)

enum class WallpaperSource { BING, UNSPLASH, DEFAULT }
