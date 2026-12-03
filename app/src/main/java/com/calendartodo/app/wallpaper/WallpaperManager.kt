package com.calendartodo.app.wallpaper

import android.content.Context
import com.calendartodo.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/**
 * 壁纸缓存管理器
 *
 * 策略：
 * - 每天一张壁纸，下载到 cacheDir/wallpapers/yyyy-MM-dd.jpg
 * - 保留最近 7 天的壁纸缓存，超过 7 天自动删除
 * - 无网时：用最近一张缓存；缓存全无则用内置默认图（App 内 res 中）
 */
class WallpaperManager(private val context: Context) {

    private val cacheDir: File = File(context.cacheDir, "wallpapers").apply { if (!exists()) mkdirs() }

    /** 缓存保留天数 */
    private val keepDays = 7

    /** 某天的壁纸缓存文件 */
    fun cachedFile(date: LocalDate): File =
        File(cacheDir, "${DateUtils.format(date)}.jpg")

    /** 某天的壁纸缓存文件是否存在 */
    fun isCached(date: LocalDate): Boolean = cachedFile(date).exists()

    /**
     * 获取某天的壁纸文件：优先缓存，缓存不存在返回 null。
     */
    fun getCachedFile(date: LocalDate): File? {
        val f = cachedFile(date)
        return if (f.exists()) f else null
    }

    /**
     * 下载并保存壁纸到缓存。
     * @return 保存成功返回缓存文件，失败返回 null
     */
    suspend fun downloadAndCache(url: String, date: LocalDate): File? = withContext(Dispatchers.IO) {
        return@withContext try {
            android.util.Log.i("WallpaperMgr", "下载壁纸: $url")
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val req = okhttp3.Request.Builder().url(url).build()
            val resp = client.newCall(req).execute()
            android.util.Log.i("WallpaperMgr", "下载响应码: ${resp.code}")
            if (!resp.isSuccessful) {
                android.util.Log.w("WallpaperMgr", "下载失败: ${resp.code}")
                return@withContext null
            }
            val bytes = resp.body?.bytes()
            android.util.Log.i("WallpaperMgr", "下载字节数: ${bytes?.size}")
            if (bytes == null || bytes.isEmpty()) {
                android.util.Log.w("WallpaperMgr", "下载数据为空")
                return@withContext null
            }
            val file = cachedFile(date)
            file.outputStream().use { it.write(bytes) }
            android.util.Log.i("WallpaperMgr", "保存成功: ${file.absolutePath} (${file.length()}B)")
            cleanExpired()
            file
        } catch (e: Exception) {
            android.util.Log.e("WallpaperMgr", "下载异常: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    /**
     * 清理过期缓存：删除超过 keepDays 天的壁纸文件。
     * 【关键逻辑】必须实现，防止缓存无限增长。
     */
    fun cleanExpired() {
        val today = DateUtils.today()
        val cutoff = today.minusDays(keepDays.toLong())
        cacheDir.listFiles()?.forEach { file ->
            // 文件名格式 yyyy-MM-dd.jpg
            val name = file.name.removeSuffix(".jpg")
            try {
                val fileDate = DateUtils.parse(name)
                if (fileDate.isBefore(cutoff)) {
                    file.delete()
                }
            } catch (_: Exception) {
                // 非日期文件，跳过
            }
        }
    }

    /**
     * 获取最近一张可用的缓存壁纸（无网时用）。
     * 返回最近日期的缓存文件，若无任何缓存返回 null（用内置默认图）。
     */
    fun getLatestCachedFile(): File? {
        return cacheDir.listFiles()
            ?.filter { it.name.endsWith(".jpg") }
            ?.sortedByDescending { it.name }
            ?.firstOrNull()
    }

    /** 获取缓存目录大小（字节） */
    fun cacheSizeBytes(): Long {
        return cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }
}
