<div align="center">

<img src="docs/images/icon.png" width="112" alt="Daily Check-in app icon" />

# 每日打卡 · Daily Check-in (CalendarTodo)

**A warm and cozy daily habit tracker and to-do app for Android**

Check in, browse the calendar, view your stats, and back up your data — all in one place.

[![GitHub Release](https://img.shields.io/github/v/release/yeluo610/CalendarTodo?style=flat-square&color=C8703C)](https://github.com/yeluo610/CalendarTodo/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/yeluo610/CalendarTodo/total?style=flat-square&color=6B7F5C)](https://github.com/yeluo610/CalendarTodo/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white&style=flat-square)](https://developer.android.com/about/versions/oreo)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white&style=flat-square)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white&style=flat-square)](https://developer.android.com/jetpack/compose)

[简体中文](./README.md) ｜ **English**

[Download](#-download-and-install) · [Screenshots](#-screenshots) · [Run from source](#-run-from-source) · [Feedback](https://github.com/yeluo610/CalendarTodo/issues)

</div>

> **Note:** The app interface is currently available in Chinese only. An English interface may be added in a future release.

## ✨ Features

| Module | Description |
| --- | --- |
| ✅ **Daily check-in** | A to-do list for each day. Tap **Edit today**, tick off what you have done, and submit. Only today can be edited; past dates are read-only, so your statistics stay accurate |
| 📅 **Calendar** | Month view plus a current-week strip, with the Chinese lunar calendar, the 24 solar terms, and common holidays. A dot on each day shows whether it was **fully completed / partially completed / not recorded**, so you can spot missed days at a glance |
| 🗂️ **Items** | Create as many check-in items as you like, with 10 warm colors to choose from and an optional **show by default every day** switch. Item names must be unique, and items that already have check-in records cannot be deleted |
| 📊 **Statistics** | For each item: total days completed, current streak, and longest streak — shown as a 12-month bar chart, a monthly streak-segment chart, and a one-year heatmap |
| 🔀 **Intersection / Union** | Long-press an item on the Statistics page to enter multi-select mode, pick two or more items, and see the days when they were **all completed** (intersection) or **at least one was completed** (union) |
| 💾 **Backup and restore** | Export or import your data as a JSON file in one tap, so nothing is lost when you change phones. Sample data can also be loaded instantly to try out every feature |
| 🔒 **Fully offline** | All data stays on your phone. The app never connects to the internet and requests no network permissions |

## 📸 Screenshots

| Daily check-in | Editing today | Calendar |
| :---: | :---: | :---: |
| <img src="docs/screenshots/daily.jpg" alt="Daily check-in page" /> | <img src="docs/screenshots/daily-edit.jpg" alt="Editing today" /> | <img src="docs/screenshots/calendar.jpg" alt="Calendar page" /> |

| Items | Item statistics | Multi-item intersection |
| :---: | :---: | :---: |
| <img src="docs/screenshots/items.jpg" alt="Items" /> | <img src="docs/screenshots/item-stats.jpg" alt="Item statistics" /> | <img src="docs/screenshots/intersection.jpg" alt="Multi-item intersection" /> |

<details>
<summary>📱 Tap to see more screenshots</summary>

<br>

| Statistics list | Multi-select | Union view |
| :---: | :---: | :---: |
| <img src="docs/screenshots/stats.jpg" alt="Statistics list" /> | <img src="docs/screenshots/stats-multiselect.jpg" alt="Multi-select" /> | <img src="docs/screenshots/intersection-union.jpg" alt="Union view" /> |

| Date picker | Settings |
| :---: | :---: |
| <img src="docs/screenshots/date-picker.jpg" alt="Date picker" /> | <img src="docs/screenshots/settings.jpg" alt="Settings" /> |

</details>

## 📥 Download and install

1. Go to the [Releases](https://github.com/yeluo610/CalendarTodo/releases/latest) page and download the latest `CalendarTodo-vX.Y.Z.apk`
2. Copy the APK to your phone, or download it directly in your phone's browser
3. Tap the file to install it. If the system warns that installing apps from unknown sources is not allowed, follow the prompt to allow it for this installation
4. Open the app (its name is 每日打卡). To try every feature right away, go to **Settings** and tap **Load** next to the sample-data option

> Requires Android 8.0 or later.

## 💻 Run from source

To browse or modify the code on your computer, install [Android Studio](https://developer.android.com/studio) (2024.2 Ladybug or later, which bundles JDK 17) and Android SDK 35.

```bash
git clone git@github.com:yeluo610/CalendarTodo.git
cd CalendarTodo

# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

After the build finishes, the APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

You can also open the project in Android Studio and click **Run ▶** to launch it on an emulator or a physical device.

## 🛠️ Tech stack

| Category | Technology |
| --- | --- |
| Language | Kotlin 2.0.0 |
| UI | Jetpack Compose with Material 3 (Compose BOM 2024.04.01), Navigation Compose 2.7.7 |
| Architecture | MVVM: ViewModel + StateFlow + Kotlin Coroutines |
| Data | Room 2.6.1 (local SQLite database), Kotlinx Serialization (JSON backup) |
| Build | Android Gradle Plugin 8.8.1, Gradle 8.10.2 (Kotlin DSL), KSP |
| Testing | JUnit 4 unit tests (ViewModel / DAO / Repository) |

## 📁 Project structure

```
app/src/main/java/com/calendartodo/app/
├── data/                  # Room database and repository
│   ├── AppDatabase.kt     # Database with three tables: Item / DayRecord / DayRecordItem
│   ├── Item*.kt           # Items (the things you check off)
│   ├── DayRecord*.kt      # Per-day records and their links to items
│   └── AppRepository.kt   # Single entry point for all data access
├── ui/
│   ├── daily/             # Daily check-in page: today's list, editing, date picker
│   ├── calendar/          # Calendar page: month view, week strip, completion markers
│   ├── items/             # Items page: create, edit, delete
│   ├── stats/             # Statistics: per-item stats, intersection / union
│   ├── settings/          # Settings: export, import, sample data
│   ├── charts/            # Canvas-drawn charts: bar chart, streak segments, heatmap
│   ├── components/        # Shared UI: warm gradient background, neumorphic cards
│   ├── navigation/        # Bottom navigation and screen routes
│   └── theme/             # Warm theme, colors, typography
└── util/                  # Lunar calendar and solar-term utilities, date helpers, ViewModel factory
```

## 🧪 Run the tests

```bash
# Windows
.\gradlew.bat testDebugUnitTest

# macOS / Linux
./gradlew testDebugUnitTest
```

The unit tests cover the core logic: submitting a check-in, refreshing data after switching screens, per-item completion counts, and the DAO and repository layers.

## ❓ FAQ

**Where is my data stored? Can it be lost?**
All data is stored only in a local database on your phone and is never uploaded anywhere. Uninstalling the app deletes the data, so be sure to go to **Settings → Export** before uninstalling or switching phones.

**Does importing a backup overwrite existing data?**
Yes. Importing replaces any existing items and records that have the same names as those in the backup file, so use it with care.

**Why can't I edit past dates?**
This is intentional. Past dates are read-only, which keeps your statistics accurate and trustworthy.

**How do I see on which days several items were all completed?**
Open the **Statistics** page, long-press any item to enter multi-select mode, then tap other items. Once two or more are selected, a **View intersection** button appears at the bottom right. On the next screen you can switch between **Intersection** and **Union**.

## 💬 Feedback

Found a bug or have a suggestion? Please let us know on the [Issues](https://github.com/yeluo610/CalendarTodo/issues) page.

---

<div align="center">
<sub>Built with ❤️ and Kotlin</sub>
</div>
