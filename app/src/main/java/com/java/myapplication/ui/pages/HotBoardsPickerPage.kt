package com.java.myapplication.ui.pages

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.HupuBoardRotation
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.LiquidIconButton
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.glass.LiquidGlassDialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.coroutines.cancellation.CancellationException

/**
 * 1.380：热帖来源版块设置页（盖入式二级页，挂在「我的 → 自定义事项」下）。
 *
 * - 列出 [HupuBoardRotation.BOARDS] 的 10 个池子版块（含「社区首页（全站混合）」）；
 * - 勾选即实时保存 `hot_boards_v1`（`hotBoardsVersion++`，首页观察到变化后按新来源自动重载）；
 * - 至少保留 1 个（最后一个锁定不可取消，避免热门来源为空）；没有排序（首页抽取本身随机，顺序无意义）；
 * - 重置 = 清除自定义 → 恢复全部版块（未自定义 = 原行为）。
 * - 选中态只保留右侧 加号→对勾，不给整行加主题色底（与首页/专区自定义页一致）。
 */
@Composable
fun HotBoardsPickerPage(onClose: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var pageEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        pageEntered = true
        SecondaryPage.enter()
        progress.animateTo(1f, tween(280))
    }
    DisposableEffect(Unit) {
        onDispose { if (pageEntered) { pageEntered = false; SecondaryPage.exit() } }
    }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (closing) {
            if (pageEntered) { pageEntered = false; SecondaryPage.exit() }
            progress.animateTo(0f, tween(280))
            onClose()
        }
    }
    PredictiveBackHandler { events ->
        if (closing) {
            events.collect { }
            return@PredictiveBackHandler
        }
        try {
            events.collect { event -> progress.snapTo(1f - event.progress) }
            progress.animateTo(0f, tween(120))
            closing = true
        } catch (e: CancellationException) {
            // 回弹不能走 animateTo —— 被取消时直接置位，避免残留右移露白边
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                progress.snapTo(1f)
            }
            throw e
        }
    }

    val allBoards = HupuBoardRotation.BOARDS
    val allPaths = remember { allBoards.map { it.path } }
    // 已选来源（有序；未自定义时 effective 返回全部 10 个）
    var selected by remember { mutableStateOf(HupuPrefs.effectiveHotBoards(allPaths)) }
    var resetAsk by remember { mutableStateOf(false) }
    val onlyOneLeft = selected.size <= 1

    fun toggle(path: String) {
        val cur = selected
        if (path in cur) {
            if (cur.size <= 1) return
            val next = allPaths.filter { it in cur && it != path }
            selected = next
            HupuPrefs.saveHotBoards(next)
        } else {
            val next = allPaths.filter { it in cur || it == path }
            selected = next
            HupuPrefs.saveHotBoards(next)
        }
    }

    fun resetDefault() {
        HupuPrefs.clearHotBoards()
        selected = allPaths
    }

    // 记录层——供 Liquid Glass 重置确认弹窗采样背后像素（弹窗在内容层之后）
    val dialogBg = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop {
        drawRect(dialogBg)
        drawContent()
    }

    Box(
        Modifier
            .fillMaxSize()
            .zIndex(2f)
            .graphicsLayer { translationX = (1f - progress.value) * size.width }
            .background(MaterialTheme.colorScheme.background)
            .tapGuard(),
    ) {
        Column(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            CenteredTopBar(
                title = "热帖来源版块",
                onBack = { closing = true },
                actions = {
                    Text(
                        "${selected.size}/${allPaths.size}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    LiquidIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重置版块",
                        onClick = { resetAsk = true },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp),
            ) {
                Text(
                    "首页热帖只从下方勾选版块的热帖中随机聚合，至少保留 1 个。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(allBoards, key = { it.path }) { option ->
                        val checked = option.path in selected
                        HotBoardRow(
                            option = option,
                            checked = checked,
                            locked = onlyOneLeft && checked,
                            onToggle = { toggle(option.path) },
                        )
                    }
                }
            }
        }
        if (resetAsk) {
            LiquidGlassDialog(
                backdrop = backdrop,
                title = "重置热帖来源",
                message = "将恢复为全部版块（官方默认），首页热帖会从所有版块中随机聚合。",
                confirmText = "重置",
                dismissText = "取消",
                onConfirm = { resetDefault() },
                onDismiss = { resetAsk = false },
            )
        }
    }
}

/** 热帖来源版块勾选行：名称 + 右侧 加号/对勾；选中不加底色 */
@Composable
private fun HotBoardRow(
    option: HupuBoardRotation.BoardOption,
    checked: Boolean,
    locked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !locked) { onToggle() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            option.name,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (checked) Icons.Rounded.Check else Icons.Rounded.Add,
            contentDescription = null,
            tint = when {
                locked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                checked -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
