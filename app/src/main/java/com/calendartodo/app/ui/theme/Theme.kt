package com.calendartodo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * 暖色调拟物主题
 *
 * 设计原则：
 * - 米白/奶咖底色，焦糖橙主色，墨绿点缀
 * - 大圆角（16~24dp），柔和阴影
 * - 固定配色（不用 Material You 动态色，保证风格统一）
 */
@Composable
fun CalendarTodoTheme(
    darkTheme: Boolean = false, // 暂只做浅色（暖色拟物以浅色为主），后续可加暖色暗色
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = CaramelPrimary,
        onPrimary = PaperWhite,
        primaryContainer = CaramelPrimaryLight,
        onPrimaryContainer = InkBrown,
        secondary = SageGreen,
        onSecondary = PaperWhite,
        secondaryContainer = SageGreenLight,
        onSecondaryContainer = InkBrown,
        tertiary = Ochre,
        onTertiary = PaperWhite,
        background = CreamBg,
        onBackground = InkBrown,
        surface = CardWarm,
        onSurface = InkBrown,
        surfaceVariant = CreamBgDark,
        onSurfaceVariant = InkBrownLight,
        outline = InkBrownMuted,
        outlineVariant = ShadowDark,
        error = Wine,
        onError = PaperWhite
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = shapes,
        content = content
    )
}
