package com.java.myapplication.ui.pages

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.Crossfade
import kotlin.coroutines.cancellation.CancellationException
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.java.myapplication.ui.components.AutoFitScore
import com.java.myapplication.ui.components.normalizeCover
import kotlinx.coroutines.delay
import com.java.myapplication.data.HupuScoreGroup
import com.java.myapplication.data.HupuScoreRound
import com.java.myapplication.data.HupuScoreItem
import com.java.myapplication.data.HupuScoreTree
import com.java.myapplication.ui.components.rememberChipAutoCenter
import com.java.myapplication.ui.components.ChipAutoCenterRow
import com.java.myapplication.ui.components.ChipSlot
import com.java.myapplication.ui.components.Chip
import com.java.myapplication.ui.components.TabSwipeHandoff
import com.java.myapplication.ui.components.TabSwipeState
import com.java.myapplication.ui.components.TabSlideContent
import com.java.myapplication.ui.components.hierarchicalTabSwipeSwitch
import com.java.myapplication.ui.components.rememberTabSwipeState
import com.java.myapplication.ui.components.ErrorRetry
import com.java.myapplication.ui.components.HeroBadgeAvatar
import com.java.myapplication.ui.components.SkeletonHome
import com.java.myapplication.ui.components.SkeletonDetail
import com.java.myapplication.ui.components.SkeletonRosterRows
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.LiquidBackButton
import com.java.myapplication.ui.components.chipBarClip

/**
 * 比赛详情二级页（评分页 → 赛程卡点击进入）。
 * 三层数据一次拉全：比赛 → 对局[]（横滑条切换）→ 选手评分列表。
 * 盖入式转场：进入从右滑入、返回滑回右侧，与专区话题流同款。
 */
@Composable
fun MatchDetailOverlay(
    title: String,
    tree: HupuScoreTree?,
    loading: Boolean,
    closing: Boolean,
    onBack: () -> Unit,
    /** 1.183: 退场动画开始即回调——父级据此同步减二级页计数，使 Tab 栏与页面同步 Q 弹回归（与「我的」页二级页同款手感） */
    onExitStart: () -> Unit = {},
    onClosed: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPlayer: (HupuScoreItem) -> Unit,
    /** 赛程卡的两队（memberId/memberName）：与选手 infoJson.teamId 同命名空间，
     *  用于三层结构（LOL）在选手列表上方生成「全部/主队/客队/趣评」分类子 Tab（官方详情页同款） */
    teams: List<Pair<String, String>> = emptyList(),
    /** 服务端分组（getSubGroups）：flat 结构（WNBA/CUBA/VAL/CBA/女篮等）的分类条数据源；
     *  空列表 = 无分组，退回 teamId 本地过滤（LOL 三层结构方案） */
    groups: List<HupuScoreGroup> = emptyList(),
    /** 分组成员缓存（groupId → 该组选手 bizId 集合的持有列表），由 ScorePage 预取 */
    groupMembers: Map<Long, List<HupuScoreItem>> = emptyMap(),
    /** 1.198：顶部记分板数据（来自赛程卡，null = 不显示） */
    scoreboard: MatchScoreboard? = null,
    /** 1.198：对局进行中 → 每 30s 静默拉一次赛程卡与评分树 */
    live: Boolean = false,
    /** 1.198：轮询到点时的静默刷新回调（不动 loading 标志，避免闪骨架） */
    onLiveTick: () -> Unit = {},
    /** 1.200：NBA（basketball_match + NBA 联赛）——非空则显示「数据统计 / 文字实录」入口 */
    nbaQuery: NbaStatsQuery? = null,
) {
    // 盖入动画：进入 0→1；返回动画结束后由父级移除本组件
    val progress = remember { Animatable(0f) }
    // 1.223q: 入场动画按标题重播（实例复用时不重播会导致新对局「点了没反应」）
    LaunchedEffect(closing) {
    if (closing) {
            onExitStart()
            progress.animateTo(0f, tween(280))
            onClosed()
        } else {
        // 1.223r: 退场途中再次打开（含同一帖子）→ 重播入场，避免「看不见」
        progress.snapTo(0f)
        progress.animateTo(1f, tween(280))
        }
    }
    // 系统返回手势：预测性返回（单一 handler——多个 handler 共存时后组合者永远优先）。
    // - 退场动画播放中：吞掉手势（防止漏到系统直接退出应用）
    // - 其余：页面跟随手指实时滑出（progress: 0→1 跟手），松手未过阈值弹回、过阈值退出
    PredictiveBackHandler { events ->
        if (closing) {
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
            onBack()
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

    // 当前选中对局（默认第1局）
    var selectedRoundId by remember { mutableStateOf<String?>(null) }
    val currentRound = tree?.rounds?.find { it.bizId == selectedRoundId } ?: tree?.rounds?.firstOrNull()
    // 队伍分类子 Tab（"全部"为默认）：key = memberId 或 "fun"（趣评=中立角色）
    var selectedGroup by remember { mutableStateOf("all") }

    // 1.201：顶层分类——null = 「评分」（默认）；BOX/PLAY = 数据统计 / 文字实录。
    // 非 NBA（nbaQuery == null）时只会停在 null，等价于页面只有「评分」。
    var nbaTab by remember { mutableStateOf<NbaStatsTab?>(null) }
    // 换场（含组件实例复用）后若本场不再是 NBA，把选中项收回「评分」
    LaunchedEffect(nbaQuery) { if (nbaQuery == null) nbaTab = null }
    // 1.201：NBA 数据/实录的加载状态——**页面级持有**，切 tab 不销毁（不重拉、不闪骨架）
    // key 用「比赛身份指纹」而非整个 nbaQuery：nbaQuery 含比分，直播轮询每 30s 可能换新值，
    // 若拿它当 key，比分会把状态实例整个重建 → 闪骨架（「数据更新时整页闪烁」的根因之一）。
    val nbaKey = nbaStatsKey(nbaQuery)
    val nbaState = remember(nbaKey) { NbaStatsState() }
    // 1.201：顶层分类条数据源（评分恒有；NBA 追加数据统计 / 文字实录）
    val detailTabs = remember(nbaKey) {
        buildList {
            add(null to "评分")
            if (nbaQuery != null) NbaStatsTab.entries.forEach { add(it to it.label) }
        }
    }

    // 1.402：NBA 顶层分类条的左右滑动状态（评分 / 数据统计 / 文字实录）
    val detailSwipeState = rememberTabSwipeState()
    // 1.405：「先过场、后加载」—— 顶层 Tab 真正落定后才启动数据统计 / 文字实录的解析与请求
    var settledDetailTab by remember(nbaKey) { mutableStateOf(nbaTab) }
    // 1.404：内层对局 / 分组各自的滑动状态；统一由外层手势分派器按层级驱动
    val roundSwipeState = rememberTabSwipeState()
    val groupSwipeState = rememberTabSwipeState()
    // 1.402：NBA 数据加载任务挂在页面级作用域，滑动预览页重建时不中断、不重复请求
    val detailLoadScope = rememberCoroutineScope()

    // 1.198：实时记分板 —— **仅「进行中」才轮询**，30s 一次，页面离开即随 effect 取消；
    // 对局结束后（isLive 变 false）本 effect 重启后直接返回，自然停止。
    LaunchedEffect(live) {
        if (!live) return@LaunchedEffect
        while (true) {
            delay(30_000)
            onLiveTick()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .zIndex(2f)
            .graphicsLayer {
                translationX = (1f - progress.value) * size.width
            }
            .background(MaterialTheme.colorScheme.background)
            // 穿透守卫：空白点击不落穿到下层页面
            .tapGuard(),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回 + 比赛名 + 总评分人数
            CenteredTopBar(
                title = title,
                onBack = { onBack() },
                subtitle = tree?.let { "${formatCount(it.scorePersonCount)}人评分" },
            )

            // 1.198：记分板（赛制 / 状态 / 两队 / 比分或开赛时间）
            // 1.201：上提到内容区之外——各组内容（评分/数据统计/文字实录）共用同一块记分板，且不随列表滚走
            scoreboard?.let { ScoreboardBanner(it) }

            // 1.201：顶层分类条——「评分」恒有；NBA 追加「数据统计 / 文字实录」
            // （非 NBA 只有一项，整条不显示，外观与旧版一致）
            val detailTab = nbaTab
            if (detailTabs.size > 1) {
                // 1.267：改用公共组件（选中项自动居中，单段弹簧）
                val detailTabCenter = rememberChipAutoCenter()
                val detailTabIdx = detailTabs.indexOfFirst { it.first == detailTab }
                ChipAutoCenterRow(
                    center = detailTabCenter,
                    selectedIndex = detailTabIdx,
                    modifier = Modifier
                        .chipBarClip()
                        // 1.413：总留白 10dp 不变，其中 8dp 分给每个 chip 自身，玻璃按压形变不被裁
                        .padding(bottom = 2.dp),
                ) {
                    detailTabs.forEachIndexed { i, (key, label) ->
                        ChipSlot(detailTabCenter, i) {
                            Box(Modifier.padding(vertical = 4.dp)) {
                                Chip(text = label, selected = detailTab == key, glass = true) { nbaTab = key }
                            }
                        }
                    }
                }
            }

            val q = nbaQuery
            // 1.404：层级手势路由 —— 分组（最细）→ 对局 → 顶层 Tab；当前层能走就归它，
            // 到尽头则直接交给上一级，拖动过程中上一级页面与相邻页预览跟手显示，无阻尼感。
            val resolveSwipe: (Int) -> TabSwipeHandoff? = { delta ->
                var handoff: TabSwipeHandoff? = null
                if (detailTab == null) {
                    val activeRound = tree?.rounds?.let { rounds ->
                        rounds.find { it.bizId == selectedRoundId } ?: rounds.firstOrNull()
                    }
                    if (tree != null && activeRound != null && activeRound.players.isNotEmpty()) {
                        // ① 分组 / 队伍子 Tab
                        val groupTabs = buildTreeGroupTabs(activeRound, teams, groups, groupMembers).tabs
                        if (groupTabs.size > 1) {
                            val normalized = if (groupTabs.any { it.first == selectedGroup }) selectedGroup else "all"
                            val idx = groupTabs.indexOfFirst { it.first == normalized }.coerceAtLeast(0)
                            val neighbor = groupTabs.getOrNull(idx + delta)
                            if (neighbor != null) {
                                handoff = TabSwipeHandoff(groupSwipeState) { selectedGroup = neighbor.first }
                            }
                        }
                        // ② 对局层（分组到尽头或没有分组条时继续往上）
                        if (handoff == null && !tree.flat && tree.rounds.size > 1) {
                            val rounds = tree.rounds
                            val ridx = rounds.indexOfFirst { it.bizId == activeRound.bizId }.coerceAtLeast(0)
                            val neighbor = rounds.getOrNull(ridx + delta)
                            if (neighbor != null) {
                                handoff = TabSwipeHandoff(roundSwipeState) { selectedRoundId = neighbor.bizId }
                            }
                        }
                    }
                }
                // ③ 顶层 Tab（评分 / 数据统计 / 文字实录）
                if (handoff == null && detailTabs.size > 1) {
                    val idx = detailTabs.indexOfFirst { it.first == detailTab }.coerceAtLeast(0)
                    val neighbor = detailTabs.getOrNull(idx + delta)
                    if (neighbor != null) {
                        handoff = TabSwipeHandoff(detailSwipeState) { nbaTab = neighbor.first }
                    }
                }
                handoff
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .hierarchicalTabSwipeSwitch(resolveSwipe),
            ) {
                if (detailTabs.size > 1) {
                    // NBA 顶层「评分 / 数据统计 / 文字实录」——顶部分类条与记分板固定，
                    // 只让下方正文参与过场动画；手势由上面的统一分派器驱动。
                    TabSlideContent(
                        targetState = detailTab,
                        tabIndex = { t -> detailTabs.indexOfFirst { it.first == t }.coerceAtLeast(0) },
                        modifier = Modifier.fillMaxSize(),
                        swipeState = detailSwipeState,
                        pageStates = detailTabs.map { it.first },
                        onSettled = { tab -> settledDetailTab = tab },
                        // 1.406：对齐首页 / 专区 / 评分频道 —— 当前 Tab 落定 320ms 后后台预取相邻的
                        // 数据统计 / 文字实录，真正切过去时直接命中缓存（不再边过场边等加载）
                        onNeighborVisible = { neighbor ->
                            if (neighbor != null && q != null) {
                                preloadNbaStatsTab(nbaState, q, neighbor, detailLoadScope)
                            }
                        },
                    ) { tab ->
                        MatchDetailTabContent(
                            tab = tab,
                            tree = tree,
                            loading = loading,
                            onRefresh = onRefresh,
                            selectedRoundId = selectedRoundId,
                            teams = teams,
                            groups = groups,
                            groupMembers = groupMembers,
                            selectedGroup = selectedGroup,
                            onGroupChange = { selectedGroup = it },
                            onSelectRound = { selectedRoundId = it },
                            onOpenPlayer = onOpenPlayer,
                            nbaState = nbaState,
                            nbaQuery = q,
                            loadScope = detailLoadScope,
                            groupSwipeState = groupSwipeState,
                            roundSwipeState = roundSwipeState,
                            settledDetailTab = settledDetailTab,
                        )
                    }
                } else {
                    // 非 NBA 只有「评分」一页：不包顶层过场，内部对局 / 分组层由统一分派器驱动
                    MatchDetailTabContent(
                        tab = null,
                        tree = tree,
                        loading = loading,
                        onRefresh = onRefresh,
                        selectedRoundId = selectedRoundId,
                        teams = teams,
                        groups = groups,
                        groupMembers = groupMembers,
                        selectedGroup = selectedGroup,
                        onGroupChange = { selectedGroup = it },
                        onSelectRound = { selectedRoundId = it },
                        onOpenPlayer = onOpenPlayer,
                        nbaState = nbaState,
                        nbaQuery = q,
                        loadScope = detailLoadScope,
                        groupSwipeState = groupSwipeState,
                        roundSwipeState = roundSwipeState,
                        settledDetailTab = settledDetailTab,
                    )
                }
            }
        }

        // 1.224j：球员 PK 换人弹层挂在**页面根节点**（不是 tab 内容区）——遮罩才能盖住顶栏 / 记分板。
        // 此前它挂在「数据统计」正文里，弹层打开只有下半屏变暗，上半屏依旧亮着，很怪。
        NbaPkPickerHost(nbaState)
    }
}

/** 1.402：比赛详情页单个顶层 Tab 的正文（评分 / NBA 数据统计 / 文字实录） */
@Composable
private fun MatchDetailTabContent(
    tab: NbaStatsTab?,
    tree: HupuScoreTree?,
    loading: Boolean,
    onRefresh: () -> Unit,
    selectedRoundId: String?,
    teams: List<Pair<String, String>>,
    groups: List<HupuScoreGroup>,
    groupMembers: Map<Long, List<HupuScoreItem>>,
    selectedGroup: String,
    onGroupChange: (String) -> Unit,
    onSelectRound: (String) -> Unit,
    onOpenPlayer: (HupuScoreItem) -> Unit,
    nbaState: NbaStatsState,
    nbaQuery: NbaStatsQuery?,
    loadScope: CoroutineScope,
    groupSwipeState: TabSwipeState,
    roundSwipeState: TabSwipeState,
    settledDetailTab: NbaStatsTab?,
) {
    if (tab == null || nbaQuery == null) {
        // ---------- ① 评分（加载中 / 失败重试 / 正常） ----------
        val state = if (tree != null) "ok" else if (loading) "loading" else "error"
        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = loading && tree != null,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.fillMaxSize(),
        ) {
            Crossfade(targetState = state, animationSpec = tween(180), label = "matchDetailSwitch") { s ->
                when (s) {
                    "loading" -> SkeletonRosterRows()
                    "error" -> ErrorRetry { onRefresh() }
                    else -> {
                        val t = tree
                        if (t == null) {
                            ErrorRetry { onRefresh() }
                        } else {
                            TreeContent(
                                t,
                                selectedRoundId,
                                teams = teams,
                                groups = groups,
                                groupMembers = groupMembers,
                                selectedGroup = selectedGroup,
                                onGroupChange = onGroupChange,
                                onSelectRound = onSelectRound,
                                onOpenPlayer = onOpenPlayer,
                                groupSwipeState = groupSwipeState,
                                roundSwipeState = roundSwipeState,
                            )
                        }
                    }
                }
            }
        }
    } else {
        // ---------- ② 数据统计 / 文字实录（与「评分」同级，直接嵌在本页 tab 下方） ----------
        // 1.405：只有当前目标 Tab 已经落定（过场结束）才允许加载；滑动预览页只显示骨架 / 缓存
        NbaStatsBody(
            state = nbaState,
            query = nbaQuery,
            tab = tab,
            scope = loadScope,
            loadReady = tab == settledDetailTab,
        )
    }
}

/** 1.402：某一对局下的分组 / 队伍子 Tab 数据（供树内容与顶层滑动判定共用） */
private data class TreeGroupTabs(
    val tabs: List<Pair<String, String>>,
    val serverGroups: List<HupuScoreGroup>,
)

private fun buildTreeGroupTabs(
    round: HupuScoreRound,
    teams: List<Pair<String, String>>,
    groups: List<HupuScoreGroup>,
    groupMembers: Map<Long, List<HupuScoreItem>>,
): TreeGroupTabs {
    val roundPlayerIds = round.players.map { it.bizId }.toSet()
    val serverGroups = groups
        .filter { g ->
            val mem = groupMembers[g.groupId]
            !mem.isNullOrEmpty() && mem.any { it.bizId in roundPlayerIds }
        }
        .distinctBy { it.name }
    val teamTabs = if (serverGroups.isEmpty()) {
        teams.filter { (id, _) -> round.players.any { it.teamId == id } }
    } else {
        emptyList()
    }
    val hasNeutral = serverGroups.isEmpty() && round.players.any { it.teamId == null }
    val showGroupBar = serverGroups.isNotEmpty() || teamTabs.isNotEmpty() && (teamTabs.size >= 2 || hasNeutral)
    val tabs = if (!showGroupBar) emptyList() else buildList {
        add("all" to "全部")
        if (serverGroups.isNotEmpty()) {
            serverGroups.forEach { g -> add("g-${g.groupId}" to g.name) }
        } else {
            teamTabs.forEach { add(it) }
            if (hasNeutral) add("fun" to "趣评")
        }
    }
    return TreeGroupTabs(tabs, serverGroups)
}

private fun filterGroupPlayers(
    round: HupuScoreRound,
    selected: String,
    serverGroups: List<HupuScoreGroup>,
    groupMembers: Map<Long, List<HupuScoreItem>>,
): List<HupuScoreItem> {
    if (selected == "all") return round.players
    if (serverGroups.isNotEmpty() && selected.startsWith("g-")) {
        val memberIds = selected.removePrefix("g-").toLongOrNull()
            ?.let { gid -> groupMembers[gid]?.map { it.bizId }?.toSet() }
        if (memberIds.isNullOrEmpty()) return round.players
        return round.players.filter { it.bizId in memberIds }
    }
    if (selected == "fun") return round.players.filter { it.teamId == null }
    return round.players.filter { it.teamId == selected }
}

/** 1.402：树内容（分层切换）
 *  · 对局条（MOBA 等非 flat 赛事）固定；切对局时「分组条 + 选手列表」一起滑入滑出；
 *    没有分组条时，在选手列表区域左右滑动可直接切对局。
 *  · 分组 / 队伍条固定；切分组时只有选手列表滑入滑出，列表区域左右滑动切分组。
 *  · 只有一层或没有 Tab 的赛事只做对应的局部切换。
 */
@Composable
private fun TreeContent(
    tree: HupuScoreTree,
    selectedRoundId: String?,
    teams: List<Pair<String, String>>,
    groups: List<HupuScoreGroup>,
    groupMembers: Map<Long, List<HupuScoreItem>>,
    selectedGroup: String,
    onGroupChange: (String) -> Unit,
    onSelectRound: (String) -> Unit,
    onOpenPlayer: (HupuScoreItem) -> Unit,
    groupSwipeState: TabSwipeState,
    roundSwipeState: TabSwipeState,
) {
    val rounds = tree.rounds
    val activeRoundId = selectedRoundId?.takeIf { id -> rounds.any { it.bizId == id } }
        ?: rounds.firstOrNull()?.bizId.orEmpty()
    val activeRoundIdx = rounds.indexOfFirst { it.bizId == activeRoundId }.coerceAtLeast(0)

    Column(Modifier.fillMaxSize()) {
        // 对局横滑条：固定，不参与对局切换动画
        if (!tree.flat) {
            val roundCenter = rememberChipAutoCenter()
            ChipAutoCenterRow(
                center = roundCenter,
                selectedIndex = activeRoundIdx,
                modifier = Modifier
                    .chipBarClip()
                    // 1.413：总留白 10dp 不变，其中 8dp 分给每个 chip 自身，玻璃按压形变不被裁
                    .padding(bottom = 2.dp),
            ) {
                rounds.forEachIndexed { i, round ->
                    ChipSlot(roundCenter, i) {
                        Box(Modifier.padding(vertical = 4.dp)) {
                            Chip(
                                text = round.name,
                                selected = round.bizId == activeRoundId,
                                glass = true,
                            ) {
                                if (round.bizId != activeRoundId) onSelectRound(round.bizId)
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            TabSlideContent(
                targetState = activeRoundId,
                tabIndex = { id -> rounds.indexOfFirst { it.bizId == id }.coerceAtLeast(0) },
                modifier = Modifier.fillMaxSize(),
                swipeState = roundSwipeState,
                pageStates = rounds.map { it.bizId },
            ) { roundId ->
                val round = rounds.find { it.bizId == roundId } ?: rounds.firstOrNull()
                if (round == null || round.players.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "该对局暂无评分",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val treeTabs = buildTreeGroupTabs(round, teams, groups, groupMembers)
                    // 1.403：切对局 / 切场后旧分组键若不属于当前对局，统一回退「全部」
                    val selected = if (treeTabs.tabs.any { it.first == selectedGroup }) selectedGroup else "all"
                    if (treeTabs.tabs.size > 1) {
                        TreeRoundWithGroups(
                            round = round,
                            tabs = treeTabs.tabs,
                            serverGroups = treeTabs.serverGroups,
                            selectedGroup = selected,
                            groupMembers = groupMembers,
                            onGroupChange = onGroupChange,
                            onOpenPlayer = onOpenPlayer,
                            groupSwipeState = groupSwipeState,
                        )
                    } else {
                        PlayerScoreList(round.players, onOpenPlayer)
                    }
                }
            }
        }
    }
}

/** 1.402：有分组子 Tab 的对局页：分组条固定，只有下方选手列表参与过场与左右滑动 */
@Composable
private fun TreeRoundWithGroups(
    round: HupuScoreRound,
    tabs: List<Pair<String, String>>,
    serverGroups: List<HupuScoreGroup>,
    selectedGroup: String,
    groupMembers: Map<Long, List<HupuScoreItem>>,
    onGroupChange: (String) -> Unit,
    onOpenPlayer: (HupuScoreItem) -> Unit,
    groupSwipeState: TabSwipeState,
) {
    val groupCenter = rememberChipAutoCenter()
    val groupIdx = tabs.indexOfFirst { it.first == selectedGroup }.let { if (it < 0) 0 else it }
    Column(Modifier.fillMaxSize()) {
        ChipAutoCenterRow(
            center = groupCenter,
            selectedIndex = groupIdx,
            modifier = Modifier.chipBarClip(),
        ) {
            tabs.forEachIndexed { i, (key, title) ->
                ChipSlot(groupCenter, i) {
                    // 1.413：上下各 3dp 给玻璃 chip 的按压形变留余量（替代原来 6dp 的 Spacer，总高不变）
                    Box(Modifier.padding(vertical = 3.dp)) {
                        Chip(
                            text = title,
                            selected = key == selectedGroup,
                            glass = true,
                            onClick = { if (key != selectedGroup) onGroupChange(key) },
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            TabSlideContent(
                targetState = selectedGroup,
                tabIndex = { key -> tabs.indexOfFirst { it.first == key }.coerceAtLeast(0) },
                modifier = Modifier.fillMaxSize(),
                swipeState = groupSwipeState,
                pageStates = tabs.map { it.first },
            ) { groupKey ->
                PlayerScoreList(
                    players = filterGroupPlayers(round, groupKey, serverGroups, groupMembers),
                    onOpenPlayer = onOpenPlayer,
                )
            }
        }
    }
}

@Composable
private fun PlayerScoreList(
    players: List<HupuScoreItem>,
    onOpenPlayer: (HupuScoreItem) -> Unit,
) {
    if (players.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "该分组暂无评分",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(players, key = { it.bizId }) { p ->
            PlayerScoreRow(p, onClick = { onOpenPlayer(p) })
        }
    }
}

/** 选手评分行：头像 + 名字/说明 | 大字分数（居中对齐）| 热评（头像下方另起一行）；点击进入选手详情 */
@Composable
private fun PlayerScoreRow(p: HupuScoreItem, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(12.dp),
    ) {
        // 1.224k：整行**顶部对齐**（此前是 CenterVertically，说明文本没显示时名称被压到行中间，
// 看着比"原来"低了一截）。顶部对齐后名称与头像顶边齐平，说明文本紧随其下。
        Row(verticalAlignment = Alignment.Top) {
            HeroBadgeAvatar(avatar = p.image, heroIcon = p.heroIcon, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text(
                    p.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // 1.224k：名称**左对齐**（不居中）——只有右侧「分数 / N人」才做居中对齐。
                    textAlign = TextAlign.Start,
                )
                // 1.224k：名称下方改为**评分对象说明文本**（此前这里是热评）。
                // 没有说明文本的对象不占位。
                if (p.intro.isNotBlank()) {
                    Text(
                        p.intro,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            // 1.224k：分数与评分人数**居中对齐**（此前右对齐，小字被顶到右边、与分数中轴不齐）。
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    p.scoreAvg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor(p.scoreAvg),
                )
                Text(
                    "${formatCount(p.scorePersonCount)}人",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // 1.224k：热评文本**另起一行，位于头像下方**（与通用评分二级页同款）。
        if (p.hotComment.isNotBlank()) {
            Text(
                "「${p.hotComment}」",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** 人数格式化：117494 → 11.7万 */
internal fun formatCount(n: Long): String = when {
    n >= 10000 -> String.format(java.util.Locale.CHINA, "%.1f万", n / 10000.0)
    else -> n.toString()
}

/** 分数配色：>=7 绿 / 5-6.9 橙 / <5 红（虎扑评分惯例，供本页与 ScorePage 共用） */
internal fun scoreColor(scoreNum: String): androidx.compose.ui.graphics.Color {
    val v = scoreNum.toDoubleOrNull() ?: return androidx.compose.ui.graphics.Color.Unspecified
    return when {
        v >= 7.0 -> androidx.compose.ui.graphics.Color(0xFF30A46C)
        v >= 5.0 -> androidx.compose.ui.graphics.Color(0xFFF5A524)
        else -> androidx.compose.ui.graphics.Color(0xFFE5484D)
    }
}


/** 1.198：评分二级页的记分板数据。
 *
 * 全部来自赛程卡 [com.java.myapplication.data.HupuMatch]（比分来自 HupuMatchTeam.baseScore，
 * 赛制来自 bigScore，状态来自 status/statusDesc）—— **不需要任何新接口**；
 * 进行中的对局由页面每 30s 静默刷新一次，结束后自动停。
 */
data class MatchScoreboard(
    /** 阶段/赛事名，如「LPL第三赛段组内赛」 */
    val stage: String,
    /** 已结束 / 进行中 / 未开始 */
    val statusDesc: String,
    /** 进行中 → 呼吸点 + 轮询 */
    val live: Boolean,
    /** 赛制大分（HupuMatchTeam.bigScore，"5" → 显示 BO5） */
    val bestOf: String?,
    val homeName: String,
    val homeLogo: String?,
    val homeScore: String,
    val awayName: String,
    val awayLogo: String?,
    val awayScore: String,
    val homeWon: Boolean,
    val awayWon: Boolean,
    /** 开赛时间文案（未开始/无比分时占位显示） */
    val timeText: String,
)

/** 1.198：记分板 —— 状态/赛制 + 两队 + 比分 + 日期时间。
 *
 * 布局（1.198b 真机反馈逐条修正）：
 *   · 赛事名**不再重复**（顶栏已有），只留赛制与状态；
 *   · 赛制 + 状态**居中**，与下方比分同一条中轴；
 *   · 两队队标分别在自己那半区**居中**（左右对称拱着比分），队名在队标正下方居中；
 *   · 底部固定显示**日期时间**（原来只在未开始时借位显示）。
 */
@Composable
private fun ScoreboardBanner(sb: MatchScoreboard) {
    val hasScore = sb.homeScore.isNotBlank() && sb.homeScore != "-" &&
        sb.awayScore.isNotBlank() && sb.awayScore != "-"

    // 比分变化 → 中间数字 Q 弹放大一次（真机反馈：要动效）
    val pop = remember { Animatable(1f) }
    val scoreText = if (hasScore) "${sb.homeScore} - ${sb.awayScore}" else ""
    var last by remember { mutableStateOf(scoreText) }
    LaunchedEffect(scoreText) {
        if (scoreText != last) {
            last = scoreText
            if (scoreText.isNotEmpty()) {
                pop.animateTo(1.22f, tween(110))
                pop.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                )
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 赛制 + 状态：居中（与比分同一条中轴）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!sb.bestOf.isNullOrBlank()) {
                Text(
                    "BO${sb.bestOf}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            StatusPill(sb)
        }
        // 两队 + 比分：队标在各自半区居中，比分居中
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TeamSide(sb.homeName, sb.homeLogo, sb.homeWon, modifier = Modifier.weight(1f))
            Column(Modifier.width(118.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasScore) {
                    // 1.199b：比分自适应字号（空间不够就缩小，不换行、不裁切）
                    AutoFitScore(
                        text = scoreText,
                        maxFontSize = 26f,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                        },
                    )
                } else {
                    // 未开始：比分位置留空，避免与下方时间重复
                    Text(
                        "VS",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            TeamSide(sb.awayName, sb.awayLogo, sb.awayWon, modifier = Modifier.weight(1f))
        }
        // 日期时间（始终显示）
        if (sb.timeText.isNotBlank()) {
            Text(
                sb.timeText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 一侧队伍：队标 + 队名 —— 两者**水平居中对齐**（队名在队标正下方） */
@Composable
private fun TeamSide(
    name: String,
    logo: String?,
    won: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = normalizeCover(logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            name,
            fontSize = 13.sp,
            fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
            color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


/** 状态胶囊：进行中 → 主题色呼吸点；其余 → 中性底显示状态文案 */
@Composable
private fun StatusPill(sb: MatchScoreboard) {
    if (sb.live) {
        val transition = rememberInfiniteTransition(label = "livePill")
        val dotAlpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "liveDotAlpha",
        )
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .graphicsLayer { alpha = dotAlpha }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(Modifier.width(5.dp))
            Text("进行中", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        }
    } else {
        Text(
            sb.statusDesc.ifBlank { "—" },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
