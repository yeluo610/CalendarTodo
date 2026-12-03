package com.calendartodo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 用持久化数据库（非 inMemory）测试，更接近实际环境
 * 验证多事项打卡后，每个事项都能查到正确天数
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class PersistentDbStatsTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: AppRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // 用持久化数据库（非 inMemory）
        db = Room.databaseBuilder(context, AppDatabase::class.java, "test_calendartodo.db")
            .allowMainThreadQueries()
            .fallbackToDestructiveMigration()
            .build()
        repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
    }

    @After
    fun teardown() {
        db.clearAllTables()
        db.close()
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("test_calendartodo.db")
    }

    @Test
    fun testMultipleItemsPersistentDb() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0xFFC8703C.toInt(), sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0xFF6B7F5C.toInt(), sortOrder = 2))
        val item3Id = repo.insertItem(Item(name = "阅读", color = 0xFF8C4A4A.toInt(), sortOrder = 3))

        // 验证 id 不同
        assert(item1Id != item2Id) { "item1 和 item2 id 相同: $item1Id" }
        assert(item2Id != item3Id) { "item2 和 item3 id 相同: $item2Id" }
        assert(item1Id != item3Id) { "item1 和 item3 id 相同: $item1Id" }

        val date = "2026-12-03"
        repo.upsertDayRecord(DayRecord(date = date))
        repo.setItemCompleted(date, item1Id, true)
        repo.setItemCompleted(date, item2Id, true)
        repo.setItemCompleted(date, item3Id, true)

        // 验证：每个事项都应查到 1 天
        val c1 = repo.getDatesByItemId(item1Id).size
        val c2 = repo.getDatesByItemId(item2Id).size
        val c3 = repo.getDatesByItemId(item3Id).size

        assertEquals("事项1($item1Id)应1天（复现bug）", 1, c1)
        assertEquals("事项2($item2Id)应1天（复现bug）", 1, c2)
        assertEquals("事项3($item3Id)应1天", 1, c3)

        // 模拟 StatsViewModel.refreshCounts
        val allItems = repo.getAllItems()
        assertEquals("应有3个事项", 3, allItems.size)
        val map = mutableMapOf<Long, Int>()
        for (item in allItems) {
            map[item.id] = repo.getDatesByItemId(item.id).size
        }
        assertEquals(1, map[item1Id])
        assertEquals(1, map[item2Id])
        assertEquals(1, map[item3Id])
    }

    /**
     * 模拟多次提交场景：先提交1天，再提交1天（不同日期）
     */
    @Test
    fun testMultiDaySubmit() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))

        // 第一天提交
        repo.upsertDayRecord(DayRecord(date = "2026-12-01"))
        repo.setItemCompleted("2026-12-01", item1Id, true)
        repo.setItemCompleted("2026-12-01", item2Id, true)

        // 第二天提交
        repo.upsertDayRecord(DayRecord(date = "2026-12-02"))
        repo.setItemCompleted("2026-12-02", item1Id, true)
        repo.setItemCompleted("2026-12-02", item2Id, true)

        assertEquals("item1应2天", 2, repo.getDatesByItemId(item1Id).size)
        assertEquals("item2应2天", 2, repo.getDatesByItemId(item2Id).size)
    }

    /**
     * 模拟示例数据加载后统计
     */
    @Test
    fun testSampleDataStats() = runBlocking {
        val items = listOf(
            Item(name = "早起", color = 0xFFC8703C.toInt(), isDefaultDaily = true, sortOrder = 1),
            Item(name = "运动", color = 0xFF6B7F5C.toInt(), isDefaultDaily = true, sortOrder = 2),
            Item(name = "阅读", color = 0xFF8C4A4A.toInt(), isDefaultDaily = true, sortOrder = 3)
        )
        val ids = items.map { repo.insertItem(it) }

        // 3天都打卡
        for (d in listOf("2026-12-01", "2026-12-02", "2026-12-03")) {
            repo.upsertDayRecord(DayRecord(date = d))
            for (id in ids) repo.setItemCompleted(d, id, true)
        }

        // 统计
        val allItems = repo.getAllItems()
        val map = mutableMapOf<Long, Int>()
        for (item in allItems) {
            map[item.id] = repo.getDatesByItemId(item.id).size
        }
        for (id in ids) {
            assertEquals("事项$id 应3天", 3, map[id])
        }
    }
}
