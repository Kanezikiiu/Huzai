package com.java.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.java.myapplication.ui.glass.LiquidGlassButton
import com.java.myapplication.ui.glass.LiquidGlassCard
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.kyant.backdrop.Backdrop

/** 1.388：设置页问号帮助弹层的一段说明（heading 为空则不显示小标题） */
internal data class HelpSection(
    val heading: String,
    val body: String,
)

/**
 * 1.388：顶栏右侧「?」帮助按钮 —— 与重置/返回同一套液态玻璃圆钮，
 * 图标取 HarmonyOS Symbol `questionmark_circle`。
 */
@Composable
internal fun HelpIconButton(
    contentDescription: String = "说明",
    onClick: () -> Unit,
) {
    LiquidIconButton(
        icon = HupuIcons.HmHelp,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 1.388：设置页说明弹窗（Liquid Glass 毛玻璃卡片）。
 * 标题 + 可滚动分段正文（限高 330dp，内容多时可滚动）+ 单个「知道了」。
 * 必须作为页面内容记录层（`.layerBackdrop(backdrop)`）之后的兄弟节点渲染。
 */
@Composable
internal fun HelpDialog(
    backdrop: Backdrop,
    title: String,
    sections: List<HelpSection>,
    onDismiss: () -> Unit,
) {
    val isLight = !isAppDarkTheme()
    val contentColor = if (isLight) Color.Black else Color.White
    LiquidGlassCard(backdrop = backdrop, onDismiss = onDismiss) { close ->
        Text(
            title,
            Modifier.padding(24.dp, 24.dp, 24.dp, 8.dp),
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .heightIn(max = 330.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (section.heading.isNotBlank()) {
                        Text(
                            section.heading,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = contentColor,
                        )
                    }
                    Text(
                        section.body,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = contentColor.copy(alpha = if (isLight) 0.72f else 0.82f),
                        modifier = if (isLight) Modifier
                        else Modifier.graphicsLayer(blendMode = BlendMode.Plus),
                    )
                }
            }
        }
        Row(
            Modifier
                .padding(24.dp, 16.dp, 24.dp, 24.dp)
                .fillMaxWidth(),
        ) {
            LiquidGlassButton(
                text = "知道了",
                accent = true,
                modifier = Modifier.fillMaxWidth(),
                contentColor = contentColor,
                onClick = { close() },
            )
        }
    }
}
