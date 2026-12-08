<div align="center">

<img src="docs/images/icon.png" width="112" alt="每日打卡 App 图标" />

# 每日打卡 · CalendarTodo

**一款温暖治愈风的 Android 每日打卡清单应用**

打卡 · 日历 · 统计 · 备份，帮你轻松养成好习惯

[![GitHub Release](https://img.shields.io/github/v/release/yeluo610/CalendarTodo?style=flat-square&color=C8703C)](https://github.com/yeluo610/CalendarTodo/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/yeluo610/CalendarTodo/total?style=flat-square&color=6B7F5C)](https://github.com/yeluo610/CalendarTodo/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white&style=flat-square)](https://developer.android.com/about/versions/oreo)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white&style=flat-square)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white&style=flat-square)](https://developer.android.com/jetpack/compose)

**简体中文** ｜ [English](./README.en.md)

[下载安装](#-下载安装) · [应用截图](#-应用截图) · [本地运行](#-本地运行) · [问题反馈](https://github.com/yeluo610/CalendarTodo/issues)

</div>

## ✨ 功能特性

| 模块 | 说明 |
| --- | --- |
| ✅ **每日打卡** | 每天的待办清单，点「编辑今日」勾选完成后提交。只有今天可以编辑，历史日期只读，保证统计真实可信 |
| 📅 **日历总览** | 月视图 + 本周视图，显示农历、二十四节气和常见节日。每天用圆点标记「全部完成 / 部分完成 / 未记录」，哪天漏了打卡一眼就能看出 |
| 🗂️ **事项集合** | 自由创建打卡事项，10 种暖色可选，并可设置是否「每日默认显示」。事项名称不可重复，已有打卡记录的事项不可删除 |
| 📊 **数据统计** | 每个事项的累计完成天数、当前连续天数、最长连续天数；近 12 个月柱状图、每月连续打卡段图、近一年打卡热力图 |
| 🔀 **交集 / 并集** | 在统计页长按进入多选，选择 2 个以上事项，查看「同时完成」的交集日期和「至少完成一项」的并集日期 |
| 💾 **备份与恢复** | 一键导出 / 导入 JSON 备份文件，换手机不丢数据。还可以一键加载示例数据，快速体验全部功能 |
| 🔒 **纯本地离线** | 所有数据只保存在手机本地，不联网，也不申请任何网络权限 |

## 📸 应用截图

| 打卡 · 今日 | 编辑今日 | 日历 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/daily.jpg" alt="打卡页" /> | <img src="docs/screenshots/daily-edit.jpg" alt="编辑今日" /> | <img src="docs/screenshots/calendar.jpg" alt="日历页" /> |

| 事项集合 | 单项统计 | 多事项交集 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/items.jpg" alt="事项集合" /> | <img src="docs/screenshots/item-stats.jpg" alt="单项统计" /> | <img src="docs/screenshots/intersection.jpg" alt="多事项交集" /> |

<details>
<summary>📱 点击展开更多截图</summary>

<br>

| 事项统计列表 | 长按多选 | 并集视图 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/stats.jpg" alt="事项统计列表" /> | <img src="docs/screenshots/stats-multiselect.jpg" alt="长按多选" /> | <img src="docs/screenshots/intersection-union.jpg" alt="并集视图" /> |

| 日期选择器 | 设置 |
| :---: | :---: |
| <img src="docs/screenshots/date-picker.jpg" alt="日期选择器" /> | <img src="docs/screenshots/settings.jpg" alt="设置" /> |

</details>

## 📥 下载安装

1. 打开 [Releases](https://github.com/yeluo610/CalendarTodo/releases/latest) 页面，下载最新版本的 `CalendarTodo-vX.Y.Z.apk`
2. 把 APK 传到手机上，或者直接用手机浏览器下载
3. 点击安装。如果系统提示「不允许安装未知来源应用」，按提示允许本次安装即可
4. 安装完成后打开「每日打卡」。建议先进入 **设置 → 加载示例数据**，快速体验全部功能

> 系统要求：Android 8.0 及以上。

## 💻 本地运行

如果你想在电脑上查看或修改源码，需要先安装 [Android Studio](https://developer.android.com/studio)（2024.2 Ladybug 或更高版本，自带 JDK 17）和 Android SDK 35。

```bash
git clone git@github.com:yeluo610/CalendarTodo.git
cd CalendarTodo

# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

编译完成后，APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

也可以直接用 Android Studio 打开项目，点击 **Run ▶** 运行到模拟器或真机。

## 🛠️ 技术栈

| 分类 | 技术 |
| --- | --- |
| 语言 | Kotlin 2.0.0 |
| UI | Jetpack Compose + Material 3（Compose BOM 2024.04.01），Navigation Compose 2.7.7 |
| 架构 | MVVM：ViewModel + StateFlow + Kotlin Coroutines |
| 数据 | Room 2.6.1（本地 SQLite 数据库），Kotlinx Serialization（JSON 备份） |
| 构建 | Android Gradle Plugin 8.8.1，Gradle 8.10.2（Kotlin DSL），KSP |
| 测试 | JUnit 4 单元测试（ViewModel / DAO / Repository） |

## 📁 项目结构

```
app/src/main/java/com/calendartodo/app/
├── data/                  # Room 数据库与数据仓库
│   ├── AppDatabase.kt     # 数据库：Item / DayRecord / DayRecordItem 三张表
│   ├── Item*.kt           # 事项（打卡项目）
│   ├── DayRecord*.kt      # 每日记录，以及记录与事项的关联
│   └── AppRepository.kt   # 统一的数据入口
├── ui/
│   ├── daily/             # 打卡页：今日清单、编辑、日期选择
│   ├── calendar/          # 日历页：月视图、本周视图、完成状态标记
│   ├── items/             # 事项集合：新建、编辑、删除
│   ├── stats/             # 统计：单项统计、交集 / 并集
│   ├── settings/          # 设置：导出、导入、示例数据
│   ├── charts/            # Canvas 手绘图表：柱状图、连续打卡段图、热力图
│   ├── components/        # 通用组件：暖色渐变背景、拟态卡片
│   ├── navigation/        # 底部导航与页面路由
│   └── theme/             # 暖色主题、配色、字体
└── util/                  # 农历与节气工具、日期工具、ViewModel 工厂
```

## 🧪 运行测试

```bash
# Windows
.\gradlew.bat testDebugUnitTest

# macOS / Linux
./gradlew testDebugUnitTest
```

单元测试覆盖了打卡提交、页面切换后的数据刷新、事项完成计数、DAO 与仓库层等核心逻辑。

## ❓ 常见问题

**数据保存在哪里？会丢失吗？**
所有数据只保存在手机本地的数据库中，不会上传到任何服务器。卸载 App 会清除数据，所以卸载或换手机之前，请先进入 **设置 → 导出数据** 进行备份。

**导入备份会覆盖现有数据吗？**
会。导入时会用备份文件中的同名事项和记录覆盖现有数据，请谨慎操作。

**为什么以前的日期不能修改？**
这是有意设计的：历史日期只能查看，不能编辑，这样统计数据才真实可信。

**如何查看多个事项同时完成的情况？**
进入 **统计** 页，长按任意事项进入多选模式，再点击其它事项，选中 2 个以上后，右下角会出现「查看交集」按钮。进入后可以在「交集」和「并集」之间切换。

## 💬 问题反馈

如果你在使用中遇到问题，或者有好的建议，欢迎到 [Issues](https://github.com/yeluo610/CalendarTodo/issues) 页面告诉我们。

---

<div align="center">
<sub>用 ❤️ 和 Kotlin 打造</sub>
</div>
