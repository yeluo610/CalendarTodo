package com.calendartodo.app.wallpaper

import android.app.Application
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * 全局壁纸状态持有者（单例）。
 *
 * AppNavHost 顶层订阅 [path]，统一渲染壁纸背景到整个屏幕（含底部导航栏）。
 * 各页面不再各自渲染壁纸，避免重复绘制与状态不一致。
 */
object WallpaperHolder {
    private const val TAG = "WallpaperHolder"

    private val _path = MutableStateFlow<String?>(null)
    val path: StateFlow<String?> = _path.asStateFlow()

    private var manager: WallpaperManager? = null
    private val service = WallpaperService()

    /** 当前已加载的日期（避免重复加载同一天） */
    private var loadedDate: LocalDate? = null

    fun init(app: Application) {
        if (manager == null) manager = WallpaperManager(app)
    }

    /**
     * 加载指定日期壁纸并更新全局状态。
     * 优先用缓存，无缓存则下载必应当日壁纸，失败用最近缓存。
     */
    suspend fun load(date: LocalDate) {
        val mgr = manager ?: run {
            Log.w(TAG, "WallpaperManager 未初始化")
            return
        }
        if (loadedDate == date && _path.value != null) {
            Log.i(TAG, "同日已加载，跳过: $date")
            return
        }
        val dateStr = date.toString()
        try {
            val cached = mgr.getCachedFile(date)
            if (cached != null && cached.exists() && cached.length() > 0) {
                Log.i(TAG, "命中缓存: ${cached.absolutePath}")
                _path.value = cached.absolutePath
                loadedDate = date
                return
            }
            Log.i(TAG, "开始下载: $dateStr")
            val wp = service.fetchBingDailyWallpaper(dateStr)
            if (wp != null) {
                val file = mgr.downloadAndCache(wp.url, date)
                if (file != null && file.exists() && file.length() > 0) {
                    Log.i(TAG, "下载成功: ${file.absolutePath}")
                    _path.value = file.absolutePath
                    loadedDate = date
                    return
                }
            }
            // 失败：用最近缓存
            val latest = mgr.getLatestCachedFile()
            if (latest != null && latest.exists() && latest.length() > 0) {
                Log.i(TAG, "用最近缓存: ${latest.absolutePath}")
                _path.value = latest.absolutePath
            } else {
                Log.w(TAG, "无任何缓存可用")
            }
        } catch (e: Exception) {
            Log.e(TAG, "加载异常: ${e.message}")
        }
    }

    /** 手动换图（Unsplash 优先，无 key 则用必应） */
    suspend fun changeWallpaper(date: LocalDate) {
        val mgr = manager ?: return
        val dateStr = date.toString()
        val wp = service.fetchUnsplashWallpaper("nature", dateStr)
            ?: service.fetchBingDailyWallpaper(dateStr)
        if (wp != null) {
            val file = mgr.downloadAndCache(wp.url, date)
            if (file != null && file.exists() && file.length() > 0) {
                _path.value = file.absolutePath
                loadedDate = date
            }
        }
    }
}
