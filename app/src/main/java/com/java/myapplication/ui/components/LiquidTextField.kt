package com.java.myapplication.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.TextStyle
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
 * 1.415：**液态玻璃输入框底板** —— 与顶栏按钮 / 玻璃 Tab / 玻璃搜索框同源：
 * 落影 → drawBackdrop（vibrancy + blur + lens，回退渐变玻璃底）→ 统一四边等亮描边。
 */
@Composable
internal fun Modifier.liquidGlassField(
    shape: Shape = RoundedCornerShape(16.dp),
    elevation: Dp = 6.dp,
    blurDp: Float = 14f,
    lensDp: Float = 15f,
): Modifier {
    val dark = isAppDarkTheme()
    return this
        .liquidElevation(shape, dark, elevation = elevation)
        .topBarGlassSurface(dark = dark, shape = shape, blurDp = blurDp, lensDp = lensDp)
        .clip(shape)
        .border(0.75.dp, topBarGlassBorder(dark), shape)
}

/**
 * 1.415：全站通用的**液态玻璃文本输入框**（发帖标题 / 投票标题与选项 / 关键词输入 / 链接面板等）。
 *
 * 与 [LiquidSearchField] 的区别：不强制放大镜图标与搜索键盘动作，支持自定义
 * [keyboardOptions] / [keyboardActions]、可选前后图标与清空按钮。
 */
@Composable
internal fun LiquidTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    fontSize: TextUnit = 14.sp,
    placeholderFontSize: TextUnit = fontSize,
    textStyle: TextStyle? = null,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
    leadingIconSize: Dp = 18.dp,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
    trailingDescription: String? = "清空",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    elevation: Dp = 6.dp,
    blurDp: Float = 14f,
    lensDp: Float = 15f,
) {
    Box(
        modifier
            .height(height)
            .liquidGlassField(shape, elevation, blurDp, lensDp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(leadingIconSize),
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = placeholderFontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    enabled = enabled,
                    textStyle = (textStyle ?: LocalTextStyle.current).copy(
                        fontSize = fontSize,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (trailingIcon != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(enabled = onTrailingClick != null) { onTrailingClick?.invoke() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        trailingIcon,
                        contentDescription = trailingDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * 1.415：多行文本域（发帖正文）的玻璃外壳 —— 内部仍是 Material `OutlinedTextField`
 * （保留 TextFieldState / OutputTransformation 等高级能力），但容器 / 描边全透明，
 * 视觉底板由本组件提供：与其它输入框同源的玻璃面 + 落影 + 统一描边。
 */
@Composable
internal fun LiquidTextAreaContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    elevation: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier.liquidGlassField(shape, elevation, blurDp = 14f, lensDp = 15f),
    ) {
        content()
    }
}
