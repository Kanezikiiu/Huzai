package com.java.myapplication.ui.pages

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.java.myapplication.ui.components.animateChipCenterTo
import com.java.myapplication.ui.glass.FrostedHeaderLayout
import com.java.myapplication.ui.theme.isAppDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.java.myapplication.ui.glass.LiquidButton
import com.java.myapplication.ui.glass.LiquidGlassDialog
import com.java.myapplication.ui.glass.buttonBorder
import com.java.myapplication.ui.glass.buttonFill
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.java.myapplication.ui.components.huzaiFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.java.myapplication.data.HupuCategory
import com.java.myapplication.data.HupuFilter
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.data.HupuRepository
import com.java.myapplication.data.HupuSearchItem
import com.java.myapplication.data.HupuTopicInfo
import com.java.myapplication.data.SEARCH_SORTS
import com.java.myapplication.ui.components.Chip
import com.java.myapplication.ui.components.TabSlideContent
import com.java.myapplication.ui.components.chipGlassFill
import com.java.myapplication.ui.components.chipGlassBorder
import com.java.myapplication.ui.components.rememberTabSwipeState
import com.java.myapplication.ui.components.tabSwipeSwitch
import com.java.myapplication.ui.components.ErrorRetry
import com.java.myapplication.ui.components.HuzaiHalfSheet
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.formatCount
import com.java.myapplication.ui.components.normalizeCover
import com.java.myapplication.ui.components.thumbnailUrl
import com.java.myapplication.ui.components.tapGuard
import kotlinx.coroutines.launch
import com.java.myapplication.ui.components.LiquidBackButton
import com.java.myapplication.ui.components.LiquidIconButton
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.components.chipBarClip

/**
 * 搜索页（盖入式二级页，桌面版搜索通道）：
 * - 历史记录条（横滑、可单条删、可清空）
 * - 排序 chips（六种）+ 专区过滤（大类下拉，可后加）
 * - 结果流：FeedList 风格卡片，无限滚动翻页
 * - 点击结果 → 帖子详情（由父页面接 ThreadDetailOverlay）
 */
@Composable
fun SearchPage(
    onOpenThread: (HupuSearchItem) -> Unit,
    onClose: () -> Unit,
) {
    val repo = remember { HupuRepository() }
    val scope = rememberCoroutineScope()
    // 1.223g: 回车提交后收键盘用
    val keyboard = LocalSoftwareKeyboardController.current
    // 1.191: 记录层——供 Liquid Glass 弹窗采样背后像素（挂在内容层上，弹窗在其后）
    // 1.191: 先铺一层不透明页面底色再画内容——与 ThreadDetailPage 的
    // actionBackdrop 同一套做法。记录层若透明，卡片会显得「非常透明」
    val dialogBg = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop {
        drawRect(dialogBg)
        drawContent()
    }

    var query by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf<String?>(null) } // 已提交的查询（null=未搜索）
    var sortby by remember { mutableStateOf("general") }
    var topicId by remember { mutableStateOf<String?>(null) }
    // 专区筛选状态
    var forumPickerOpen by remember { mutableStateOf(false) }
    var categories by remember { mutableStateOf<List<HupuCategory>>(emptyList()) }
    var categoriesLoaded by remember { mutableStateOf(false) }
    // 首次打开选择器时拉取专区树（缓存秒开，无需 loading 态）
    LaunchedEffect(forumPickerOpen) {
        if (forumPickerOpen && !categoriesLoaded) {
            val c = repo.categories()
            if (c.isNotEmpty()) {
                categories = c
                categoriesLoaded = true
            }
        }
    }

    // 1.383：排序切换过场 + 左右滑动切换排序
    // · sortby = 目标排序（chip 高亮 / TabSlideContent targetState），切换排序时**不清结果**：
    //   旧页拿自己缓存的那份结果退场，新页未加载先显示加载态；
    // · 过场落定（或拖动补完立即落定）后 onSettled 再发第 1 页请求 —— 同首页/评分「先过场、后加载」；
    // · sortResults 按排序 key 各缓存一份，切回已看过的排序直接显示，不重复请求；
    // · searchGen = 新查询 / 换专区代次：旧条件在途请求回来发现代次不符直接丢弃。
    var sortResults by remember { mutableStateOf<Map<String, SearchSortResult>>(emptyMap()) }
    var searchGen by remember { mutableIntStateOf(0) }
    var searched by remember { mutableStateOf(false) }     // 是否至少搜过一次（区分初始态）
    val searchSwipeState = rememberTabSwipeState()
    // 1.191: 「清空搜索历史」确认弹窗状态（从 HistoryPanel 上提到页面级——
    // 弹窗必须画在页面根 Box 里内容层之后的兄弟位置，毛玻璃才采得到页面像素）
    var clearHistoryAsk by remember { mutableStateOf(false) }
    var clearHistoryCount by remember { mutableIntStateOf(0) }

    // 盖入动画（TopicPickerPage 同款）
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
    // 系统返回手势：预测性返回（单一 handler 内部分流——多个 handler 共存时后组合者
    // 永远优先，会把预测性动画整个吞掉，因此本组件只允许这一个 handler）。
    // - 专区选择器打开：ModalBottomSheet 自带 onDismissRequest 消费返回，这里吞掉避免双消费
    // - 退场动画播放中：吞掉手势（防止漏到系统直接退出应用）
    // - 其余：页面跟随手指实时滑出（progress: 0→1 跟手），松手未过阈值弹回、过阈值退出
    PredictiveBackHandler { events ->
        if (closing || forumPickerOpen) {
            events.collect { } // 吞掉
            return@PredictiveBackHandler
        }
        try {
            events.collect { event ->
                // 手势进度实时驱动盖出动画（页面跟手右滑）
                progress.snapTo(1f - event.progress)
            }
            // 越过系统提交阈值 → 播完剩余动画并退出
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

    /** 1.383：按指定排序拉第 1 页（仅当该排序还没有缓存/正在加载时；force 用于失败重试） */
    fun loadSortFirstPage(sortKey: String, force: Boolean = false) {
        val q = activeQuery ?: return
        val existing = sortResults[sortKey]
        if (!force && existing != null && (existing.loading || existing.loaded || existing.failed)) return
        val gen = searchGen
        sortResults = sortResults + (sortKey to SearchSortResult(loading = true))
        scope.launch {
            val p = repo.search(q, topicId, sortKey, 1)
            // 查询/专区已换 → 旧条件的结果直接丢弃
            if (gen != searchGen) return@launch
            val next = if (p != null) {
                SearchSortResult(
                    items = p.items,
                    page = p.page,
                    totalPages = p.totalPages,
                    loaded = true,
                )
            } else {
                SearchSortResult(loaded = true, failed = true)
            }
            sortResults = sortResults + (sortKey to next)
        }
    }

    fun submit(q: String) {
        val qq = q.trim()
        if (qq.isEmpty()) return
        query = qq
        activeQuery = qq
        searched = true
        HupuPrefs.addSearchHistory(qq)
        searchGen++
        sortResults = emptyMap()
        // 新查询/换专区：沿用当前选中的排序，立即加载（不是切换排序，无需等过场）
        loadSortFirstPage(sortby)
    }

    fun loadMore(sortKey: String) {
        val q = activeQuery ?: return
        val cur = sortResults[sortKey] ?: return
        if (cur.loadingMore || cur.loading || cur.failed || !cur.loaded) return
        if (cur.page >= cur.totalPages) return
        val gen = searchGen
        sortResults = sortResults + (sortKey to cur.copy(loadingMore = true))
        scope.launch {
            val p = repo.search(q, topicId, sortKey, cur.page + 1)
            if (gen != searchGen) return@launch
            val latest = sortResults[sortKey] ?: return@launch
            val next = if (p != null) {
                latest.copy(
                    items = (latest.items + p.items).distinctBy { it.tid },
                    page = p.page,
                    totalPages = p.totalPages,
                    loadingMore = false,
                )
            } else {
                latest.copy(loadingMore = false)
            }
            sortResults = sortResults + (sortKey to next)
        }
    }

    fun changeSort(newSort: String) {
        // 1.383：只改目标（chip 高亮 + 过场方向）；结果加载交给 TabSlideContent 的 onSettled
        if (sortby == newSort || activeQuery == null) return
        sortby = newSort
    }

    /** 1.383：搜索结果左右滑动切换排序（沿 SEARCH_SORTS 顺序，到头不越界） */
    fun swipeSort(delta: Int) {
        if (activeQuery == null) return
        val cur = SEARCH_SORTS.indexOfFirst { it.key == sortby }
        if (cur < 0) return
        val ni = cur + delta
        if (ni !in SEARCH_SORTS.indices) return
        changeSort(SEARCH_SORTS[ni].key)
    }

    /** 切换专区筛选（null=所有专区），立即重搜第 1 页 */
    fun changeForum(newTopicId: String?) {
        if (topicId == newTopicId) return
        val cur = activeQuery ?: return
        topicId = newTopicId
        submit(cur)
    }

    Box(
        Modifier
            .fillMaxSize()
            .zIndex(2f)
            .graphicsLayer { translationX = (1f - progress.value) * size.width }
            .background(MaterialTheme.colorScheme.background)
            // 穿透守卫：排序条空隙/空白点击不落穿到下层页面
            .tapGuard(),
    ) {
        // 1.198：顶栏浮空（可选效果，默认关；关闭时退回原有观感）
        FrostedHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            header = {

            SearchHeader(query, query.isNotBlank(), { query = it }, { submit(query); keyboard?.hide() }, { closing = true })

            // 筛选条：专区按钮 + 排序条（已搜索才显示）
            val dark = isAppDarkTheme()
            if (searched) {
                // 1.192c: 补「选中项居中」便捷特性。
                // 序号 0 是「专区」按钮，排序项从 1 开始；选第 1 个排序项时回到最左，
                // 避免把唯一入口「专区」按钮挤出屏幕左侧。
                val filterBarState = rememberLazyListState()
                val sortSelIdx = 1 + SEARCH_SORTS.indexOfFirst { it.key == sortby }
                LaunchedEffect(sortby) {
                    if (sortSelIdx >= 1) {
                        if (sortSelIdx <= 1) filterBarState.animateScrollToItem(0)
                        else filterBarState.animateChipCenterTo(sortSelIdx)
                    }
                }
                LazyRow(
                    state = filterBarState,
                    modifier = Modifier
                        .fillMaxWidth()
                        // 1.197：裁剪边界退到 8dp，给首个/末个 chip 的浮起阴影留空间（内容仍从 16dp 起）
                        .chipBarClip()
                        .padding(top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 专区筛选按钮（与排序 chips 同行，不再单独成行）
                    item {
                        val allTopicsFlat = remember(categories) {
                        categories.flatMap { it.topics }.distinctBy { it.topicId }
                    }
                    val selectedForumName = if (topicId == null) "所有专区"
                        else allTopicsFlat.firstOrNull { it.topicId == topicId }?.name ?: "所有专区"
                    val forumActive = topicId != null
                    val forumTint =
                        if (forumActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            // 1.192c: 材质升级为与顶部玻璃胶囊同源（扁平半透明 + 极淡描边）
                            // 1.198g：与横滑条同源 —— 开启渐进模糊时用「底色上合成的不透明色」
                            .background(chipGlassFill(dark, forumActive))
                            .border(0.6.dp, chipGlassBorder(dark, forumActive), RoundedCornerShape(50))
                            .clickable { forumPickerOpen = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            selectedForumName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = forumTint,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "选择专区",
                            tint = forumTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    }
                    items(SEARCH_SORTS, key = { it.key }) { s ->
                        Chip(text = s.title, selected = sortby == s.key) { changeSort(s.key) }
                    }
                }
            }

            },
        ) { topInset ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        // 1.383：结果区左右滑动切换排序（仅已搜索后启用；历史/输入态不拦截横滑）
                        .then(
                            if (activeQuery != null) Modifier.tabSwipeSwitch(
                                onPrevious = { swipeSort(-1) },
                                onNext = { swipeSort(1) },
                                state = searchSwipeState,
                            ) else Modifier
                        ),
                ) {
                    // 1.383：排序切换「页面左移右移」过场（与首页频道/专区大类/评分频道同款组件）
                    TabSlideContent(
                        targetState = sortby,
                        tabIndex = { s -> SEARCH_SORTS.indexOfFirst { it.key == s }.coerceAtLeast(0) },
                        modifier = Modifier.fillMaxSize(),
                        swipeState = searchSwipeState,
                        pageStates = SEARCH_SORTS.map { it.key },
                        onSettled = { sort ->
                            // 点击：260ms 过场落定后；拖动：补完立即落定 → 目标排序没结果才发请求
                            if (activeQuery != null && sortResults[sort] == null) {
                                loadSortFirstPage(sort)
                            }
                        },
                    ) { sort ->
                        if (activeQuery == null) {
                            HistoryPanel(
                                onPick = { submit(it) },
                                onClearAsk = {
                                    clearHistoryCount = HupuPrefs.loadSearchHistory().size
                                    clearHistoryAsk = true
                                },
                                // 1.198：浮空顶栏时从栏下开始
                                modifier = Modifier.fillMaxSize().padding(top = topInset),
                            )
                        } else {
                            val st = sortResults[sort]
                            when {
                                st == null || st.loading || (!st.loaded && !st.failed) ->
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                st.failed -> ErrorRetry { loadSortFirstPage(sort, force = true) }
                                st.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("没有找到相关帖子", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                else -> SearchResults(
                                    items = st.items,
                                    canLoadMore = st.page < st.totalPages,
                                    loadingMore = st.loadingMore,
                                    onLoadMore = { loadMore(sort) },
                                    topInset = topInset,
                                    onOpen = { onOpenThread(it) },
                                )
                            }
                        }
                    }
                }
        }

        // 专区筛选：半屏弹出菜单（自研面板；状态挂在页面，退场动画播完才自然消失）
        ForumPickerSheet(
            visible = forumPickerOpen,
            categories = categories,
            selectedTopicId = topicId,
            onSelect = { changeForum(it); forumPickerOpen = false },
            onDismiss = { forumPickerOpen = false },
        )
        // 1.191: 清空搜索历史确认弹窗（Liquid Glass 同款外观 + Q 弹出入场）
        if (clearHistoryAsk) {
            LiquidGlassDialog(
                backdrop = backdrop,
                title = "清空搜索历史",
                message = "将删除全部 ${clearHistoryCount} 条搜索历史，此操作不可恢复。",
                confirmText = "清空",
                dismissText = "取消",
                onConfirm = { HupuPrefs.clearSearchHistory() },
                onDismiss = { clearHistoryAsk = false },
            )
        }
    }
}
/** 1.383：单个排序的搜索结果缓存（新查询/换专区时整表清空；各排序独立记录分页与失败态） */
private data class SearchSortResult(
    val items: List<HupuSearchItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 0,
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val loadingMore: Boolean = false,
)

/** 顶栏：返回 + 输入框 + 搜索按钮 */
@Composable
private fun SearchHeader(
    query: String,
    hasText: Boolean,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidBackButton(onClick = { onBack() })
        Spacer(Modifier.width(8.dp))
        // 1.223b：去掉右侧「搜索」按钮（搜索改由键盘回车 / 输入法搜索键触发）。
        // 输入框改用 BasicTextField —— 高度收成 44dp（M3 OutlinedTextField 固定 56dp 太厚），
        // 并铺满剩余宽度；配色沿用全局「无边框 + 柔和填充」，形状仍为 22dp 胶囊。
        Box(
            Modifier
                .weight(1f)
                .height(44.dp)
                // 1.223b: 搜索框补悬浮感——与返回键同源、同款落影（同 elevation / 同配色）
                .liquidElevation(RoundedCornerShape(22.dp), isAppDarkTheme())
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("搜索虎扑帖子", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onChange,
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (hasText) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable { onChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "清空",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 历史记录面板：标题 + 清空 + 横滑条目（点按搜、长按删）
 * 1.63 修复：移除双重 statusBarsPadding（SearchHeader 已做，面板内再叠一次把历史条
 * 硬推下一个状态栏高度——1.54 修间距时未察觉此层，故「修过但没修好」）
 */
@Composable
private fun HistoryPanel(
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClearAsk: () -> Unit,
) {
    var historyTick by remember { mutableIntStateOf(0) }
    val history = remember(historyTick, HupuPrefs.searchHistoryVersion) { HupuPrefs.loadSearchHistory() }
    val dark = isAppDarkTheme()
    Column(modifier.padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(4.dp))
        if (history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "输入关键词，搜索虎扑全站帖子",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("搜索历史", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.weight(1f))
                // 1.223：升级为与返回键同源的液态玻璃按钮（同款落影 + 按压手感）
                LiquidIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = "清空历史",
                    onClick = onClearAsk,
                    iconSize = 18.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            // 1.192i: 搜索历史改**多行自适应换行**（这一页除搜索框外就是它，空间足够）；
            // 单条限宽，避免超长关键词把整行顶出屏幕
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                history.forEach { h ->
                    // 1.192h: 「搜索历史条目」是按钮语义（点击执行一次搜索）→ LiquidButton
                    LiquidButton(
                        onClick = { onPick(h) },
                        modifier = Modifier.widthIn(max = 260.dp),
                        shape = RoundedCornerShape(50),
                        fill = buttonFill(dark),
                        border = buttonBorder(dark),
                        // 1.192i: 稍微增大（32 → 36dp，内边距 12 → 14，字 13 → 14sp）
                        height = 36.dp,
                        contentPadding = 14.dp,
                        arrangement = Arrangement.Start,
                    ) {
                        Text(h, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { HupuPrefs.removeSearchHistory(h); historyTick++ },
                        )
                    }
                }
            }
        }
    }
}

/** 搜索结果流（FeedList 风格 + 无限滚动） */
@Composable
private fun SearchResults(
    items: List<HupuSearchItem>,
    canLoadMore: Boolean,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
    /** 1.198：浮空顶栏时的顶部内边距（关闭该效果时为 0，布局不变） */
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
    onOpen: (HupuSearchItem) -> Unit,
) {
    val listState = rememberLazyListState()
    // 浏览流关键词过滤：标题/分区命中 → 搜索结果不显示
    val filteredItems = remember(items, HupuPrefs.filterVersion) {
        val kw = HupuPrefs.loadFilterKeywords()
        if (kw.isEmpty) items
        else items.filterNot { t -> HupuFilter.blockedThread(t.title, t.forumName, kw) }
    }
    val shouldLoadMore by remember(filteredItems, canLoadMore, loadingMore) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            canLoadMore && !loadingMore && last >= listState.layoutInfo.totalItemsCount - 5
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp + topInset, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(filteredItems, key = { it.tid }) { it ->
            SearchItemRow(it, onOpen)
        }
        if (canLoadMore) {
            item(key = "search-more") {
                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}

/** 一条搜索结果（左文右图） */
@Composable
private fun SearchItemRow(it: HupuSearchItem, onOpen: (HupuSearchItem) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onOpen(it) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                it.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (it.desc.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    it.desc,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(it.forumName, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(10.dp))
                Text("${formatCount(it.replies)} 回复", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (it.addTimeDisplay.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Text(it.addTimeDisplay, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        normalizeCover(it.picture)?.let { pic ->
            AsyncImage(
                // 1.190: 100×76dp 小图位走 CDN 缩略图，避免下原图
                model = thumbnailUrl(pic, 320),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 100.dp, height = 76.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        }
    }
}

// ---------- 专区筛选（半屏弹出菜单） ----------

/**
 * 专区选择器（自研半屏面板）：
 * - 1.182: 固定 72% 屏高、完整展开
 * - 1.224f: 由 ModalBottomSheet 改为自研半屏面板（性能）
 * - 顶部「所有专区」恢复全站搜索；大类 chips 过滤；搜索框过滤版块名
 */
@Composable
private fun ForumPickerSheet(
    visible: Boolean,
    categories: List<HupuCategory>,
    selectedTopicId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCate by remember { mutableStateOf<String?>(null) }
    // 1.192k: 大类 chips 条补「选中项居中」便捷特性（与三大页顶部横滑条同一套）。
    // 序号 0 是「全部」，大类从 1 开始。
    val cateBarState = rememberLazyListState()
    val cateSelIdx =
        if (selectedCate == null) 0 else 1 + categories.indexOfFirst { it.cateId == selectedCate }
    LaunchedEffect(cateSelIdx) {
        if (cateSelIdx >= 0) cateBarState.animateChipCenterTo(cateSelIdx)
    }

    // 版块全集（跨大类去重）
    val allTopics = remember(categories) { categories.flatMap { it.topics }.distinctBy { it.topicId } }
    // 过滤：搜索优先于大类过滤
    val filtered = remember(allTopics, query, selectedCate, categories) {
        val base = if (selectedCate == null) allTopics
        else categories.firstOrNull { it.cateId == selectedCate }?.topics ?: allTopics
        if (query.isBlank()) base.distinctBy { it.topicId }
        else allTopics.filter { it.name.contains(query.trim(), ignoreCase = true) }.distinctBy { it.topicId }
    }

    HuzaiHalfSheet(visible = visible, onDismiss = onDismiss, fraction = 0.72f) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            // 标题
            Text(
                "选择专区",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            // 「所有专区」行（null 筛选 = 全站）
            val allSelected = selectedTopicId == null
            // 1.192k: 与下方搜索框对齐 —— 左右边距 12 → 16（此前比搜索框宽 8dp），
            // 圆角 12 → 22（与搜索框的 shape 保持一致）
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onSelect(null) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "所有专区",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                if (allSelected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
            // 搜索框
            OutlinedTextField(
                colors = huzaiFieldColors(container = false),
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                placeholder = { Text("搜索版块", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
            )
            // 大类 chips
            LazyRow(
                state = cateBarState,
                modifier = Modifier
                    .fillMaxWidth()
                    // 1.197：裁剪边界退到 8dp，给首个/末个 chip 的浮起阴影留空间（内容仍从 16dp 起）
                    .chipBarClip()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "cate-all") {
                    Chip(text = "全部", selected = selectedCate == null) { selectedCate = null }
                }
                items(categories, key = { it.cateId }) { c ->
                    Chip(text = c.name, selected = selectedCate == c.cateId) {
                        selectedCate = if (selectedCate == c.cateId) null else c.cateId
                    }
                }
            }
            // 版块列表（选择即关闭并重搜）
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                if (categories.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                items(filtered, key = { it.topicId }) { t ->
                    val isSelected = t.topicId == selectedTopicId
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(t.topicId) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            t.name,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            // 1.192l: 文本直接吃满剩余宽度，对勾才贴右。
                            // 此前是 weight(1f, fill = false) + 后面一个 weight(1f) 的 Spacer：
                            // 两个 weight 各分到一半剩余宽度，而 Text 因 fill = false 只占内容宽度，
                            // 没用掉的配额不会重新分配 → 对勾落在约 70% 处（看着「在中间」）。
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
