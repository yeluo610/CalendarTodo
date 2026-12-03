package com.calendartodo.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calendartodo.app.ui.theme.ShadowDark

/**
 * 全局暖色渐变背景（全 App 复用）
 */
@Composable
fun WarmBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF5EDE0), // 米白
                    Color(0xFFEFE0CC), // 暖米
                    Color(0xFFE8DCC8)  // 奶咖
                )
            )
        )
    )
}

/**
 * 拟物卡片修饰器：柔和投影 + 大圆角
 */
fun Modifier.neumorphicCard(
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 6.dp
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .shadow(
        elevation = elevation,
        shape = RoundedCornerShape(cornerRadius),
        ambientColor = ShadowDark.copy(alpha = 0.3f),
        spotColor = ShadowDark.copy(alpha = 0.4f)
    )

/**
 * 按压弹性动效：按下时轻微缩放
 * 用法：Modifier.scale(pressScale)，配合 pointerInput 检测按压
 */
@Composable
fun pressScaleAnim(pressed: Boolean): Float {
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "pressScale"
    )
    return scale
}
