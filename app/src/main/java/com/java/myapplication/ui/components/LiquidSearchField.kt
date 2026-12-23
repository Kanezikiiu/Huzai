package com.java.myapplication.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.topBarGlassBorder
import com.java.myapplication.ui.glass.topBarGlassSurface
import com.java.myapplication.ui.theme.isAppDarkTheme

/**
 * 1.414：全站统一的**液态玻璃搜索框**。
 *
 * 材质与顶栏圆钮 / 首页玻璃 Tab 完全同源：
 *  · 有内容层 backdrop（顶栏里的搜索页 / 历史页等）时走 drawBackdrop 的 vibrancy + blur + lens；
 *  · 弹层 / 面板等没有 backdrop 的场景自动退回半透明渐变玻璃底；
 *  · 统一 0.75dp 四边等亮描边 + liquidElevation 落影；
 *  · 放大镜 / 清空图标改走项目自绘 HupuIcons（与顶栏搜索按钮同源），不再是 Material 描边输入框。
 *
 * 输入逻辑仍用 BasicTextField（高度紧凑、无 M3 56dp 最小高度限制）；回车触发 [onSubmit]，
 * 未传时只收起键盘。
 */
@Composable
internal fun LiquidSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    fontSize: TextUnit = 14.sp,
    shape: Shape = RoundedCornerShape(50),
    leadingIcon: ImageVector = HupuIcons.SearchOutlined,
    clearIcon: ImageVector = HupuIcons.Close,
    onSubmit: (() -> Unit)? = null,
    /** 是否显示清空按钮（默认有内容就显示） */
    showClear: Boolean = true,
    /** 自定义文本样式（如固定行高避免光标偏上）；字号 / 颜色仍由本组件统一 */
    textStyle: TextStyle? = null,
    leadingIconSize: Dp = 18.dp,
    blurDp: Float = 14f,
    lensDp: Float = 15f,
) {
    val dark = isAppDarkTheme()
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        modifier
            .height(height)
            // 1.391/1.412：落影 → 同源玻璃面 → 统一裁切与描边
            .liquidElevation(shape, dark)
            .topBarGlassSurface(dark = dark, shape = shape, blurDp = blurDp, lensDp = lensDp)
            .clip(shape)
            .border(0.75.dp, topBarGlassBorder(dark), shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(leadingIconSize),
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = (textStyle ?: LocalTextStyle.current).copy(
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (onSubmit != null) onSubmit() else keyboard?.hide()
                    }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (showClear && value.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        clearIcon,
                        contentDescription = "清空",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
