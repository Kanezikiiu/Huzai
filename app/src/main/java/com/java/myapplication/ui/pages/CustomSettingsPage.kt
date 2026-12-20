package com.java.myapplication.ui.pages

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.HupuIcons
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.tapGuard
import kotlin.coroutines.cancellation.CancellationException

/**
 * 1.378：「自定义事项」二级页（盖入式）—— 把首页 / 专区 / 评分三个频道自定义收进一层，
 * 「我的」页不再直接铺三个自定义条目（与「默认事项」并列）。
 *
 * 层级计数（`SecondaryPage.count`，改前先看）：
 *  · 本页自己的 `enter/exit` 与其它二级页同构（进入 +1、退场动画结束 -1）；
 *  · 本页内部再挂载的 [TopicPickerPage] / [ZonePickerPage] / [ScorePickerPage] 各自也 enter/exit；
 *    所以「我的 → 自定义事项 → 某个自定义页」时 count = 2（我的页是主 Tab 不算），
 *    关掉子页回本页 = 1（底栏仍隐藏），再关本页回「我的」= 0（底栏 Q 弹回来）；
 *  · 子页是本页根 Box 里的后续兄弟（zIndex 2f），盖住本页并把返回手势优先吃掉；
 *    本页返回处理在子页打开时主动忽略，避免越过子页把关着本页一起退掉。
 */
@Composable
internal fun CustomSettingsPage(onClose: () -> Unit) {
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

    // 子页（各自 epoch 键控挂载；同一时刻只开一个）
    var topicPickerEpoch by remember { mutableIntStateOf(0) }
    var zonePickerEpoch by remember { mutableIntStateOf(0) }
    var scorePickerEpoch by remember { mutableIntStateOf(0) }
    // 1.380: 热帖来源版块（首页热帖只从勾选的池子版块里聚合）
    var hotBoardsPickerEpoch by remember { mutableIntStateOf(0) }
    val anyChildOpen = topicPickerEpoch > 0 || zonePickerEpoch > 0 ||
        scorePickerEpoch > 0 || hotBoardsPickerEpoch > 0

    PredictiveBackHandler { events ->
        if (closing) {
            events.collect { }
            return@PredictiveBackHandler
        }
        if (anyChildOpen) {
            // 理论上子页的返回处理（后组合）优先；这里兜底：子页开着时不退本页
            events.collect { }
            return@PredictiveBackHandler
        }
        try {
            events.collect { event -> progress.snapTo(1f - event.progress) }
            progress.animateTo(0f, tween(120))
            closing = true
        } catch (e: CancellationException) {
            // 1.242：回弹不能走 animateTo —— 被取消时在 NonCancellable 里直接置位，避免残留右移
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                progress.snapTo(1f)
            }
            throw e
        }
    }

    Box(Modifier.fillMaxSize().zIndex(2f)) {
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = (1f - progress.value) * size.width }
                .background(MaterialTheme.colorScheme.background)
                .tapGuard(),
        ) {
            CenteredTopBar(
                title = "自定义事项",
                onBack = { if (!anyChildOpen && !closing) closing = true },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 120.dp),
            ) {
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    CustomSettingRow(
                        icon = HupuIcons.Tune,
                        title = "首页频道自定义",
                        subtitle = "自定义首页顶部横滑条",
                        onClick = { if (!anyChildOpen) topicPickerEpoch++ },
                    )
                    CustomSettingRow(
                        icon = HupuIcons.RankingList,
                        title = "专区频道自定义",
                        subtitle = "自定义专区页横滑条类别",
                        onClick = { if (!anyChildOpen) zonePickerEpoch++ },
                    )
                    CustomSettingRow(
                        icon = HupuIcons.StarRate,
                        title = "评分频道自定义",
                        subtitle = "自定义评分页横滑条项目",
                        onClick = { if (!anyChildOpen) scorePickerEpoch++ },
                    )
                    // 1.380: 热帖来源版块（指定首页「热帖」只聚合哪些池子版块；未自定义=全部）
                    CustomSettingRow(
                        icon = HupuIcons.Globe,
                        title = "热帖来源版块",
                        subtitle = "首页热帖只聚合勾选的版块",
                        onClick = { if (!anyChildOpen) hotBoardsPickerEpoch++ },
                    )
                }
            }
        }

        // ---------- 子页（各自管理自己的 SecondaryPage 计数与返回手势） ----------
        if (topicPickerEpoch > 0) {
            androidx.compose.runtime.key(topicPickerEpoch) {
                TopicPickerPage(onClose = { topicPickerEpoch = 0 })
            }
        }
        if (zonePickerEpoch > 0) {
            androidx.compose.runtime.key(zonePickerEpoch) {
                ZonePickerPage(onClose = { zonePickerEpoch = 0 })
            }
        }
        if (scorePickerEpoch > 0) {
            androidx.compose.runtime.key(scorePickerEpoch) {
                ScorePickerPage(onClose = { scorePickerEpoch = 0 })
            }
        }
        if (hotBoardsPickerEpoch > 0) {
            androidx.compose.runtime.key(hotBoardsPickerEpoch) {
                HotBoardsPickerPage(onClose = { hotBoardsPickerEpoch = 0 })
            }
        }
    }
}

/** 设置行：图标 + 标题/副标题 + 右箭头（与「我的」页 SettingRow 同款） */
@Composable
private fun CustomSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
