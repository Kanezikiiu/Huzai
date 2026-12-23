package com.java.myapplication.ui.pages

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.java.myapplication.data.HupuCategory
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.data.HupuRepository
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.ErrorRetry
import com.java.myapplication.ui.components.HupuIcons
import com.java.myapplication.ui.components.LiquidIconButton
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.chipBarClip
import com.java.myapplication.ui.components.normalizeCover
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.glass.LiquidGlassDialog
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.topBarGlassBorder
import com.java.myapplication.ui.glass.topBarGlassSurface
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * 1.377：专区频道自定义页（盖入式二级页，参考首页/评分频道自定义页）。
 *
 * - 「收藏专区」不参与自定义：有收藏时专区页始终固定在第 1 位（这里只做说明，不可开关/排序）。
 * - 已选条：长按拖动排序 / 点按移除（至少保留 1 个类别，最后一个锁定不可移除）。
 * - 下方全量列表：点按开启 / 关闭；保存实时持久化 + `zoneCategoriesVersion` 驱动专区页刷新。
 * - 重置：清除自定义，恢复为全部专区类别（官方顺序）。
 */
@Composable
fun ZonePickerPage(onClose: () -> Unit) {
    val repo = remember { HupuRepository() }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var loadTick by remember { mutableIntStateOf(0) }
    var all by remember { mutableStateOf<List<HupuCategory>>(emptyList()) }
    // 已选类别 id（有序，保存顺序 = 专区页横滑条顺序；不含收藏专区）
    var selected by remember { mutableStateOf<List<String>>(emptyList()) }
    var resetAsk by remember { mutableStateOf(false) }

    val progress = remember { Animatable(0f) }
    // 1.192: 计数 flag 门控——多页叠加 / 重挂载时不会多减，离开组合时兜底回收
    var pageEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        pageEntered = true
        SecondaryPage.enter()
        progress.animateTo(1f, tween(280))
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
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
            // 1.242：回弹不能走 animateTo —— 回弹途中若再发生一次返回手势/其它挂起操作，
            // 动画会被取消，progress 永久停在 0.99x → translationX 残留几个像素的右移。
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                progress.snapTo(1f)
            }
            throw e
        }
    }

    LaunchedEffect(loadTick) {
        loading = true
        failed = false
        val list = if (loadTick == 0) repo.categories() else repo.categories(refresh = true)
        if (list.isEmpty()) {
            failed = true
        } else {
            all = list
            val existing = list.map { it.cateId }
            if (HupuPrefs.hasCustomZoneCategories()) {
                val restored = HupuPrefs.loadZoneCategories().filter { it in existing }.distinct()
                if (restored.isEmpty()) {
                    // 自定义保存的类别全部失效（或为空）→ 自愈回「全部默认」
                    HupuPrefs.clearZoneCategories()
                    selected = existing
                } else {
                    selected = restored
                }
            } else {
                selected = existing
            }
        }
        loading = false
    }

    val byId = remember(all) { all.associateBy { it.cateId } }

    fun toggle(id: String) {
        val cur = selected
        if (id in cur) {
            // 至少保留一个类别（收藏专区不参与自定义、可能不存在，不能把它当唯一兜底）
            if (cur.size <= 1) return
            val next = cur.filterNot { it == id }
            selected = next
            HupuPrefs.saveZoneCategories(next)
        } else {
            val next = cur + id
            selected = next
            HupuPrefs.saveZoneCategories(next)
        }
    }

    fun remove(id: String) {
        if (selected.size <= 1) return
        val next = selected.filterNot { it == id }
        selected = next
        HupuPrefs.saveZoneCategories(next)
    }

    fun reorder(newIds: List<String>) {
        selected = newIds
        HupuPrefs.saveZoneCategories(newIds)
    }

    fun resetDefault() {
        // 1.377: 重置 = 清除自定义 → 全部类别、官方顺序（不像首页/评分那样清空，因为专区没有默认常驻的可自定义 tab）
        HupuPrefs.clearZoneCategories()
        selected = all.map { it.cateId }
    }

    val onlyOneLeft = selected.size <= 1

    // 1.191: 记录层——供 Liquid Glass 弹窗采样背后像素（挂在内容层上，弹窗在其后）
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
            // 顶栏：返回 + 标题 + 计数 + 重置（与首页/评分频道自定义同款）
            CenteredTopBar(
                title = "自定义专区频道",
                onBack = { closing = true },
                actions = {
                    if (!loading && !failed) {
                        Text(
                            "${selected.size}/${all.size}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    LiquidIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重置频道",
                        onClick = { resetAsk = true },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                failed -> ErrorRetry { loadTick++ }
                else -> {
                    // 固定项说明：收藏专区不参与自定义，默认/始终在第 1 位（有收藏时）
                    FixedFavoritesRow()
                    // 已选条（长按拖动排序 / 点按移除）
                    if (selected.isEmpty()) {
                        Text(
                            "还没有选择类别，从下方勾选吧",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    } else {
                        ZoneSelectedBar(
                            selected = selected.mapNotNull { byId[it] },
                            onReorder = { list -> reorder(list.map { it.cateId }) },
                            onRemove = { c -> remove(c.cateId) },
                            removable = !onlyOneLeft,
                        )
                    }
                    Text(
                        "长按拖动排序 · 点按移除",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    )
                    // 全量类别勾选列表
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(all, key = { it.cateId }) { c ->
                            val isSelected = c.cateId in selected
                            ZonePickRow(
                                category = c,
                                isSelected = isSelected,
                                locked = onlyOneLeft && isSelected,
                                onToggle = { toggle(c.cateId) },
                            )
                        }
                    }
                }
            }
        }
        // 重置确认弹窗（Liquid Glass 同款；放在根 Box 内、内容层之后，毛玻璃才能采到页面像素）
        if (resetAsk) {
            LiquidGlassDialog(
                backdrop = backdrop,
                title = "重置专区频道",
                message = "将清除自定义设置，恢复为全部专区类别（默认顺序）。收藏专区不参与自定义，有收藏时始终固定在第 1 位。",
                confirmText = "重置",
                dismissText = "取消",
                onConfirm = { resetDefault() },
                onDismiss = { resetAsk = false },
            )
        }
    }
}

/** 1.377：说明行 —— 收藏专区固定第 1 位，不参与自定义 */
@Composable
private fun FixedFavoritesRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "收藏专区",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "有收藏时始终固定在第 1 位 · 不参与自定义",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            HupuIcons.StarRate,
            contentDescription = "固定在第 1 位",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 专区类别勾选行：logo + 名称 + 版块数 + 选中态图标；最后一项锁定时不可取消 */
@Composable
private fun ZonePickRow(
    category: HupuCategory,
    isSelected: Boolean,
    locked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !locked) { onToggle() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = normalizeCover(category.logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                category.name,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (category.topics.isNotEmpty()) {
                Text(
                    "${category.topics.size} 个版块",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            if (isSelected) Icons.Rounded.Check else Icons.Rounded.Add,
            contentDescription = null,
            tint = when {
                locked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                isSelected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** 已选类别条：长按拖拽排序（跨位交换式），点按移除（复刻首页/评分自定义页的已选条） */
@Composable
private fun ZoneSelectedBar(
    selected: List<HupuCategory>,
    onReorder: (List<HupuCategory>) -> Unit,
    onRemove: (HupuCategory) -> Unit,
    removable: Boolean = true,
) {
    val listState = rememberLazyListState()
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val currentList by rememberUpdatedState(selected)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val dark = isAppDarkTheme()
    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .chipBarClip()
            // 1.415：总留白仍为 16dp，其中 10dp 分给每个玻璃 Tab 自身（上下各 5dp）
            .padding(vertical = 3.dp)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { off ->
                        listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { off.x.toInt() in it.offset..(it.offset + it.size) }
                            ?.let { draggingIndex = it.index }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val from = draggingIndex ?: return@detectDragGesturesAfterLongPress
                        dragOffset += amount.x
                        val info = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == from }
                            ?: return@detectDragGesturesAfterLongPress
                        val center = info.offset + info.size / 2f + dragOffset
                        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { t ->
                            t.index != from && center > t.offset && center < (t.offset + t.size)
                        } ?: return@detectDragGesturesAfterLongPress
                        val list = currentList
                        if (target.index < list.size) {
                            val mutable = list.toMutableList()
                            mutable.add(target.index, mutable.removeAt(from))
                            currentOnReorder(mutable)
                            draggingIndex = target.index
                            dragOffset = 0f
                        }
                    },
                    onDragEnd = { draggingIndex = null; dragOffset = 0f },
                    onDragCancel = { draggingIndex = null; dragOffset = 0f },
                )
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(selected, key = { _, c -> c.cateId }) { index, c ->
            val dragging = index == draggingIndex
            val shape = RoundedCornerShape(999.dp)
            // 1.415：玻璃 Tab 材质（与首页 / 专区一级频道条同源）
            Box(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationX = if (dragging) dragOffset else 0f }
                    .animateItem()
                    .padding(vertical = 5.dp),
            ) {
                Row(
                    Modifier
                        .liquidElevation(shape, dark, elevation = if (dragging) 10.dp else 5.dp)
                        .topBarGlassSurface(
                            dark = dark,
                            shape = shape,
                            tint = Color.White.copy(alpha = if (dark) 0.20f else 0.96f),
                            blurDp = 10f,
                            lensDp = 12f,
                        )
                        .clip(shape)
                        .border(0.75.dp, topBarGlassBorder(dark), shape)
                        .clickable(enabled = removable) { onRemove(c) }
                        .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = normalizeCover(c.logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(24.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        c.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "移除",
                        modifier = Modifier.size(16.dp),
                        tint = if (removable) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    )
                }
            }
        }
    }
}
