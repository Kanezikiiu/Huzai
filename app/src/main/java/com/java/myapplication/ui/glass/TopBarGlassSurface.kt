package com.java.myapplication.ui.glass

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

/**
 * 1.407：**顶栏玻璃材质**（与 [com.java.myapplication.ui.components.LiquidIconButton] /
 * [LiquidGlassCapsule] 同源）—— 供首页一级 / 二级 Tab 胶囊复用。
 *
 *  · 有安全内容层 backdrop（[LocalGlassBackdrop] 非空）：与顶栏按钮一致，走
 *    `vibrancy() + blur + lens` + [glassSurfaceColor] 半透明玻璃面，真实采样身后滚动的内容；
 *  · 无 backdrop（非当前 Tab / 未挂记录层的页面）：退回 [glassFallbackFill] 半透明渐变底；
 *  · 关闭库自带的贴边高光 / 投影（1.395 结论）：轮廓统一交给外层 [topBarGlassBorder]；
 *  · 选中态用 [tint] 叠一层主题色（同源玻璃面里透出主题色，而不是贴一块不透明底）。
 *
 * 只负责「玻璃面」本身；落影 [liquidElevation] 与描边由调用方按各自形变顺序外加。
 */
@Composable
internal fun Modifier.topBarGlassSurface(
    dark: Boolean,
    shape: Shape,
    /** 叠在玻璃面上的半透明主题色（选中态）；透明 = 不叠 */
    tint: Color = Color.Transparent,
    /** 模糊半径（dp）：控件越大越接近顶栏按钮的 14 */
    blurDp: Float = 14f,
    /** 折射半径（dp）：默认与顶栏按钮同源的 15 */
    lensDp: Float = 15f,
): Modifier {
    val glassBackdrop = LocalGlassBackdrop.current
    // 1.412：必须是「在现有 Modifier 链末尾追加」—— 之前直接 return 新建的 Modifier，
    // 把调用方链在它之前的 liquidPressTransform（按压形变）/ liquidElevation（落影）/
    // height / padding 全部丢掉了：表现就是「只有高亮变白，没有形变、没有落影」。
    val surface = if (glassBackdrop != null) {
        Modifier.drawBackdrop(
            backdrop = glassBackdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(blurDp.dp.toPx())
                lens(lensDp.dp.toPx(), lensDp.dp.toPx())
            },
            // 1.395：关闭 drawBackdrop 自带的贴边高光 / 投影，轮廓只走外层统一描边
            highlight = { Highlight.Default.copy(alpha = 0f) },
            shadow = { Shadow.Default.copy(alpha = 0f) },
            onDrawSurface = {
                drawRect(glassSurfaceColor(dark))
                if (tint.alpha > 0f) drawRect(tint)
            },
        )
    } else {
        Modifier
            .background(glassFallbackFill(dark), shape)
            .then(if (tint.alpha > 0f) Modifier.background(tint, shape) else Modifier)
    }
    return this.then(surface)
}
