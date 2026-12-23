package com.java.myapplication.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

/**
 * 1.393：顶栏「二合一」玻璃胶囊。
 *
 * 用于帖子详情右上角「删除 / 编辑」、热帖来源右上角「重置 / 说明」、崩溃日志右上角
 * 「保存 / 清除」这类把多个小动作合并在一个胶囊里的入口。
 *
 * 组成与 [com.java.myapplication.ui.components.LiquidIconButton] 完全同源：
 *  · 有安全内容层 backdrop（[LocalGlassBackdrop] 非空）时走真实 vibrancy + blur + lens；
 *    否则使用 [glassFallbackFill] 半透明渐变底；
 *  · 与圆钮同源的 [liquidElevation] 落影；
 *  · 四边亮度一致的 [topBarGlassBorder] 细描边。
 *
 * 1.395：关闭 `drawBackdrop` 默认的 `Highlight.Default` 贴边高光与 `Shadow.Default` 投影，
 * 并移除此前的自绘局部高光 / 渐变内描边 —— 那两层都带方向性（左上 / 右下亮、另一条对角
 * 弱），在深色背景上会产生不均匀白边，在亮色背景上则让右上 / 左下看起来像缺了一块。
 * 现在玻璃面只用均匀底色 + 均匀细描边 + 自身落影，明暗背景下轮廓都完整一致。
 *
 * 内部只负责容器，不绑定点击/形变 —— 各动作仍各自保留按压反馈。
 */
@Composable
internal fun LiquidGlassCapsule(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 2.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = isAppDarkTheme()
    val shape = RoundedCornerShape(22.dp)
    val glassBackdrop = LocalGlassBackdrop.current
    val surface = if (glassBackdrop != null) {
        Modifier.drawBackdrop(
            backdrop = glassBackdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(14f.dp.toPx())
                lens(15f.dp.toPx(), 15f.dp.toPx())
            },
            // 1.395：禁用库默认的贴边高光 / 投影，轮廓只走外层统一描边
            highlight = { Highlight.Default.copy(alpha = 0f) },
            shadow = { Shadow.Default.copy(alpha = 0f) },
            onDrawSurface = { drawRect(glassSurfaceColor(dark)) },
        )
    } else {
        Modifier.background(glassFallbackFill(dark), shape)
    }
    Box(
        modifier
            .liquidElevation(shape, dark)
            .then(surface)
            .clip(shape)
            .border(0.75.dp, topBarGlassBorder(dark), shape),
    ) {
        Row(
            Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
