package com.calendartodo.app.ui.theme

import androidx.compose.ui.graphics.Color

// ===== 暖色调拟物主题配色 =====
// 基调：米白/奶咖底色 + 焦糖橙主色 + 墨绿/赭石点缀，温暖、有质感

/** 主色：焦糖橙（拟物按钮、强调） */
val CaramelPrimary = Color(0xFFC8703C)
val CaramelPrimaryDark = Color(0xFF9E5526)
val CaramelPrimaryLight = Color(0xFFE89A66)

/** 辅助色：墨绿（完成、成功） */
val SageGreen = Color(0xFF6B7F5C)
val SageGreenLight = Color(0xFFA3B393)

/** 点缀色：赭石/酒红（节日、警告） */
val Ochre = Color(0xFFB8763E)
val Wine = Color(0xFF8C4A4A)

/** 背景色：米白/奶咖（拟物底） */
val CreamBg = Color(0xFFF5EDE0)
val CreamBgDark = Color(0xFFE8DCC8)
val PaperWhite = Color(0xFFFAF5EC)

/** 文字色：墨棕（暖色系深色文字，比纯黑柔和） */
val InkBrown = Color(0xFF3D2E22)
val InkBrownLight = Color(0xFF6B5A48)
val InkBrownMuted = Color(0xFF9C8B78)

/** 拟物阴影色 */
val ShadowDark = Color(0xFFB8A88C)
val ShadowLight = Color(0xFFFFFFFF)

/** 卡片色 */
val CardWarm = Color(0xFFFBF6EC)
val CardWarmPressed = Color(0xFFEFE4D0)

/** 事项可选颜色调色板（暖色系，和主题协调） */
val ItemColorPalette = listOf(
    Color(0xFFC8703C), // 焦糖橙
    Color(0xFF8C4A4A), // 酒红
    Color(0xFFB8763E), // 赭石
    Color(0xFF6B7F5C), // 墨绿
    Color(0xFF4A6B5C), // 松绿
    Color(0xFF7A5C3C), // 咖啡
    Color(0xFFA67C52), // 檀木
    Color(0xFFC4956C), // 浅焦糖
    Color(0xFF5C4A6B), // 暗紫
    Color(0xFF8B6F47)  // 古铜
)
