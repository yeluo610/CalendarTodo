package com.calendartodo.app.data

import android.content.Context
import android.app.Application
import androidx.room.Room
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 模拟 DailyViewModel 完提交流程的集成测试
 *
 * 复现步骤：
 * 1. 添加多个事项
 * 2. 模拟编辑模式勾选多个
 * 3. 提交（toAdd = after - before）
 * 4. 验证统计页 getDatesByItemId 每个事项都返回1天
 *
 * 重点验证：before（completedItemIds）为空时，toAdd 应包含全部勾选项
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class SubmitTodayFlowTest {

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

    /**
     * 场景：首次提交，before 为空，勾选 3 个事项
     * toAdd = {1,2,3} - {} = {1,2,3}
     */
    @Test
    fun testFirstSubmitAllSelected() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))
        val item3Id = repo.insertItem(Item(name = "阅读", color = 0, sortOrder = 3))

        val date = "2026-12-03"
        // 模拟 submitToday
        val before: Set<Long> = emptySet()  // 首次提交，无已完成
        val after: Set<Long> = setOf(item1Id, item2Id, item3Id)  // 勾选3个
        val toAdd = after - before
        val toRemove = before - after

        assertEquals("toAdd 应有3个", 3, toAdd.size)
        assertEquals("toRemove 应为空", 0, toRemove.size)

        repo.upsertDayRecord(DayRecord(date = date))
        for (id in toAdd) repo.setItemCompleted(date, id, true)

        // 验证统计
        assertEquals(1, repo.getDatesByItemId(item1Id).size)
        assertEquals(1, repo.getDatesByItemId(item2Id).size)
        assertEquals(1, repo.getDatesByItemId(item3Id).size)
    }

    /**
     * 场景：第二次提交，取消其中1个，新增1个
     * before={1,2,3}, after={1,2,4}, toAdd={4}, toRemove={3}
     */
    @Test
    fun testSecondSubmitPartialChange() = runBlocking {
        val ids = listOf(
            repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1)),
            repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2)),
            repo.insertItem(Item(name = "阅读", color = 0, sortOrder = 3)),
            repo.insertItem(Item(name = "冥想", color = 0, sortOrder = 4))
        )
        val date = "2026-12-03"

        // 首次提交：勾选前3个
        repo.upsertDayRecord(DayRecord(date = date))
        for (id in ids.take(3)) repo.setItemCompleted(date, id, true)

        // 第二次提交：before={1,2,3}, after={1,2,4}
        val before: Set<Long> = ids.take(3).toSet()
        val after: Set<Long> = setOf(ids[0], ids[1], ids[3])
        val toAdd = after - before
        val toRemove = before - after

        assertEquals("toAdd 应有1个(4)", 1, toAdd.size)
        assertTrue("toAdd 含4", toAdd.contains(ids[3]))
        assertEquals("toRemove 应有1个(3)", 1, toRemove.size)
        assertTrue("toRemove 含3", toRemove.contains(ids[2]))

        for (id in toAdd) repo.setItemCompleted(date, id, true)
        for (id in toRemove) repo.setItemCompleted(date, id, false)

        // 验证：事项3 已删除，事项4 新增
        assertEquals("事项3应0天", 0, repo.getDatesByItemId(ids[2]).size)
        assertEquals("事项4应1天", 1, repo.getDatesByItemId(ids[3]).size)
        assertEquals("事项1应1天", 1, repo.getDatesByItemId(ids[0]).size)
    }
}
