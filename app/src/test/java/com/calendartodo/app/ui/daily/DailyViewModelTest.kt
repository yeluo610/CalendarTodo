package com.calendartodo.app.ui.daily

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
 * DailyViewModel 完整状态机测试（用 runBlocking 等待异步协程）
 *
 * 覆盖用户操作序列：
 * - 添加事项 → 编辑 → 勾选 → 提交 → 验证状态与 DB 一致
 * - 多次提交（增/删）
 * - 切换日期再回来（从 DB 重新加载）
 * - 非默认事项添加+提交
 * - 跨多天打卡
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class DailyViewModelTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: AppRepository
    private lateinit var app: Application

    @Before
    fun setup() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AppRepository(db.itemDao(), db.dayRecordDao(), db.dayRecordItemDao())
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        db.close()
    }

    /** 等待异步协程完成（viewModelScope.launch + Room IO） */
    private suspend fun awaitAsync() {
        delay(300)
    }

    /** 场景1：首次提交3个事项，每个事项都应有1天 */
    @Test
    fun testFirstSubmit3Items() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()

        val todayStr = DateUtils.todayStr()
        assertEquals("completedItemIds 应有3个", 3, vm.completedItemIds.value.size)
        ids.forEach { assertTrue("应包含 $it", vm.completedItemIds.value.contains(it)) }
        assertEquals("DB 应有3条", 3, repo.getDayRecordItems(todayStr).size)
        ids.forEach { assertEquals("事项 $it 应1天", 1, repo.getDatesByItemId(it).size) }
    }

    /** 场景2：先提交3个，再取消1个 */
    @Test
    fun testSubmitThenRemoveOne() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        vm.startEditing()
        vm.toggleEdit(ids[2])  // 取消第3个
        vm.submitToday()
        awaitAsync()

        assertEquals("应剩2个", 2, vm.completedItemIds.value.size)
        assertTrue("含1", vm.completedItemIds.value.contains(ids[0]))
        assertTrue("含2", vm.completedItemIds.value.contains(ids[1]))
        assertTrue("不含3", !vm.completedItemIds.value.contains(ids[2]))
        assertEquals("事项3应0天", 0, repo.getDatesByItemId(ids[2]).size)
    }

    /** 场景3：切换日期再回来，从 DB 重新加载 */
    @Test
    fun testSwitchDateAndBack() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()

        val yesterday = DateUtils.today().minusDays(1)
        vm.selectDate(yesterday)
        awaitAsync()
        assertEquals("昨天应0个", 0, vm.completedItemIds.value.size)

        vm.selectDate(DateUtils.today())
        awaitAsync()
        assertEquals("今天应3个", 3, vm.completedItemIds.value.size)
    }

    /** 场景4：多次编辑取消（不提交），状态不乱 */
    @Test
    fun testMultipleEditCyclesWithoutSubmit() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        vm.startEditing()
        vm.toggleEdit(ids[0])
        assertEquals(2, vm.editingItemIds.value.size)
        vm.cancelEditing()

        assertEquals("取消后 completedItemIds 不变", 3, vm.completedItemIds.value.size)
    }

    /** 场景5：非默认事项 addTodayItem + 提交 */
    @Test
    fun testNonDefaultItemAddAndSubmit() = runBlocking {
        val defaultId = repo.insertItem(Item(name = "早起", color = 0, isDefaultDaily = true, sortOrder = 1))
        val nonDefault = repo.insertItem(Item(name = "冥想", color = 0, isDefaultDaily = false, sortOrder = 2))
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        vm.toggleEdit(defaultId)
        vm.addTodayItem(nonDefault)
        vm.toggleEdit(nonDefault)
        vm.submitToday()
        awaitAsync()

        assertEquals(2, vm.completedItemIds.value.size)
        assertTrue("含默认", vm.completedItemIds.value.contains(defaultId))
        assertTrue("含非默认", vm.completedItemIds.value.contains(nonDefault))
        assertEquals("非默认应1天", 1, repo.getDatesByItemId(nonDefault).size)
    }

    /** 场景6：跨多天打卡 */
    @Test
    fun testCrossDayCheckin() = runBlocking {
        val ids = setupItems(2)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()

        val yesterday = DateUtils.today().minusDays(1)
        val yStr = yesterday.toString()
        repo.upsertDayRecord(DayRecord(date = yStr))
        repo.setItemCompleted(yStr, ids[0], true)

        vm.selectDate(yesterday)
        awaitAsync()
        assertEquals("昨天应1个", 1, vm.completedItemIds.value.size)
        assertTrue("昨天含事项1", vm.completedItemIds.value.contains(ids[0]))

        assertEquals("事项1应2天", 2, repo.getDatesByItemId(ids[0]).size)
        assertEquals("事项2应1天", 1, repo.getDatesByItemId(ids[1]).size)
    }

    /** 场景7：复杂编辑序列 */
    @Test
    fun testComplexEditSequence() = runBlocking {
        val ids = setupItems(4)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        // 提交前3个
        vm.startEditing()
        ids.take(3).forEach { vm.toggleEdit(it) }
        vm.submitToday()
        awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        // 加第4个
        vm.startEditing()
        vm.toggleEdit(ids[3])
        vm.submitToday()
        awaitAsync()
        assertEquals("加1个后应4个", 4, vm.completedItemIds.value.size)

        // 去掉2个
        vm.startEditing()
        vm.toggleEdit(ids[1])
        vm.toggleEdit(ids[2])
        vm.submitToday()
        awaitAsync()
        assertEquals("去2个后应2个", 2, vm.completedItemIds.value.size)
        assertTrue("含0", vm.completedItemIds.value.contains(ids[0]))
        assertTrue("含3", vm.completedItemIds.value.contains(ids[3]))
        assertTrue("不含1", !vm.completedItemIds.value.contains(ids[1]))
        assertTrue("不含2", !vm.completedItemIds.value.contains(ids[2]))
    }

    /** 场景8：提交空 */
    @Test
    fun testSubmitEmpty() = runBlocking {
        setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing()
        vm.submitToday()
        awaitAsync()

        assertEquals("空提交后应0个", 0, vm.completedItemIds.value.size)
    }

    private suspend fun setupItems(n: Int): List<Long> {
        return (1..n).map { i ->
            repo.insertItem(Item(name = "事项$i", color = 0, isDefaultDaily = true, sortOrder = i))
        }
    }
}
