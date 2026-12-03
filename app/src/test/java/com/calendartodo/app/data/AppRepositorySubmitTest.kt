package com.calendartodo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AppRepository 集成测试
 *
 * 模拟 DailyViewModel.submitToday 的完整流程：
 * 1. upsertDayRecord
 * 2. 循环 setItemCompleted(date, id, true)
 * 3. 验证 getDatesByItemId 每个事项都返回正确天数
 *
 * 用于复现「统计页只有最后一条有数据」的 bug。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class AppRepositorySubmitTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: AppRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
    }

    @After
    fun teardown() { db.close() }

    /** 模拟 submitToday：同一天勾选 3 个事项提交 */
    @Test
    fun testSubmitTodayMultipleItems() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))
        val item3Id = repo.insertItem(Item(name = "阅读", color = 0, sortOrder = 3))

        val date = "2026-12-03"
        // 模拟 submitToday
        repo.upsertDayRecord(DayRecord(date = date))
        for (id in listOf(item1Id, item2Id, item3Id)) {
            repo.setItemCompleted(date, id, true)
        }

        // 验证：每个事项都应有 1 天
        val c1 = repo.getDatesByItemId(item1Id).size
        val c2 = repo.getDatesByItemId(item2Id).size
        val c3 = repo.getDatesByItemId(item3Id).size

        assertEquals("事项1应有1天（bug复现）", 1, c1)
        assertEquals("事项2应有1天（bug复现）", 1, c2)
        assertEquals("事项3应有1天", 1, c3)

        // 模拟 StatsViewModel.refreshCounts
        val allItems = repo.getAllItems()
        val map = mutableMapOf<Long, Int>()
        for (item in allItems) {
            map[item.id] = repo.getDatesByItemId(item.id).size
        }
        assertEquals("refreshCounts: 事项1=1", 1, map[item1Id])
        assertEquals("refreshCounts: 事项2=1", 1, map[item2Id])
        assertEquals("refreshCounts: 事项3=1", 1, map[item3Id])
    }

    /** 模拟多次提交（分批勾选），验证累计 */
    @Test
    fun testMultipleSubmits() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))

        // 第一天：勾选两个
        repo.upsertDayRecord(DayRecord(date = "2026-12-01"))
        repo.setItemCompleted("2026-12-01", item1Id, true)
        repo.setItemCompleted("2026-12-01", item2Id, true)

        // 第二天：只勾选 item1
        repo.upsertDayRecord(DayRecord(date = "2026-12-02"))
        repo.setItemCompleted("2026-12-02", item1Id, true)

        val c1 = repo.getDatesByItemId(item1Id).size
        val c2 = repo.getDatesByItemId(item2Id).size
        assertEquals("item1 应有2天", 2, c1)
        assertEquals("item2 应有1天", 1, c2)
    }
}
