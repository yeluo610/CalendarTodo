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
 * DayRecordItemDao 单元测试
 *
 * 覆盖场景：
 * 1. 同一天勾选多个事项 → 每个事项都应能查到该天
 * 2. 跨天打卡 → 每个事项应返回所有相关日期
 * 3. 交集查询
 * 4. 取消勾选后不再返回
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class DayRecordItemDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var itemDao: ItemDao
    private lateinit var dayRecordDao: DayRecordDao
    private lateinit var dayRecordItemDao: DayRecordItemDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        itemDao = db.itemDao()
        dayRecordDao = db.dayRecordDao()
        dayRecordItemDao = db.dayRecordItemDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    /** 场景1：同一天勾选多个事项，每个事项都应查到该天 */
    @Test
    fun testMultipleItemsSameDay() = runBlocking {
        // 插入 3 个事项
        val item1Id = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = itemDao.insert(Item(name = "运动", color = 0, sortOrder = 2))
        val item3Id = itemDao.insert(Item(name = "阅读", color = 0, sortOrder = 3))

        val date = "2026-12-03"
        // 先 upsert DayRecord（外键约束）
        dayRecordDao.upsert(DayRecord(date = date))

        // 同一天勾选 3 个事项
        dayRecordItemDao.insert(DayRecordItem(date = date, itemId = item1Id))
        dayRecordItemDao.insert(DayRecordItem(date = date, itemId = item2Id))
        dayRecordItemDao.insert(DayRecordItem(date = date, itemId = item3Id))

        // 验证：每个事项都应查到该天
        val dates1 = dayRecordItemDao.getDatesByItemId(item1Id)
        val dates2 = dayRecordItemDao.getDatesByItemId(item2Id)
        val dates3 = dayRecordItemDao.getDatesByItemId(item3Id)

        assertEquals("事项1应包含该天", 1, dates1.size)
        assertEquals("事项2应包含该天", 1, dates2.size)
        assertEquals("事项3应包含该天", 1, dates3.size)
        assertTrue("事项1日期正确", dates1.contains(date))
        assertTrue("事项2日期正确", dates2.contains(date))
        assertTrue("事项3日期正确", dates3.contains(date))

        // 验证 getByDate 返回 3 条
        val byDate = dayRecordItemDao.getByDate(date)
        assertEquals("该天应有3条完成记录", 3, byDate.size)
    }

    /** 场景2：跨天打卡，每个事项应返回所有相关日期 */
    @Test
    fun testCrossDayMultipleItems() = runBlocking {
        val item1Id = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = itemDao.insert(Item(name = "运动", color = 0, sortOrder = 2))

        // item1 完成 3 天，item2 完成 2 天
        val dates1 = listOf("2026-12-01", "2026-12-02", "2026-12-03")
        val dates2 = listOf("2026-12-02", "2026-12-03")

        for (d in (dates1 + dates2).toSet()) {
            dayRecordDao.upsert(DayRecord(date = d))
        }
        for (d in dates1) dayRecordItemDao.insert(DayRecordItem(date = d, itemId = item1Id))
        for (d in dates2) dayRecordItemDao.insert(DayRecordItem(date = d, itemId = item2Id))

        val result1 = dayRecordItemDao.getDatesByItemId(item1Id)
        val result2 = dayRecordItemDao.getDatesByItemId(item2Id)

        assertEquals("事项1应有3天", 3, result1.size)
        assertEquals("事项2应有2天", 2, result2.size)
    }

    /** 场景3：交集查询 */
    @Test
    fun testIntersection() = runBlocking {
        val item1Id = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = itemDao.insert(Item(name = "运动", color = 0, sortOrder = 2))

        // 两事项都完成的日子：2026-12-02, 2026-12-03
        val both = listOf("2026-12-02", "2026-12-03")
        // 只有 item1 完成的日子
        val only1 = listOf("2026-12-01")

        for (d in (both + only1)) dayRecordDao.upsert(DayRecord(date = d))
        for (d in both + only1) dayRecordItemDao.insert(DayRecordItem(date = d, itemId = item1Id))
        for (d in both) dayRecordItemDao.insert(DayRecordItem(date = d, itemId = item2Id))

        val intersection = dayRecordItemDao.getIntersectionDates(listOf(item1Id, item2Id), 2)
        assertEquals("交集应有2天", 2, intersection.size)
        assertTrue("含 12-02", intersection.contains("2026-12-02"))
        assertTrue("含 12-03", intersection.contains("2026-12-03"))
    }

    /** 场景4：取消勾选后不再返回 */
    @Test
    fun testDelete() = runBlocking {
        val itemId = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val date = "2026-12-03"
        dayRecordDao.upsert(DayRecord(date = date))
        dayRecordItemDao.insert(DayRecordItem(date = date, itemId = itemId))

        assertEquals(1, dayRecordItemDao.getDatesByItemId(itemId).size)

        dayRecordItemDao.delete(date, itemId)
        assertEquals("删除后应为0", 0, dayRecordItemDao.getDatesByItemId(itemId).size)
    }

    /** 场景5：重复插入同一天同一事项，不应重复（IGNORE 策略 + 唯一索引） */
    @Test
    fun testDuplicateInsert() = runBlocking {
        val itemId = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val date = "2026-12-03"
        dayRecordDao.upsert(DayRecord(date = date))

        dayRecordItemDao.insert(DayRecordItem(date = date, itemId = itemId))
        // 重复插入
        val secondId = dayRecordItemDao.insert(DayRecordItem(date = date, itemId = itemId))

        // IGNORE 策略下，重复插入返回 -1
        assertEquals("重复插入应返回-1", -1L, secondId)
        assertEquals("去重后应为1条", 1, dayRecordItemDao.getByDate(date).size)
    }

    /** 场景6：模拟 submitToday 流程（多个 toAdd），验证结果 */
    @Test
    fun testSubmitTodayFlow() = runBlocking {
        // 3 个事项
        val item1Id = itemDao.insert(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = itemDao.insert(Item(name = "运动", color = 0, sortOrder = 2))
        val item3Id = itemDao.insert(Item(name = "阅读", color = 0, sortOrder = 3))

        val date = "2026-12-03"
        // 模拟 submitToday: 先 upsertDayRecord，再循环 setItemCompleted
        // 这正是 DailyViewModel.submitToday 的逻辑
        dayRecordDao.upsert(DayRecord(date = date))
        // toAdd = [item1, item2, item3]
        for (id in listOf(item1Id, item2Id, item3Id)) {
            dayRecordItemDao.insert(DayRecordItem(date = date, itemId = id))
        }

        // 验证：每个事项都应查到该天（这是 bug 场景：之前只有最后一条有数据）
        val c1 = dayRecordItemDao.getDatesByItemId(item1Id).size
        val c2 = dayRecordItemDao.getDatesByItemId(item2Id).size
        val c3 = dayRecordItemDao.getDatesByItemId(item3Id).size

        assertEquals("事项1应有1天（bug:之前为0）", 1, c1)
        assertEquals("事项2应有1天（bug:之前为0）", 1, c2)
        assertEquals("事项3应有1天", 1, c3)
    }
}
