package com.calendartodo.app.ui.stats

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
 * StatsViewModel 测试（runBlocking 等待异步）。
 *
 * 验证 completedCounts 是响应式 Flow：DB 打卡变更自动推送最新计数。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class StatsViewModelTest {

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

    /** 多事项不同天数，completedCounts 正确 */
    @Test
    fun testCompletedCountsMultipleItems() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))
        val item3Id = repo.insertItem(Item(name = "阅读", color = 0, sortOrder = 3))

        val today = DateUtils.today()
        val days = (0..2).map { today.minusDays(it.toLong()) }
        for (d in days) {
            val ds = d.toString()
            repo.upsertDayRecord(DayRecord(date = ds))
            repo.setItemCompleted(ds, item1Id, true)
            if (d != days[2]) repo.setItemCompleted(ds, item2Id, true)
            if (d == days[0]) repo.setItemCompleted(ds, item3Id, true)
        }

        val vm = StatsViewModel(app, repo)
        awaitAsync()
        assertEquals("item1应3天", 3, vm.completedCounts.value[item1Id])
        assertEquals("item2应2天", 2, vm.completedCounts.value[item2Id])
        assertEquals("item3应1天", 1, vm.completedCounts.value[item3Id])
    }

    /** 响应式：打卡后 completedCounts 自动更新 */
    @Test
    fun testReactiveAfterCheckin() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val item2Id = repo.insertItem(Item(name = "运动", color = 0, sortOrder = 2))
        val vm = StatsViewModel(app, repo)
        awaitAsync()
        assertEquals(0, vm.completedCounts.value[item1Id] ?: 0)

        val today = DateUtils.todayStr()
        repo.upsertDayRecord(DayRecord(date = today))
        repo.setItemCompleted(today, item1Id, true)
        repo.setItemCompleted(today, item2Id, true)
        awaitAsync()
        assertEquals("item1应1天", 1, vm.completedCounts.value[item1Id])
        assertEquals("item2应1天", 1, vm.completedCounts.value[item2Id])
    }

    /** 响应式：取消后计数减少 */
    @Test
    fun testReactiveAfterUncheck() = runBlocking {
        val item1Id = repo.insertItem(Item(name = "早起", color = 0, sortOrder = 1))
        val vm = StatsViewModel(app, repo)
        awaitAsync()
        val today = DateUtils.todayStr()
        repo.upsertDayRecord(DayRecord(date = today))
        repo.setItemCompleted(today, item1Id, true)
        awaitAsync()
        assertEquals(1, vm.completedCounts.value[item1Id])

        repo.setItemCompleted(today, item1Id, false)
        awaitAsync()
        assertEquals("取消后应0天", 0, vm.completedCounts.value[item1Id])
    }
}
