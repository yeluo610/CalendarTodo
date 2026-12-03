package com.calendartodo.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.calendartodo.app.ui.calendar.CalendarScreen
import com.calendartodo.app.ui.components.WallpaperBackground
import com.calendartodo.app.ui.daily.DailyScreen
import com.calendartodo.app.ui.items.ItemsScreen
import com.calendartodo.app.ui.settings.SettingsScreen
import com.calendartodo.app.ui.stats.IntersectionScreen
import com.calendartodo.app.ui.stats.ItemStatsScreen
import com.calendartodo.app.ui.stats.StatsScreen
import com.calendartodo.app.wallpaper.WallpaperHolder
import java.time.LocalDate

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

// 底部导航目的地：打卡页用无参版路由
private val bottomNavItems = listOf(
    BottomNavItem(Destinations.Daily.ROUTE, "打卡", Icons.Default.Checklist),
    BottomNavItem(Destinations.Calendar.route, "日历", Icons.Default.CalendarMonth),
    BottomNavItem(Destinations.Items.route, "事项", Icons.Default.Checklist),
    BottomNavItem(Destinations.Stats.route, "统计", Icons.Default.BarChart),
    BottomNavItem(Destinations.Settings.route, "设置", Icons.Default.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as android.app.Application
    val wallpaperPath by WallpaperHolder.path.collectAsState()

    // 初始化并加载今日壁纸
    LaunchedEffect(Unit) {
        WallpaperHolder.init(app)
        WallpaperHolder.load(LocalDate.now())
    }

    // 是否显示底部导航（详情页隐藏）
    val showBottomBar = currentRoute in setOf(
        Destinations.Daily.ROUTE,
        Destinations.Calendar.route,
        Destinations.Items.route,
        Destinations.Stats.route,
        Destinations.Settings.route
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 全屏壁纸背景（覆盖整个屏幕，含底部导航栏区域）
        WallpaperBackground(wallpaperPath = wallpaperPath)

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Color.Transparent
                    ) {
                        bottomNavItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.route,
                                onClick = {
                                    if (currentRoute != item.route) {
                                        // 打卡页用无参版路由（避免带 {date} 模板）
                                        val target = if (item.route == Destinations.Daily.ROUTE)
                                            Destinations.Daily.create() else item.route
                                        navController.navigate(target) {
                                            // 弹到导航图起点，避免栈堆积；保留起点状态
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Destinations.Daily.ROUTE,
                modifier = Modifier.padding(padding)
            ) {
            composable(
                route = Destinations.Daily.ROUTE,
                arguments = listOf(navArgument("date") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { backStackEntry ->
                val dateStr = backStackEntry.arguments?.getString("date")
                val initialDate = dateStr?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
                DailyScreen(
                    initialDate = initialDate,
                    onNavigateToItems = { navController.navigate(Destinations.Items.route) }
                )
            }
            composable(Destinations.Calendar.route) {
                CalendarScreen(onDateClick = { date ->
                    // 点击日历日期：跳到首页并带上该日期
                    navController.navigate(Destinations.Daily.create(date.toString())) {
                        popUpTo(Destinations.Daily.ROUTE) { inclusive = false }
                        launchSingleTop = true
                    }
                })
            }
            composable(Destinations.Items.route) {
                ItemsScreen()
            }
            composable(Destinations.Stats.route) {
                StatsScreen(
                    onItemClick = { itemId -> navController.navigate(Destinations.ItemStats.create(itemId)) },
                    onShowIntersection = { itemIds -> navController.navigate(Destinations.Intersection.create(itemIds)) }
                )
            }
            composable(
                route = Destinations.ItemStats.ROUTE,
                arguments = listOf(navArgument("itemId") { type = NavType.LongType })
            ) { backStackEntry ->
                val itemId = backStackEntry.arguments?.getLong("itemId") ?: -1L
                ItemStatsScreen(itemId = itemId, onBack = { navController.popBackStack() })
            }
            composable(
                route = Destinations.Intersection.ROUTE,
                arguments = listOf(navArgument("itemIds") { type = NavType.StringType })
            ) { backStackEntry ->
                val idsStr = backStackEntry.arguments?.getString("itemIds") ?: ""
                val ids = idsStr.split(",").mapNotNull { it.toLongOrNull() }
                IntersectionScreen(itemIds = ids, onBack = { navController.popBackStack() })
            }
            composable(Destinations.Settings.route) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
        }
    }
}
