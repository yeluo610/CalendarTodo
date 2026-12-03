package com.calendartodo.app.ui.items

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.calendartodo.app.data.AppDatabase
import com.calendartodo.app.data.AppRepository
import com.calendartodo.app.data.DayRecord
import com.calendartodo.app.data.Item
import com.calendartodo.app.util.DateUtils

/**
 * ItemsViewModel 测试（runBlocking 等待异步）
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class ItemsViewModelTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: AppRepository
    private lateinit var app: Application

    @Before
    fun setup() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        db.close()
    }

    private suspend fun awaitAsync() { delay(300) }

    @Test
    fun testAddItemDuplicateName() = runBlocking {
        val vm = ItemsViewModel(app, repo)
        awaitAsync()

        var result = false
        vm.addItem("早起", 0, true) { ok, _ -> result = ok }
        awaitAsync()
        assertTrue("第一次应成功", result)

        var result2 = true
        vm.addItem("早起", 0, true) { ok, _ -> result2 = ok }
        awaitAsync()
        assertTrue("重名应失败", !result2)
        assertEquals("应只有1个", 1, vm.items.value.size)
    }

    @Test
    fun testCompletedCount() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))

        val today = DateUtils.today()
        for (i in 0 until 3) {
            val d = today.minusDays(i.toLong()).toString()
            repo.upsertDayRecord(DayRecord(date = d))
            repo.setItemCompleted(d, item1Id, true)
        }
        repo.setItemCompleted(today.toString(), item2Id, true)

        val vm = ItemsViewModel(app, repo)
        awaitAsync()
        vm.refreshCounts()
        awaitAsync()

        assertEquals("item1 应3天", 3, vm.completedCount(item1Id))
        assertEquals("item2 应1天", 1, vm.completedCount(item2Id))
    }

    @Test
    fun testRefreshCountsUpdates() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val vm = ItemsViewModel(app, repo)
        awaitAsync()
        vm.refreshCounts()
        awaitAsync()
        assertEquals("初始应0天", 0, vm.completedCount(item1Id))

        val today = DateUtils.todayStr()
        repo.upsertDayRecord(DayRecord(date = today))
        repo.setItemCompleted(today, item1Id, true)
        vm.refreshCounts()
        awaitAsync()
        assertEquals("打卡后应1天", 1, vm.completedCount(item1Id))
    }

    @Test
    fun testAddMultipleItemsSortOrder() = runBlocking {
        val vm = ItemsViewModel(app, repo)
        awaitAsync()

        vm.addItem("事项1", 0, true) { _, _ -> }
        awaitAsync()
        vm.addItem("事项2", 0, true) { _, _ -> }
        awaitAsync()
        vm.addItem("事项3", 0, true) { _, _ -> }
        awaitAsync()

        assertEquals(3, vm.items.value.size)
        assertEquals(1, vm.items.value[0].sortOrder)
        assertEquals(2, vm.items.value[1].sortOrder)
        assertEquals(3, vm.items.value[2].sortOrder)
    }
}
