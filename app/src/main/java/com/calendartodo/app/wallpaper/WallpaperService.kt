package com.calendartodo.app.wallpaper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.concurrent.TimeUnit

/**
 * 壁纸获取服务
 *
 * 主源：必应每日壁纸（cn.bing.com，国内可直连，无需 API key）
 * 备源：Unsplash（需手动换图时使用，需 access key）
 *
 * 缓存策略由 WallpaperManager 管理（保留最近 7 天，超期自动删除）。
 */
class WallpaperService(
    private val unsplashAccessKey: String = "" // Unsplash key，为空则不可用
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 获取必应每日壁纸。
     * 调用接口：https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1
     * 返回壁纸图片完整 URL（https://cn.bing.com + relativeUrl）。
     *
     * @param date 用于确定哪一天的壁纸（必应 idx=0 表示今天）
     */
    suspend fun fetchBingDailyWallpaper(date: String): Wallpaper? = withContext(Dispatchers.IO) {
        return@withContext try {
            val url = "https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1&mkt=zh-CN"
            android.util.Log.i("WallpaperService", "请求必应: $url")
            val resp = client.newCall(Request.Builder().url(url).build()).execute()
            android.util.Log.i("WallpaperService", "响应码: ${resp.code}")
            if (!resp.isSuccessful) {
                android.util.Log.w("WallpaperService", "响应不成功: ${resp.code}")
                return@withContext null
            }
            val body = resp.body?.string()
            android.util.Log.i("WallpaperService", "body 长度: ${body?.length}")
            if (body.isNullOrBlank()) {
                android.util.Log.w("WallpaperService", "body 为空")
                return@withContext null
            }
            // 简易 JSON 解析
            val relUrl = extractJsonString(body, "url")
            android.util.Log.i("WallpaperService", "解析到 relUrl: $relUrl")
            if (relUrl == null) return@withContext null
            val fullUrl = "https://cn.bing.com$relUrl"
            val hdUrl = fullUrl.replace("_1366x768", "_1920x1080")
            android.util.Log.i("WallpaperService", "最终 URL: $hdUrl")
            Wallpaper(hdUrl, WallpaperSource.BING, date)
        } catch (e: Exception) {
            android.util.Log.e("WallpaperService", "异常: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    /**
     * 从 Unsplash 获取一张随机壁纸（指定分类）。
     * 需要 access key。失败返回 null。
     */
    suspend fun fetchUnsplashWallpaper(query: String = "nature", date: String): Wallpaper? = withContext(Dispatchers.IO) {
        if (unsplashAccessKey.isBlank()) return@withContext null
        return@withContext try {
            val url = "https://api.unsplash.com/photos/random?query=$query&orientation=portrait&content_filter=high"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Client-ID $unsplashAccessKey")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext null
            val body = resp.body?.string() ?: return@withContext null
            val fullRawUrl = extractJsonString(body, "full") ?: return@withContext null
            Wallpaper(fullRawUrl, WallpaperSource.UNSPLASH, date)
        } catch (e: Exception) {
            null
        }
    }

    /** 简易从 JSON 字符串中提取某个 key 的字符串值（不处理嵌套转义的复杂情况） */
    private fun extractJsonString(json: String, key: String): String? {
        val pattern = "\"$key\"\\s*:\\s*\"([^\"]+)\""
        val regex = Regex(pattern)
        val match = regex.find(json) ?: return null
        return match.groupValues.getOrNull(1)
    }

    /** XML 解析（备用，必应 XML 接口） */
    @Suppress("unused")
    private fun parseBingXml(xml: String): String? {
        return try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "url") {
                    return parser.nextText()
                }
                event = parser.next()
            }
            null
        } catch (e: Exception) {
            null
        }
    }
}
