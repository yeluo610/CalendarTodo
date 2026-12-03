package com.calendartodo.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.calendartodo.app.ui.theme.CreamBg
import com.calendartodo.app.ui.theme.ShadowDark
import java.io.File

/**
 * 淡化壁纸背景（全 App 复用）
 *
 * 效果：壁纸图 + 高斯模糊 + 暖色半透明遮罩，营造柔和氛围
 * - 有图：壁纸模糊 + 暖色渐变遮罩（米白带焦糖暖意）
 * - 无图：纯暖色渐变背景
 */
@Composable
fun WallpaperBackground(
    wallpaperPath: String?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (wallpaperPath != null) {
            AsyncImage(
                model = File(wallpaperPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(28.dp) // 高斯模糊，弱化壁纸细节
            )
            // 暖色遮罩：壁纸之上覆盖，统一氛围 + 保证可读性
            // alpha 调淡，让模糊壁纸透出来营造氛围（太浓会把壁纸完全盖住）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CreamBg.copy(alpha = 0.45f),
                                CreamBg.copy(alpha = 0.55f),
                                CreamBg.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        } else {
            // 无图：暖色渐变背景（焦糖氛围，不再纯色）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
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
    }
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
