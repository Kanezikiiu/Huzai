package com.java.myapplication.ui.pages
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import com.java.myapplication.ui.theme.isAppDarkTheme
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.java.myapplication.ui.glass.LiquidGlassDialog
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.topBarGlassBorder
import com.java.myapplication.ui.glass.topBarGlassSurface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.HupuMatchApi
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.ui.components.FixedChannelRow
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.LiquidBackButton
import com.java.myapplication.ui.components.LiquidIconButton
import androidx.compose.foundation.layout.PaddingValues
import com.java.myapplication.ui.components.chipBarClip

/**
 * 评分频道自定义页（盖入式二级页）：与主页频道自定义同构。
 * - 顶部已选条：长按拖拽排序 / 点按移除（保存顺序即横滑条顺序）
 * - 下方全量网格：点按增删（选中高亮）
 * - 「虎扑评分」固定显示不参与配置；保存实时持久化 + 版本号驱动评分页刷新
 */
@Composable
fun ScorePickerPage(onClose: () -> Unit) {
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
            // 动画会被取消，progress 永久停在 0.99x → translationX 残留几个像素的右移，
            // 左侧露出下层白底、内容看着不居中。这里在 NonCancellable 里直接置位。
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                progress.snapTo(1f)
            }
            throw e
        }
    }
    val games = HupuMatchApi.GAMES
    val nameById = remember(games) { games.associate { it.first to it.second } }
    // 已选频道（有序 id 列表，保存顺序 = 评分页横滑条顺序）。
    // 未配置过 → 默认全选（与评分页「未配置=全量」语义一致）；首次交互即写入自定义
    var selected by remember {
        mutableStateOf(
            if (HupuPrefs.hasCustomScoreGames()) HupuPrefs.loadScoreGames()
            else HupuMatchApi.GAMES.map { it.first }
        )
    }
    // 1.192: 「虎扑评分」固定频道的隐藏开关——恒保证「虎扑评分 + 已选赛事」≥ 1 个 tab
    var commonHidden by remember { mutableStateOf(HupuPrefs.isScoreCommonHidden()) }
    // 1.192: 同上——开关已关时永远可开；开着时只有还有别的赛事才能关
    val canHideCommon = commonHidden || selected.isNotEmpty()
    val onlyOneLeft = commonHidden && selected.size == 1
    // 1.192: 自愈——「虎扑评分隐藏 + 一个赛事都没有」是非法态（评分页会兜底显示它，
    // 于是开关显示关闭、页面却仍有虎扑评分）。这里恢复成「显示虎扑评分」。
    LaunchedEffect(Unit) {
        if (commonHidden && selected.isEmpty()) {
            commonHidden = false
            HupuPrefs.setScoreCommonHidden(false)
        }
    }
    fun toggle(id: String) {
        // 1.192: 虎扑评分已隐藏时，不允许取消最后一个赛事（否则评分页会出现 0 个 tab）
        if (commonHidden && selected.size == 1 && id in selected) return
        if (id in selected) {
            val next = selected.filterNot { it == id }
            selected = next
            HupuPrefs.saveScoreGames(next)
        } else if (selected.size < HupuPrefs.MAX_SCORE_GAMES) {
            val next = selected + id
            selected = next
            HupuPrefs.saveScoreGames(next)
        }
    }
    fun remove(id: String) {
        // 1.192: 同上——虎扑评分已隐藏时，最后一个赛事不可移除
        if (commonHidden && selected.size == 1) return
        val next = selected.filterNot { it == id }
        selected = next
        HupuPrefs.saveScoreGames(next)
    }
    fun reorder(newIds: List<String>) {
        selected = newIds
        HupuPrefs.saveScoreGames(newIds)
    }
    var resetAsk by remember { mutableStateOf(false) }
    // 1.191: 记录层——供 Liquid Glass 弹窗采样背后像素（挂在内容层上，弹窗在其后）
    // 1.191: 先铺一层不透明页面底色再画内容——与 ThreadDetailPage 的
    // actionBackdrop 同一套做法。记录层若透明，卡片会显得「非常透明」
    val dialogBg = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop {
        drawRect(dialogBg)
        drawContent()
    }
    fun resetDefault() {
        // 1.192: 「重置」= 清空所有已添加的赛事频道，只保留「虎扑评分」。
        // 同首页：写空列表（而非删 key），避免被当成「未配置」而回退到全量赛事。
        HupuPrefs.saveScoreGames(emptyList())
        selected = emptyList()
        if (commonHidden) {
            commonHidden = false
            HupuPrefs.setScoreCommonHidden(false)
        }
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
            // 顶栏：返回 + 标题 + 计数 + 恢复默认（与主页频道自定义同款）
            CenteredTopBar(
                title = "自定义评分频道",
                onBack = { closing = true },
                actions = {
                    Text(
                        "${selected.size}/${HupuPrefs.MAX_SCORE_GAMES}",
                        fontSize = 14.sp,
                        color = if (selected.size >= HupuPrefs.MAX_SCORE_GAMES) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    // 1.223: 升级为与返回键同源的液态玻璃按钮（同款落影 + 按压手感）
                    LiquidIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重置频道",
                        onClick = { resetAsk = true },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            // 1.192: 「虎扑评分」固定频道开关（不参与排序）
            FixedChannelRow(
                name = "虎扑评分",
                subtitle = if (canHideCommon) "评分页默认内容流 · 不参与排序" else "至少保留一个频道",
                checked = !commonHidden,
                enabled = canHideCommon,
            ) { on ->
                // on = 开关的新状态（true=显示虎扑评分）；存的是「是否隐藏」，需取反
                commonHidden = !on
                HupuPrefs.setScoreCommonHidden(!on)
            }
            // 已选条（长按拖动排序 / 点按移除）
            if (selected.isEmpty()) {
                Text(
                    "还没有选择频道，从下方勾选吧",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            } else {
                ScoreSelectedBar(
                    selected = selected,
                    names = nameById,
                    onReorder = ::reorder,
                    onRemove = ::remove,
                    removable = !onlyOneLeft,
                )
            }
            Text(
                "长按拖动排序 · 点按移除",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
            )
            // 1.187: 全部项目改为自适应 chip 流（FlowRow），与「浏览流关键词」同款形态。
            // 旧版固定 3 列等宽胶囊有两个毛病：
            //   ① 名称 2~4 字宽窄不一（英超 / 网球 vs 王者荣耀），等宽格子里短名大量留白；
            //   ② 勾选时在胶囊内插入 16dp 对勾 → 文字被挤位移，并引发整行重排。
            // 现在 chip 宽度由文字决定，选中态只用「实心填充 + 白字」表达（不再插入对勾），
            // 因此点击选中 / 取消时 chip 尺寸恒定：不位移、不重排，只有颜色变化。
            val dark = isAppDarkTheme()
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    games.forEach { (id, name) ->
                        val checked = id in selected
                        // 1.192: 仅剩它一个 tab 时锁定（不可取消）
                        val locked = onlyOneLeft && checked
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                // 1.192c: 材质升级为与顶部玻璃胶囊同源（选中=近实心磨砂 + 主题色文字；
                                // 未选=极淡半透明；宽度仍由文字决定 → 点击不位移、不重排）
                                .background(
                                    when {
                                        !checked -> if (dark) Color.White.copy(0.075f) else Color.Black.copy(0.045f)
                                        locked -> if (dark) Color.White.copy(0.05f) else Color.Black.copy(0.03f)
                                        else -> if (dark) Color(0xFF2E2E30).copy(0.94f) else Color.White.copy(0.92f)
                                    }
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = when {
                                        locked -> if (dark) Color.White.copy(0.04f) else Color.Black.copy(0.02f)
                                        checked -> if (dark) Color.White.copy(0.10f) else Color.Black.copy(0.05f)
                                        else -> if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.03f)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                )
                                .clickable(enabled = !locked) { toggle(id) }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                name,
                                fontSize = 13.sp,
                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    locked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    checked -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
                // 底部留白（等价于旧网格 contentPadding 的 bottom = 140.dp）
                Spacer(Modifier.height(140.dp))
            }
        }
        // 1.191: 清空评分频道确认弹窗（Liquid Glass 同款外观 + Q 弹出入场）
        // 放在根 Box 内、内容层之后（兄弟顺序在记录层之后）——毛玻璃才能采到页面像素
        if (resetAsk) {
            LiquidGlassDialog(
                backdrop = backdrop,
                title = "重置评分频道",
                message = "将清空所有已添加的赛事频道，只保留「虎扑评分」。此操作不可恢复。",
                confirmText = "重置",
                dismissText = "取消",
                onConfirm = { resetDefault() },
                onDismiss = { resetAsk = false },
            )
        }
    }
}
/** 评分频道已选条：长按拖拽排序（跨位交换式），点按移除（复刻主页 SelectedBar） */
@Composable
private fun ScoreSelectedBar(
    selected: List<String>,
    names: Map<String, String>,
    onReorder: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    /** 1.192: 仅剩它一个 tab 时置灰移除（避免 0 个 tab） */
    removable: Boolean = true,
) {
    val listState = rememberLazyListState()
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    val currentList by rememberUpdatedState(selected)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val dark = isAppDarkTheme()
    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            // 1.197：裁剪边界退到 8dp，给首个/末个 chip 的浮起阴影留空间（内容仍从 16dp 起）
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
        itemsIndexed(selected, key = { _, id -> id }) { index, id ->
            val dragging = index == draggingIndex
            val shape = RoundedCornerShape(999.dp)
            // 1.415：玻璃 Tab 材质（与首页 / 评分频道条同源）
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
                        .clickable(enabled = removable) { onRemove(id) }
                        .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        names[id] ?: id,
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
