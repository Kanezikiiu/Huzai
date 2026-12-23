package com.java.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.java.myapplication.ui.glass.LocalGlassBackdrop
import com.java.myapplication.ui.glass.glassFallbackFill
import com.java.myapplication.ui.glass.glassSurfaceColor
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.liquidPressTransform
import com.java.myapplication.ui.glass.rememberLiquidHighlight
import com.java.myapplication.ui.glass.topBarGlassBorder
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

/**
 * 1.209：项目统一的「返回按钮」——液态玻璃圆底 + 与「关注」按钮同源的液体按压手感。
 *
 * 背景：项目里原来有 **22 处** 各自手写的返回键（两种形态混用）：
 *   · `IconButton { Icon(ArrowBack) }`（Material，48dp 命中区）；
 *   · `Box(Modifier.size(40.dp).clip(CircleShape).clickable{...}) { Icon(ArrowBack) }`（自绘 40dp 圆）。
 * 两者都只是**裸图标**、无可见底，也没有按压反馈。本组件把它们收口成一份实现，避免继续走样。
 *
 * 手感来源（与 [com.java.myapplication.ui.components.GlassCloseButton]、
 * [com.java.myapplication.ui.glass.LiquidButton] **完全同源**）：
 *   · [rememberLiquidHighlight] → 按下处流体高光（半径 1.5×最小边，BlendMode.Plus）；
 *   · [liquidPressTransform] → 常量 4dp 的「长大」+ 按点方向的各向异性缩放 + 跟随位移。
 *   —— 注意这是「液体」形变，**不是** Tab 栏的整体等比缩放。
 *
 * 底面不采样 backdrop：这些返回键都坐在纯色页面背景上（顶栏），采样没有视觉收益，
 * 反而会引入自采样递归风险。故与 [LiquidButton] 一样只画平面玻璃底 + 描边
 * （[buttonFill] / [buttonBorder]）。
 *
 * @param onClick 返回动作
 * @param modifier 外层修饰（例如 [Box] 内的 `.align(...)`）；尺寸由本组件负责
 * @param size 圆直径，默认 40dp（与改造前自绘命中区一致，保持各页顶栏等高）
 * @param iconSize 箭头图标尺寸，默认 20dp
 */
@Composable
internal fun LiquidIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    /** 图标颜色；默认 onSurface。带状态语义的按钮（如「已收藏」用主题色）可覆盖。 */
    tint: Color = MaterialTheme.colorScheme.onSurface,
    /** 是否可点；false 时不可点（置灰由调用方用 tint 控制） */
    enabled: Boolean = true,
    /** 忙碌态：用转圈替代图标。**底色 / 落影 / 尺寸完全不变**（不做「点一下整块变色」）。 */
    busy: Boolean = false,
) {
    val dark = isAppDarkTheme()
    val highlight = rememberLiquidHighlight()
    // 1.391：顶栏圆钮改为真 Liquid Glass ——
    // · 页面若有可安全采样的内容层 backdrop（FrostedHeaderLayout 的当前页内容层）：
    //   复用底栏搜索圆钮同一套 vibrancy + blur(8dp) + lens(24dp) + 半透明面；
    // · 少数未挂记录层的页面：退回半透明渐变玻璃底，不再是完全不透明的 [buttonFill]。
    val glassBackdrop = LocalGlassBackdrop.current
    val surface = if (glassBackdrop != null) {
        Modifier.drawBackdrop(
            backdrop = glassBackdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                // 1.391b：顶栏按钮直径只有搜索圆钮的 5/8，沿用 8dp 模糊会透出文字轮廓；
                // 加大模糊并把折射半径按按钮尺寸收小，文字经过时只剩柔和色块，不再是"透明塑料"。
                blur(14f.dp.toPx())
                lens(15f.dp.toPx(), 15f.dp.toPx())
            },
            // 1.395：关闭 drawBackdrop 自带的贴边白高光与投影 —— 它们的边缘亮暗不均，
            // 会在深色 / 亮色背景上分别造成「白边不均匀」和「对角像缺角」。这里只取
            // blur + lens + vibrancy + 玻璃面，轮廓交给外层统一的 topBarGlassBorder。
            highlight = { Highlight.Default.copy(alpha = 0f) },
            shadow = { Shadow.Default.copy(alpha = 0f) },
            onDrawSurface = { drawRect(glassSurfaceColor(dark)) },
        )
    } else {
        Modifier.background(glassFallbackFill(dark), CircleShape)
    }
    Box(
        modifier
            .size(size)
            // ① 液体按压形变（与「关注」同源）
            .liquidPressTransform(highlight)
            // 1.223: 落影 —— 顶栏按钮从页面「浮」起来（真机反馈：此前只是平面玻璃底，显扁）
            .liquidElevation(CircleShape, dark)
            .then(surface)
            // 1.391c：必须保留圆形裁剪 —— InteractiveHighlight 的按下高光是整块方形 drawRect，
            // 没有 clip 时按下/拖动会溢出一个方形高光底（真机反馈）。
            .clip(CircleShape)
            .border(0.75.dp, topBarGlassBorder(dark), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            // 只裁「按下高光」（会超出按钮）
            .then(highlight.modifier)
            .then(highlight.gestureModifier),
        contentAlignment = Alignment.Center,
    ) {
        // 1.395：不再自绘局部高光 / 内描边 —— 那些不对称的白色亮斑与亮弧在暗背景上会变成
        // 不均匀白边、在亮背景上又让另外两个对角显得发灰像缺角。轮廓统一交给顶栏描边，
        // 面层由 drawBackdrop（或回退渐变底）提供，四周观感保持一致。
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(iconSize),
                color = tint,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** 返回按钮：即 [LiquidIconButton] 的「返回箭头」快捷形态（全项目 22 处顶栏共用）。 */
@Composable
internal fun LiquidBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
) = LiquidIconButton(
    icon = Icons.AutoMirrored.Rounded.ArrowBack,
    contentDescription = "返回",
    onClick = onClick,
    modifier = modifier,
    size = size,
    iconSize = iconSize,
)
