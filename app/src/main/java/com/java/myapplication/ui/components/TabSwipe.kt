package com.java.myapplication.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.java.myapplication.ui.glass.LocalTabActive
import kotlinx.coroutines.delay

/** 1.368: [Modifier.tabSwipeSwitch] 与 [TabSlideContent] 共用的一份手指拖动状态。 */
@Stable
class TabSwipeState {
    /** 拖动位移 / 屏宽。负数 = 向左拖（去后一个 Tab），正数 = 向右拖（去前一个 Tab）。 */
    var dragFraction: Float by mutableFloatStateOf(0f)

    /** 手指是否还按着。松手后由 [TabSlideContent] 负责把位移补完或弹回。 */
    var dragging: Boolean by mutableStateOf(false)

    /**
     * 1.369: 松手后要补到的位移：-1 = 补完去下一个 Tab，+1 = 补完回上一个 Tab，0 = 没过阈值、弹回 0。
     * 不再像 1.368 那样在松手瞬间就立刻 next()（那会和回弹叠成「多播一次过场」）。
     */
    internal var settleTarget: Float by mutableFloatStateOf(0f)

    /** 每次开始拖动 / 松手 / 取消时自增 → 让 [TabSlideContent] 的 settle 动画重新开始。 */
    internal var releaseTick: Int by mutableIntStateOf(0)

    /** 补完位移后真正换 Tab 的动作（由 tabSwipeSwitch 在松手时写入）。 */
    internal var pendingCommit: (() -> Unit)? = null

    /**
     * 1.369: 拖拽补完换页的「目标状态」标记（首页用它在这次换页时不打 180ms 骨架遮罩）。
     * 稍后自动清空。
     */
    internal var dragCommitTarget: Any? = null

    /**
     * 1.371: 拖拽补完换页时自增 → [TabSlideContent] 用 `key(animEpoch)` 把里面的
     * AnimatedContent 整个重建（新实例的初始 targetState 就是新状态 → 无过场、无旧页残留）。
     *
     * 1.370 曾用 contentKey 同 key 替换来消掉「上一页闪一下」，但会让 AnimatedContent
     * 内部状态错位：之后点击反方向 Tab 时过场失效（瞬间切换、旧页被盖住滑走）。
     * 改成重建实例后：本次换页无动画无残留，后续点击/滑动过场仍正常。
     */
    internal var animEpoch: Int by mutableIntStateOf(0)
}

@Composable
fun rememberTabSwipeState(): TabSwipeState = remember { TabSwipeState() }

/** 1.404：层级滑动路由 —— 指定这次拖动交给哪一级的 [TabSwipeState] 以及松手切换时执行的动作。 */
data class TabSwipeHandoff(
    val state: TabSwipeState,
    val onCommit: () -> Unit,
)

/**
 * 1.404：**多层级统一的横向拖动手势**。
 *
 * 页面同时挂着多级 `TabSlideContent`（如：分组 → 对局 → 顶层 Tab）时，不再每层各挂一个
 * `tabSwipeSwitch` 互相抢手势；改由外层这一份手势根据拖动方向调用 [resolve] 选出
 * 「当前方向上还能继续走的最深层级」：
 *  · 该层有相邻页 → 直接把拖动写入它的 [TabSwipeState]，该层内容跟手、相邻页实时预览；
 *  · 该层已到尽头 → 不产生任何阻尼，继续向上找父级（分组到尽头 → 对局 → 顶层 Tab）；
 *  · 所有层级都到尽头 → 本次拖动不产生位移（松手自然无操作）。
 */
@Composable
fun Modifier.hierarchicalTabSwipeSwitch(
    /** direction: +1 = 向左拖（下一个），-1 = 向右拖（上一个）；返回 null 表示该方向已无更高层可切 */
    resolve: (direction: Int) -> TabSwipeHandoff?,
): Modifier {
    val currentResolve by rememberUpdatedState(resolve)
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    return this.pointerInput(Unit) {
        var total = 0f
        var state: TabSwipeState? = null
        var chosenDir = 0
        var triedDir = 0
        var onCommit: (() -> Unit)? = null
        detectHorizontalDragGestures(
            onDragStart = {
                total = 0f
                state = null
                chosenDir = 0
                triedDir = 0
                onCommit = null
            },
            onDragEnd = {
                val st = state
                if (st != null) {
                    val dir = when {
                        total <= -threshold -> 1
                        total >= threshold -> -1
                        else -> 0
                    }
                    st.dragging = false
                    if (dir != 0 && dir == chosenDir) {
                        st.settleTarget = if (dir == 1) -1f else 1f
                        val commit = onCommit
                        st.pendingCommit = { commit?.invoke() }
                    } else {
                        st.settleTarget = 0f
                        st.pendingCommit = null
                    }
                    st.releaseTick++
                }
                total = 0f
                state = null
                chosenDir = 0
                triedDir = 0
                onCommit = null
            },
            onDragCancel = {
                val st = state
                if (st != null) {
                    st.dragging = false
                    st.settleTarget = 0f
                    st.pendingCommit = null
                    st.releaseTick++
                }
                total = 0f
                state = null
                chosenDir = 0
                triedDir = 0
                onCommit = null
            },
        ) { _, dragAmount ->
            total += dragAmount
            if (state == null) {
                val direction = when {
                    total < 0f -> 1
                    total > 0f -> -1
                    else -> 0
                }
                if (direction != 0 && direction != triedDir) {
                    triedDir = direction
                    val handoff = currentResolve(direction)
                    if (handoff != null) {
                        chosenDir = direction
                        onCommit = handoff.onCommit
                        state = handoff.state.also { st ->
                            st.dragging = true
                            st.dragFraction = 0f
                            st.settleTarget = 0f
                            st.pendingCommit = null
                            st.releaseTick++
                        }
                        // 若反向尝试过更高一层但失败，恢复成当前方向
                        triedDir = direction
                    }
                }
            }
            val st = state
            if (st != null && size.width > 0) {
                st.dragFraction = (total / size.width).coerceIn(-1f, 1f)
            }
        }
    }
}

/**
 * 1.186: 顶部 Tab 左右滑动切换。
 * - 只消费横向滑动：纵向滑动交给子级列表（LazyColumn / LazyVerticalGrid）滚动，两者互不干扰
 * - 拖动距离超过阈值后「松手」才触发，避免与纵向滚动、点击产生误判
 * - 仅作用于传入的容器（即单个大页面的内容区），不跨大页面
 * - 1.368: 传入 [state] 后，拖动过程会把位移比例实时写到 state，由 [TabSlideContent] 让内容跟手
 * - 1.369: 松手时不再立刻切（会和回弹叠成第二次过场），改由 [TabSlideContent] 把剩余位移补完再换页
 *
 * @param onPrevious 向右滑（内容右移）→ 上一个 Tab
 * @param onNext 向左滑 → 下一个 Tab
 * @param state 与 [TabSlideContent] 共用的拖动状态；不传则仍是原来的「松手才切」
 */
@Composable
fun Modifier.tabSwipeSwitch(
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    state: TabSwipeState? = null,
): Modifier {
    val prev by rememberUpdatedState(onPrevious)
    val next by rememberUpdatedState(onNext)
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    return this.pointerInput(Unit) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = {
                total = 0f
                state?.let {
                    it.dragging = true
                    it.dragFraction = 0f
                    it.settleTarget = 0f
                    it.pendingCommit = null
                    it.releaseTick++ // 取消上一次松手后还在跑的 settle 动画
                }
            },
            onDragEnd = {
                val dir = when {
                    total <= -threshold -> 1 // 向左滑 → 下一个 Tab
                    total >= threshold -> -1 // 向右滑 → 上一个 Tab
                    else -> 0
                }
                if (state != null) {
                    state.dragging = false
                    state.settleTarget = when (dir) { 1 -> -1f; -1 -> 1f; else -> 0f }
                    state.pendingCommit = when (dir) {
                        1 -> { { next() } }
                        -1 -> { { prev() } }
                        else -> null
                    }
                    state.releaseTick++
                } else {
                    if (dir == 1) next() else if (dir == -1) prev()
                }
                total = 0f
            },
            onDragCancel = {
                total = 0f
                state?.let {
                    it.dragging = false
                    it.settleTarget = 0f
                    it.pendingCommit = null
                    it.releaseTick++
                }
            },
        ) { _, dragAmount ->
            total += dragAmount
            if (size.width > 0) state?.dragFraction = (total / size.width).coerceIn(-1f, 1f)
        }
    }
}

/** 多 Tab 页面切换内容时的横向滑动过场时长。 */
internal const val TAB_SLIDE_MS = 260

/** 1.369: 松手后把剩余位移补完的时长。 */
private const val TAB_SETTLE_MS = 180

/** 1.373: 同位置的 Tab 切换（tabIndex 相同）走的是淡入淡出，不是整页滑动。 */
internal const val TAB_FADE_MS = 120

/** 1.372: 当前 Tab 落定后，延迟多久开始后台预取相邻 Tab（先让当前页自己的加载/动画跑完）。 */
private const val TAB_PRELOAD_DELAY_MS = 320L

/**
 * [tabSlideDirection] 的返回值：+1 = 目标在后（新页从右进、旧页向左出），-1 = 目标在前（反向），
 * 0 = 同一个位置（不滑，只做极短的淡入淡出）。
 *
 * 独立成纯函数，便于单测方向判断（避免把方向写反）。
 */
internal fun tabSlideDirection(fromIndex: Int, toIndex: Int): Int =
    when {
        toIndex > fromIndex -> 1
        toIndex < fromIndex -> -1
        else -> 0
    }

/**
 * 1.373: 点击切换时「过场走完」需要等待的时长（与 [TabSlideContent] 里 transitionSpec 的时长一一对应）：
 * 换了位置 → [TAB_SLIDE_MS]（整页左右滑动）；同位置 → [TAB_FADE_MS]（淡入淡出）。
 * 页面侧用它判断「等多久才能开始加载」——独立成纯函数便于单测锁住两者一致。
 */
internal fun tabSlideSettleDelayMs(fromIndex: Int, toIndex: Int): Long =
    if (tabSlideDirection(fromIndex, toIndex) == 0) TAB_FADE_MS.toLong() else TAB_SLIDE_MS.toLong()

/**
 * 1.393：分类面板（专区选择 / 自定义频道）左右滑动切换时的目标下标。
 *
 * 沿分类顺序移动一步，到头不循环；当前下标无效或越界时返回 null（不切换）。
 * 独立成纯函数便于单测锁住边界行为。
 */
internal fun tabSwipeTargetIndex(current: Int, delta: Int, count: Int): Int? {
    if (current !in 0 until count) return null
    val next = current + delta
    return if (next in 0 until count) next else null
}

/**
 * 1.399：**层级内局部页面切换**（用于 NBA 数据 / 足球数据页）。
 *
 * 与整页的 [TabSlideContent] 不同：
 *  · 放在可纵向滚动的普通 `Column` 里，高度随内容自适应（不要求整屏高度）；
 *  · 只对传入的这一层内容做左右滑入滑出，上层 Tab 条留在动画容器之外保持不动；
 *  · 不接收任何手势状态，纯点击触发 —— 表格自身仍可左右滑动查看列；
 *  · 高度瞬间切到新内容（不播高度弹跳），避免表格行数变化时整页上下抖动。
 */
@Composable
fun <T> TabSlideSection(
    targetState: T,
    tabIndex: (T) -> Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            val dir = tabSlideDirection(tabIndex(initialState), tabIndex(targetState))
            val base = when (dir) {
                1 -> (slideInHorizontally(tween(TAB_SLIDE_MS)) { it } + fadeIn(tween(TAB_SLIDE_MS)))
                    .togetherWith(
                        slideOutHorizontally(tween(TAB_SLIDE_MS)) { -it } + fadeOut(tween(TAB_SLIDE_MS))
                    )
                -1 -> (slideInHorizontally(tween(TAB_SLIDE_MS)) { -it } + fadeIn(tween(TAB_SLIDE_MS)))
                    .togetherWith(
                        slideOutHorizontally(tween(TAB_SLIDE_MS)) { it } + fadeOut(tween(TAB_SLIDE_MS))
                    )
                else -> fadeIn(tween(TAB_FADE_MS)).togetherWith(fadeOut(tween(TAB_FADE_MS)))
            }
            base using SizeTransform(
                clip = false,
                sizeAnimationSpec = { _, _ -> snap() },
            )
        },
        label = "tabSlideSection",
    ) { state -> content(state) }
}

/**
 * 多 Tab 页面（首页频道、专区大类、评分频道……）切换时给内容区做的「页面左移右移」过场。
 *
 * 之前 tab 选中值一变，`when(selected)` 同一帧直接换成新内容 —— 没有位移动画，观感是「瞬切」。
 * 这里用 [AnimatedContent] 把旧页和新页同时留在屏幕上：往后一个 Tab 新页从右侧滑入、旧页向左滑出
 * （往前一个 Tab 则反向）；两者都是整屏宽度的纯平移，方向跟着 Tab 的顺序自动判断。
 *
 * 1.368：传了 [swipeState] + [pageStates] 之后，手指拖动过程中：
 *  - 当前页按 [TabSwipeState.dragFraction] 实时横移（跟手）；
 *  - 相邻页从对面跟着进来（pageStates 用来拿到相邻页的 state，没有就不画邻页）；
 * 1.369：松手后的收尾：
 *  - 过了阈值 → 从松手时的位置把剩余位移补完（到 ±1 屏宽）→ 无缝换页（不重播过场）；
 *  - 没过阈值 → spring 弹回 0。
 *
 * 旧页的 content lambda 拿到的是切换前的 [targetState]（不是外层的 selected），所以退场层不会
 * 提前变成新页内容（此前 Crossfade 时代踩过这个坑）。
 *
 * @param tabIndex 把 [targetState] 映射到「在 Tab 条里的下标」；用于判断滑动方向和找相邻页。
 * @param pageStates 按 Tab 下标排好的所有页面 state（仅用于拖动态画相邻页）。
 * @param onNeighborVisible 1.370/1.372: 预加载回调。1.372 起不再在拖动露头时调用，改为
 *   当前 Tab 落定后（延迟 320ms）后台预取左右相邻两个 Tab —— 点击 2 就预载 1 和 3。
 * @param onSettled 1.373: 「先过场、后加载」—— 切换过场**真正结束**时才回调落定后的 targetState
 *   （首次组合不回调：页面把「已落定」初值直接设为当前的 targetState 即可）。
 *   页面把加载 effect 的 key 换成它（而不是点击后立刻变的 selected）：点击远处未缓存 Tab 时，
 *   过场期间 key 不变 → 不发请求、只显示骨架；过场结束 key 变化 → 才开始加载。
 *   拖动补完（无过场重建）会立刻回调。
 */
@Composable
fun <T> TabSlideContent(
    targetState: T,
    tabIndex: (T) -> Int,
    modifier: Modifier = Modifier,
    swipeState: TabSwipeState? = null,
    pageStates: List<T>? = null,
    onNeighborVisible: ((T) -> Unit)? = null,
    onSettled: ((T) -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    val drag = swipeState?.dragFraction ?: 0f
    val idx = tabIndex(targetState)
    // 拖动到两端时（没有相邻页）加阻尼：只跟手一小段，避免整页滑出露白
    val overEdge = pageStates != null && when {
        drag < 0f -> idx >= pageStates.lastIndex
        drag > 0f -> idx <= 0
        else -> false
    }
    val shownDrag = if (overEdge) drag * 0.2f else drag
    // 1.403：不能用「neighbor == null」判断有没有相邻页 —— targetState 本身可空时（如顶层 Tab 的
    // 「评分」用 null 表示），可空状态会被误当成没有相邻页 → 拖动时预览空白。改为按下标判断。
    val pages = pageStates
    val neighborIndex = if (pages == null || idx !in pages.indices) -1 else when {
        drag < 0f -> idx + 1
        drag > 0f -> idx - 1
        else -> -1
    }
    val hasNeighbor = neighborIndex in (pages?.indices ?: IntRange.EMPTY)
    // 1.372: 预加载机制 —— 当前 Tab 落定后，后台预取左右相邻两个 Tab（不是拖动时才加载）。
    // 1.370 的「拖动时邻页一露头就加载」会在拖拽过程中突然来网络/状态更新 → 掉帧，已撤掉。
    // · 只在「本大页面是当前底部 Tab」时才预取（LocalTabActive）；四个大页面常驻组合，避免白干活
    // · 拖动中不预取；等松手/换页落定后重新计时
    // · 延迟 320ms 起跑：先让当前页自己的首屏加载 / 过场动画完成，避开竞争
    val neighborCb by rememberUpdatedState(onNeighborVisible)
    val tabActive = LocalTabActive.current
    LaunchedEffect(targetState, pageStates, tabActive, swipeState?.dragging) {
        if (!tabActive || swipeState?.dragging == true) return@LaunchedEffect
        val ps = pageStates ?: return@LaunchedEffect
        if (idx < 0) return@LaunchedEffect
        delay(TAB_PRELOAD_DELAY_MS)
        if (idx > 0) neighborCb?.invoke(ps[idx - 1])
        if (idx < ps.lastIndex) neighborCb?.invoke(ps[idx + 1])
    }

    // 1.369: 松手后的收尾动画（补完剩余位移 / 弹回）
    LaunchedEffect(swipeState?.releaseTick) {
        val st = swipeState ?: return@LaunchedEffect
        if (st.dragging) return@LaunchedEffect
        val target = st.settleTarget
        val canGo = target != 0f && pageStates != null &&
            (if (target < 0f) idx < pageStates.lastIndex else idx > 0)
        val atEdge = target != 0f && pageStates != null && !canGo
        if (atEdge) {
            // 1.403：内层 Tab 已到第 1 / 最后一页 —— 自身回弹归位，同时把这次滑动交给上一级 Tab；
            // 上一级若也在尽头（回调为空操作），就只表现为普通的回弹。
            val commit = st.pendingCommit
            st.pendingCommit = null
            st.settleTarget = 0f
            commit?.invoke()
            animate(
                initialValue = st.dragFraction,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { v, _ -> st.dragFraction = v }
        } else if (target != 0f && (pageStates == null || canGo)) {
            animate(
                initialValue = st.dragFraction,
                targetValue = target,
                animationSpec = tween(TAB_SETTLE_MS),
            ) { v, _ -> st.dragFraction = v }
            // 补完到位：无缝换页 —— 把「免过场」的目标状态交给 transitionSpec，再同步提交
            val nextState = pageStates?.let {
                if (target < 0f) it.getOrNull(idx + 1) else it.getOrNull(idx - 1)
            }
            st.dragCommitTarget = nextState
            st.dragFraction = 0f
            // 1.371: 换页前先让 AnimatedContent 整个重建 → 新实例首帧就是新状态，无过场也无旧页残留
            st.animEpoch++
            val commit = st.pendingCommit
            st.pendingCommit = null
            st.settleTarget = 0f
            commit?.invoke()
        } else {
            // 没过阈值（或到头了）：spring 弹回
            animate(
                initialValue = st.dragFraction,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { v, _ -> st.dragFraction = v }
            st.pendingCommit = null
        }
    }
    // 1.373: 过场落定通知 + 拖拽换页标记清理（1.369 的「用完就清」与 1.373 的「落定才通知」合在一个 effect）：
    //  - 拖动补完（dragCommitTarget == targetState）：无缝换页、当下就是最终内容 → 立刻 onSettled，
    //    之后等 TAB_SLIDE_MS + 余量再把标记清掉（首页用它跳过跨形态骨架遮罩）。
    //  - 点击远处 Tab：等本轮过渡走完（换位置 = 滑动 260ms；同位置 = 淡入淡出 120ms）才 onSettled，
    //    期间页面加载 effect 的 key 不变 → 目标页若没缓存/没预载，只画骨架、不发请求（避免过场 + 加载争主线程掉帧）。
    //  - 首次组合：不回调（页面「已落定」初值 = 初始 targetState，初始加载照常立刻触发）。
    val settledCb by rememberUpdatedState(onSettled)
    var settledFrom by remember { mutableStateOf(targetState) }
    var settleReady by remember { mutableStateOf(false) }
    LaunchedEffect(targetState) {
        val st = swipeState
        val byDrag = st?.dragCommitTarget?.let { it == targetState } == true
        if (!byDrag && st != null && st.dragCommitTarget != null) {
            // 上一轮拖动补完留下的标记（本轮是点击切走）：立刻失效
            st.dragCommitTarget = null
        }
        if (!settleReady) {
            // 首次组合：页面自己的「已落定」初值本就等于当前 targetState，不通知（也不该推迟初始加载）
            settleReady = true
            settledFrom = targetState
            return@LaunchedEffect
        }
        if (!byDrag) {
            delay(tabSlideSettleDelayMs(tabIndex(settledFrom), tabIndex(targetState)))
        }
        settledFrom = targetState
        settledCb?.invoke(targetState)
        if (byDrag) {
            delay(TAB_SLIDE_MS.toLong() + 100)
            if (st.dragCommitTarget == targetState) st.dragCommitTarget = null
        }
    }

    Box(modifier.fillMaxSize()) {
        if (hasNeighbor && pages != null) {
            val neighbor = pages[neighborIndex]
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    // 往左拖：后一页从右边进来（左缘 = 屏宽 + 当前页的位移）
                    // 往右拖：前一页从左边进来（右缘 = 当前页位移）
                    translationX = if (shownDrag < 0f) size.width * (1f + shownDrag) else -size.width * (1f - shownDrag)
                }
            ) { content(neighbor) }
        }
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = shownDrag * size.width }) {
            key(swipeState?.animEpoch ?: 0) {
            AnimatedContent(
                targetState = targetState,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    when (tabSlideDirection(tabIndex(initialState), tabIndex(targetState))) {
                        1 -> (slideInHorizontally(tween(TAB_SLIDE_MS)) { it } + fadeIn(tween(TAB_SLIDE_MS)))
                            .togetherWith(
                                slideOutHorizontally(tween(TAB_SLIDE_MS)) { -it } + fadeOut(tween(TAB_SLIDE_MS))
                            )
                        -1 -> (slideInHorizontally(tween(TAB_SLIDE_MS)) { -it } + fadeIn(tween(TAB_SLIDE_MS)))
                            .togetherWith(
                                slideOutHorizontally(tween(TAB_SLIDE_MS)) { it } + fadeOut(tween(TAB_SLIDE_MS))
                            )
                        else -> fadeIn(tween(TAB_FADE_MS)).togetherWith(fadeOut(tween(TAB_FADE_MS)))
                    }
                },
                label = "tabSlideContent",
            ) { state -> content(state) }
            }
        }
    }
}
