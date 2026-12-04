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
import org.junit.Assert.assertFalse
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
 * DailyViewModel 完整状态机测试（runBlocking 等待异步协程）。
 *
 * 这些用例精确复刻用户报告的 bug 序列：
 *  - 多次提交（增/删）
 *  - 跨日期往返（看历史 → 回今天 → 今天状态完好）
 *  - 多 VM 实例（模拟导航 daily vs daily?date=xxx 各自独立实例）
 *  - 内存过期安全：即便内存状态被污染，提交也不会误删真实数据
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

    /** 等待 viewModelScope.launch + Room IO 完成 */
    private suspend fun awaitAsync() { delay(300) }

    private suspend fun setupItems(n: Int): List<Long> =
        (1..n).map { i -> repo.insertItem(Item(name = "事项$i", color = 0, isDefaultDaily = true, sortOrder = i)) }

    private fun todayStr() = DateUtils.todayStr()

    // ============ 基础流程 ============

    /** 场景1：首次提交3个事项 */
    @Test
    fun testFirstSubmit3Items() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()

        assertEquals("completedItemIds 应有3个", 3, vm.completedItemIds.value.size)
        ids.forEach { assertTrue("应包含 $it", vm.completedItemIds.value.contains(it)) }
        assertEquals("DB 应有3条", 3, repo.getDayRecordItems(todayStr()).size)
        ids.forEach { assertEquals("事项 $it 应1天", 1, repo.getDatesByItemId(it).size) }
    }

    /** 场景2：先提交3个，再取消1个 */
    @Test
    fun testSubmitThenRemoveOne() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        vm.startEditing(); awaitAsync()
        vm.toggleEdit(ids[2])  // 取消第3个
        vm.submitToday(); awaitAsync()

        assertEquals("应剩2个", 2, vm.completedItemIds.value.size)
        assertTrue("含1", vm.completedItemIds.value.contains(ids[0]))
        assertTrue("含2", vm.completedItemIds.value.contains(ids[1]))
        assertFalse("不含3", vm.completedItemIds.value.contains(ids[2]))
        assertEquals("事项3应0天", 0, repo.getDatesByItemId(ids[2]).size)
    }

    /** 场景3：复杂编辑序列（提交3→加1成4→去2成2）*/
    @Test
    fun testComplexEditSequence() = runBlocking {
        val ids = setupItems(4)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.take(3).forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        vm.startEditing(); awaitAsync()
        vm.toggleEdit(ids[3])
        vm.submitToday(); awaitAsync()
        assertEquals("加1个后应4个", 4, vm.completedItemIds.value.size)

        vm.startEditing(); awaitAsync()
        vm.toggleEdit(ids[1])
        vm.toggleEdit(ids[2])
        vm.submitToday(); awaitAsync()
        assertEquals("去2个后应2个", 2, vm.completedItemIds.value.size)
        assertTrue("含0", vm.completedItemIds.value.contains(ids[0]))
        assertTrue("含3", vm.completedItemIds.value.contains(ids[3]))
        assertFalse("不含1", vm.completedItemIds.value.contains(ids[1]))
        assertFalse("不含2", vm.completedItemIds.value.contains(ids[2]))
        assertEquals("ids[0]应1天", 1, repo.getDatesByItemId(ids[0]).size)
        assertEquals("ids[3]应1天", 1, repo.getDatesByItemId(ids[3]).size)
        assertEquals("ids[1]应0天", 0, repo.getDatesByItemId(ids[1]).size)
        assertEquals("ids[2]应0天", 0, repo.getDatesByItemId(ids[2]).size)
    }

    // ============ 跨日期往返（用户报告的核心 bug）============

    /** 场景4：提交后看历史日期，回今天，今天状态完好（ret1 不应变未勾选）*/
    @Test
    fun testViewPastThenReturnToday_intact() = runBlocking {
        val ids = setupItems(4)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        // 提交全部4个
        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()
        assertEquals(4, vm.completedItemIds.value.size)

        // 看历史日期
        val past = DateUtils.today().minusDays(2)
        vm.selectDate(past); awaitAsync()
        assertEquals("历史日期应无记录", 0, vm.completedItemIds.value.size)
        assertFalse("历史不可编辑", vm.isEditable.value)

        // 回到今天
        vm.selectDate(DateUtils.today()); awaitAsync()
        assertEquals("回今天后应仍4个", 4, vm.completedItemIds.value.size)
        ids.forEach { assertTrue("今天仍含 $it", vm.completedItemIds.value.contains(it)) }
    }

    /** 场景5：精确复刻用户报告 ——
     *  ret1 默认事项先单独提交，再加 dsf/a/b 提交；
     *  看历史(ret1未勾选)，回今天 ret1 仍勾选；
     *  再勾选 ret1 提交，dsf/a/b 数据不丢失。 */
    @Test
    fun testUserReportedScenario_noDataLoss() = runBlocking {
        // ret1 默认；dsf/a/b 非默认
        val ret1 = repo.insertItem(Item(name = "ret1", color = 0, isDefaultDaily = true, sortOrder = 1))
        val dsf = repo.insertItem(Item(name = "dsf", color = 0, isDefaultDaily = false, sortOrder = 2))
        val a   = repo.insertItem(Item(name = "a",   color = 0, isDefaultDaily = false, sortOrder = 3))
        val b   = repo.insertItem(Item(name = "b",   color = 0, isDefaultDaily = false, sortOrder = 4))

        val vm = DailyViewModel(app, repo)
        awaitAsync()

        // 步骤1：勾选 ret1 提交
        vm.startEditing(); awaitAsync()
        vm.toggleEdit(ret1)
        vm.submitToday(); awaitAsync()
        assertEquals("步骤1后应1个", 1, vm.completedItemIds.value.size)
        assertTrue("含ret1", vm.completedItemIds.value.contains(ret1))

        // 步骤2：编辑勾选 dsf/a/b 提交
        vm.startEditing(); awaitAsync()
        vm.toggleEdit(dsf); vm.toggleEdit(a); vm.toggleEdit(b)
        vm.submitToday(); awaitAsync()
        assertEquals("步骤2后应4个", 4, vm.completedItemIds.value.size)
        assertTrue("含ret1", vm.completedItemIds.value.contains(ret1))
        assertTrue("含dsf", vm.completedItemIds.value.contains(dsf))

        // 步骤3-4：看历史日期（ret1 未勾选），回今天，ret1 仍勾选
        val past = DateUtils.today().minusDays(1)
        vm.selectDate(past); awaitAsync()
        assertEquals("历史应0个", 0, vm.completedItemIds.value.size)
        vm.selectDate(DateUtils.today()); awaitAsync()
        assertEquals("回今天后应仍4个", 4, vm.completedItemIds.value.size)
        assertTrue("ret1 仍勾选", vm.completedItemIds.value.contains(ret1))

        // 步骤5：再勾选 ret1 提交 —— dsf/a/b 绝不能丢
        vm.startEditing(); awaitAsync()
        // ret1 已勾选（来自 DB 真值），无需再勾；模拟用户再确认一下
        vm.toggleEdit(ret1)  // 取消
        vm.toggleEdit(ret1)  // 再勾选
        vm.submitToday(); awaitAsync()
        assertEquals("再提交后应仍4个", 4, vm.completedItemIds.value.size)
        assertTrue("ret1 在", vm.completedItemIds.value.contains(ret1))
        assertTrue("dsf 未丢", vm.completedItemIds.value.contains(dsf))
        assertTrue("a 未丢", vm.completedItemIds.value.contains(a))
        assertTrue("b 未丢", vm.completedItemIds.value.contains(b))
        // DB 验证
        assertEquals("DB今天应4条", 4, repo.getDayRecordItems(todayStr()).size)
        assertEquals("dsf应1天", 1, repo.getDatesByItemId(dsf).size)
    }

    // ============ 多 VM 实例（模拟导航）============

    /** 场景6：多 VM 实例不串数据 ——
     *  VM-A 提交数据后，新建 VM-B（模拟日历点击进入的新 Daily 入口），
     *  VM-B 切到历史再回今天，VM-B 显示正确，VM-A 数据不丢。 */
    @Test
    fun testMultipleVmInstances_noCrossContamination() = runBlocking {
        val ids = setupItems(3)
        val vmA = DailyViewModel(app, repo)
        awaitAsync()

        // VM-A 提交3个
        vmA.startEditing(); awaitAsync()
        ids.forEach { vmA.toggleEdit(it) }
        vmA.submitToday(); awaitAsync()
        assertEquals(3, vmA.completedItemIds.value.size)

        // 模拟日历入口：新建 VM-B（不同 back stack entry → 不同实例）
        val vmB = DailyViewModel(app, repo)
        awaitAsync()
        // VM-B 初始选今天，应加载到 DB 真值
        assertEquals("VM-B 今天应加载到3个", 3, vmB.completedItemIds.value.size)

        // VM-B 切历史再回今天
        val past = DateUtils.today().minusDays(1)
        vmB.selectDate(past); awaitAsync()
        assertEquals(0, vmB.completedItemIds.value.size)
        vmB.selectDate(DateUtils.today()); awaitAsync()
        assertEquals("VM-B 回今天应3个", 3, vmB.completedItemIds.value.size)

        // VM-A 状态不受影响
        assertEquals("VM-A 仍3个", 3, vmA.completedItemIds.value.size)
    }

    /** 场景7：多实例响应式安全 —— VM-A 提交3个后，新建 VM-B（模拟日历入口新实例）。
     *  VM-B 的 completedItemIds 由 Flow 自动反映 DB 真值3个；
     *  VM-B 进入编辑（基于真值）→ 不改动 → 提交，绝不误删真实数据。 */
    @Test
    fun testStaleMemorySafe_noAccidentalDelete() = runBlocking {
        val ids = setupItems(3)
        val vmA = DailyViewModel(app, repo)
        awaitAsync()

        // VM-A 提交3个
        vmA.startEditing(); awaitAsync()
        ids.forEach { vmA.toggleEdit(it) }
        vmA.submitToday(); awaitAsync()
        assertEquals(3, vmA.completedItemIds.value.size)

        // 新建 VM-B（模拟导航新入口），其 completedItemIds 由 Flow 反映 DB 真值
        val vmB = DailyViewModel(app, repo)
        awaitAsync()
        assertEquals("VM-B 应自动反映DB真值3个", 3, vmB.completedItemIds.value.size)

        // VM-B 进入编辑（基于真值3个），不改动直接提交 —— 不应删除任何数据
        vmB.startEditing(); awaitAsync()
        assertEquals("VM-B editingItemIds 应是真值3个", 3, vmB.editingItemIds.value.size)
        vmB.submitToday(); awaitAsync()

        assertEquals("VM-B 提交后仍3个", 3, vmB.completedItemIds.value.size)
        assertEquals("DB 仍3条", 3, repo.getDayRecordItems(todayStr()).size)
        ids.forEach { assertEquals("事项 $it 仍1天", 1, repo.getDatesByItemId(it).size) }
    }

    // ============ 其他 ============

    /** 场景8：切换日期再回来，从 DB 重新加载 */
    @Test
    fun testSwitchDateAndBack() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()

        val yesterday = DateUtils.today().minusDays(1)
        vm.selectDate(yesterday); awaitAsync()
        assertEquals("昨天应0个", 0, vm.completedItemIds.value.size)

        vm.selectDate(DateUtils.today()); awaitAsync()
        assertEquals("今天应3个", 3, vm.completedItemIds.value.size)
    }

    /** 场景9：多次编辑取消（不提交），状态不乱 */
    @Test
    fun testMultipleEditCyclesWithoutSubmit() = runBlocking {
        val ids = setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()
        assertEquals(3, vm.completedItemIds.value.size)

        vm.startEditing(); awaitAsync()
        vm.toggleEdit(ids[0])
        assertEquals(2, vm.editingItemIds.value.size)
        vm.cancelEditing()

        assertEquals("取消后 completedItemIds 不变", 3, vm.completedItemIds.value.size)
    }

    /** 场景10：非默认事项 addTodayItem + 提交 */
    @Test
    fun testNonDefaultItemAddAndSubmit() = runBlocking {
        val defaultId = repo.insertItem(Item(name = "早起", color = 0, isDefaultDaily = true, sortOrder = 1))
        val nonDefault = repo.insertItem(Item(name = "冥想", color = 0, isDefaultDaily = false, sortOrder = 2))
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        vm.toggleEdit(defaultId)
        vm.addTodayItem(nonDefault)
        vm.toggleEdit(nonDefault)
        vm.submitToday(); awaitAsync()

        assertEquals(2, vm.completedItemIds.value.size)
        assertTrue("含默认", vm.completedItemIds.value.contains(defaultId))
        assertTrue("含非默认", vm.completedItemIds.value.contains(nonDefault))
        assertEquals("非默认应1天", 1, repo.getDatesByItemId(nonDefault).size)
    }

    /** 场景11：跨多天打卡 */
    @Test
    fun testCrossDayCheckin() = runBlocking {
        val ids = setupItems(2)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        ids.forEach { vm.toggleEdit(it) }
        vm.submitToday(); awaitAsync()

        val yesterday = DateUtils.today().minusDays(1)
        val yStr = yesterday.toString()
        repo.upsertDayRecord(DayRecord(date = yStr))
        repo.setItemCompleted(yStr, ids[0], true)

        vm.selectDate(yesterday); awaitAsync()
        assertEquals("昨天应1个", 1, vm.completedItemIds.value.size)
        assertTrue("昨天含事项1", vm.completedItemIds.value.contains(ids[0]))

        assertEquals("事项1应2天", 2, repo.getDatesByItemId(ids[0]).size)
        assertEquals("事项2应1天", 1, repo.getDatesByItemId(ids[1]).size)
    }

    /** 场景12：提交空 */
    @Test
    fun testSubmitEmpty() = runBlocking {
        setupItems(3)
        val vm = DailyViewModel(app, repo)
        awaitAsync()

        vm.startEditing(); awaitAsync()
        vm.submitToday(); awaitAsync()

        assertEquals("空提交后应0个", 0, vm.completedItemIds.value.size)
    }
}
