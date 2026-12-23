package com.java.myapplication.ui.pages

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.DQ_COMPETITIONS
import com.java.myapplication.data.DQ_PERSON_METRICS
import com.java.myapplication.data.DQ_TEAM_METRICS
import com.java.myapplication.data.DqBracketStage
import com.java.myapplication.data.DqDiskCache
import com.java.myapplication.data.DqKnockout
import com.java.myapplication.data.DqRankApi
import com.java.myapplication.data.DqRankCache
import com.java.myapplication.data.DqRankParser
import com.java.myapplication.data.DqSection
import com.java.myapplication.data.NbaColWidthCache
import com.java.myapplication.data.NbaColWidthMeasurer
import com.java.myapplication.data.NbaRankTable
import com.java.myapplication.data.SortTab
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.Chip
import com.java.myapplication.ui.components.ChipAutoCenterRow
import com.java.myapplication.ui.components.ChipSlot
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.SortBar
import com.java.myapplication.ui.components.TabSlideSection
import com.java.myapplication.ui.components.rememberChipAutoCenter
import com.java.myapplication.ui.glass.FrostedHeaderLayout
import com.java.myapplication.ui.theme.isAppDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * 1.294：**足球数据**（懂球帝数据源）—— 盖入式二级页。
 *
 * 层级：
 * ```
 * 赛事 chip（15 个，选中自动居中）
 *   └ 分段：积分榜 / 球员榜 / 球队榜
 *        ├ 球员榜 → 13 种指标 chip（自动居中）
 *        ├ 球队榜 → 5 种指标 chip
 *        └ 积分榜 → 联赛=一张名次表；杯赛=各阶段**对阵卡** + 小组名次表
 * ```
 *
 * 性能（真机反馈「切 tab 卡」后的三条铁律）：
 *  · 数据再多也**不在动画期间建表**：切换 tab 后先等 chip 动画走完（[SWITCH_SETTLE_MS]）再提交内容；
 *  · 每个 tab 保留一份已构建内容，切回**同帧呈现**；
 *  · 列宽在后台预热（不阻塞渲染）。
 */
private const val SWITCH_SETTLE_MS = 200L

@Composable
internal fun DqRankOverlay(
    title: String = "足球数据",
    onClose: () -> Unit,
    zIndex: Float = 6f,
) {
    DisposableEffect(Unit) {
        SecondaryPage.enter()
        onDispose { SecondaryPage.exit() }
    }
    var closing by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(280)) }
    LaunchedEffect(closing) {
        if (closing) {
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
            withContext(kotlinx.coroutines.NonCancellable) { progress.snapTo(1f) }
            throw e
        }
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var compIdx by remember { mutableIntStateOf(0) }
    var mode by remember { mutableIntStateOf(0) }   // 0 积分榜 / 1 球员榜 / 2 球队榜
    var personMetric by remember { mutableStateOf(DQ_PERSON_METRICS.first().key) }
    var teamMetric by remember { mutableStateOf(DQ_TEAM_METRICS.first().key) }

    val comp = DQ_COMPETITIONS[compIdx]
    val metric = if (mode == 1) personMetric else teamMetric
    // 1.298：积分榜与「球队榜指标」无关，key 里不该带 metric ——
    // 否则在球队榜切过指标后回到积分榜，会被当成新 tab 再拉一次网络。
    val currentSpec = DqPageSpec(compIdx, mode, personMetric, teamMetric)
    val tabKey = currentSpec.key

    val rendered = remember { mutableStateMapOf<String, DqSection>() }
    var lastTabKey by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    // 本次进入页面是否已经出过内容：决定后续切换要不要给 chip 动画让位
    var pageEntered by remember { mutableStateOf(false) }

    /** 提交内容：切换 tab 时先让 chip 动画跑完，再建表（动画期间主线程不干重活） */
    suspend fun commit(section: DqSection) {
        if (pageEntered) delay(SWITCH_SETTLE_MS)
        rendered[tabKey] = section
        if (rendered.size > 2) {
            val keep = setOf(tabKey, lastTabKey)
            rendered.keys.filter { it !in keep }.forEach { rendered.remove(it) }
        }
        lastTabKey = tabKey
        loading = false
        pageEntered = true
    }

    /**
     * 列宽后台预热（不阻塞渲染；命中时组合期零测量）。
     * 1.318：字号与渲染保持一致（表头 12sp / 正文 13sp），并写进足球数据自己的缓存。
     */
    fun warmUp(section: DqSection) {
        val d = density.density
        val fs = density.fontScale
        scope.launch {
            withContext(kotlinx.coroutines.Dispatchers.Default) {
                section.tables.forEach { t ->
                    val k = dqWidthKey(t) + "|fs$fs"
                    if (DqWidthCache.get(k) == null) {
                        DqWidthCache.put(
                            k,
                            NbaColWidthMeasurer.computePx(t, 12.5f, 14f, d * fs),
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(comp.id, mode, metric) {
        // 本次会话内已渲染过 → 同帧切回
        if (rendered.containsKey(tabKey)) {
            loading = false
            return@LaunchedEffect
        }
        failed = false
        // 1.299：**先让「打开动画」跑完，再开始取数据**（与 NBA 数据页一致）。
        // 之前为了抢速度把这一步去掉了，于是网络 + 解析会和盖入动画抢主线程，
        // 冷启动/低端机上有掉帧风险。骨架屏在这 240ms 里顶着，观感反而更顺。
        if (!pageEntered) delay(240)

        // 1.299：解析放到 Default 线程 —— 杯赛（多轮次 + 多组 + 淘汰赛）解析量不小，
        // 留在主线程会和动画/首帧抢时间。
        suspend fun parse(json: String): DqSection =
            withContext(kotlinx.coroutines.Dispatchers.Default) {
                when (mode) {
                    0 -> DqRankParser.parseStandingSection(json)
                    1 -> DqSection(tables = DqRankParser.parsePersonRanking(json))
                    else -> DqSection(tables = DqRankParser.parseTeamRanking(json))
                }
            }

        // ① 内存缓存
        DqRankCache.get(tabKey)?.let {
            warmUp(it)
            commit(it)
            return@LaunchedEffect
        }

        loading = true
        // ② 磁盘缓存：先出内容，再静默刷新
        var shownFromDisk = false
        DqDiskCache.read(tabKey)?.let { old ->
            val parsed = parse(old)
            if (parsed.tables.isNotEmpty() || parsed.stages.isNotEmpty()) {
                warmUp(parsed)
                shownFromDisk = true
                if (!pageEntered) {
                    // 首次进入页面：骨架屏直接换成内容
                    rendered[tabKey] = parsed
                    loading = false
                    pageEntered = true
                } else {
                    loading = false
                }
            }
        }

        // ③ 网络（立刻发起；直连接口约 400ms）
        val json = when (mode) {
            0 -> DqRankApi.standing(comp.id)
            1 -> DqRankApi.personRanking(comp.id, metric)
            else -> DqRankApi.teamRanking(comp.id, metric)
        }
        if (json != null) {
            val parsed = parse(json)
            if (parsed.tables.isNotEmpty() || parsed.stages.isNotEmpty()) {
                DqDiskCache.write(tabKey, json)
                DqRankCache.put(tabKey, parsed)
                warmUp(parsed)
                if (shownFromDisk && rendered[tabKey] != null) {
                    // 磁盘数据已经在屏上：静默替换（不等待、不闪骨架）
                    rendered[tabKey] = parsed
                    loading = false
                } else {
                    commit(parsed)
                }
                return@LaunchedEffect
            }
        }
        if (!shownFromDisk) {
            failed = true
            loading = false
        }
    }

    fun retryTab(spec: DqPageSpec) {
        scope.launch {
            failed = false
            loading = true
            rendered.remove(spec.key)
            val compId = DQ_COMPETITIONS[spec.compIdx].id
            val m = if (spec.mode == 1) spec.personMetric else spec.teamMetric
            val json = when (spec.mode) {
                0 -> DqRankApi.standing(compId)
                1 -> DqRankApi.personRanking(compId, m)
                else -> DqRankApi.teamRanking(compId, m)
            }
            val parsed = if (json == null) DqSection() else when (spec.mode) {
                0 -> DqRankParser.parseStandingSection(json)
                1 -> DqSection(tables = DqRankParser.parsePersonRanking(json))
                else -> DqSection(tables = DqRankParser.parseTeamRanking(json))
            }
            if (parsed.tables.isNotEmpty() || parsed.stages.isNotEmpty()) {
                if (json != null) DqDiskCache.write(spec.key, json)
                DqRankCache.put(spec.key, parsed)
                warmUp(parsed)
                rendered[spec.key] = parsed
                loading = false
            } else {
                failed = true
                loading = false
            }
        }
    }

    val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding()

    FrostedHeaderLayout(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex)
            .graphicsLayer { translationX = (1f - progress.value) * size.width },
        header = { CenteredTopBar(title = title, onBack = { if (!closing) closing = true }) },
    ) { topInset ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(top = topInset)
                .padding(bottom = 24.dp + navBottom),
        ) {
            // 1.399：按层级拆分的页面过场 —— 赛事（一级）固定，只让「榜单类型 + 下方内容」滑动；
            // 榜单类型（二级）固定，只让「指标条 + 表格」滑动；指标固定，只让表格滑动。
            // 所有层都不接手势，表格自身仍可左右滑动查看列。
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    // 1.413：赛事玻璃 chip 自身上下各 4dp（前后 Spacer 相应缩减，总高不变）
                    Spacer(Modifier.height(0.dp))
                    DqCompRow(compIdx = compIdx, onCompChange = { compIdx = it })
                    Spacer(Modifier.height(4.dp))
                }
            }
            // 一级（赛事）切换：二级榜单类型 + 下方全部内容参与滑动，赛事条不动
            TabSlideSection(
                targetState = compIdx,
                tabIndex = { it },
                modifier = Modifier.fillMaxWidth(),
            ) { compPage ->
                Column(Modifier.fillMaxWidth()) {
                    // 二级 Tab（积分榜 / 球员榜 / 球队榜）固定在当前页面内，不参与切换动画
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        SortBar(
                            sorts = listOf(
                                SortTab(0, "积分榜", "standings"),
                                SortTab(1, "球员榜", "players"),
                                SortTab(2, "球队榜", "teams"),
                            ),
                            selected = when (mode) {
                                0 -> "standings"
                                1 -> "players"
                                else -> "teams"
                            },
                            hPad = 0.dp,
                            bottomPad = 0.dp,
                            glass = true,
                            onSelect = { key ->
                                mode = when (key) {
                                    "standings" -> 0
                                    "players" -> 1
                                    else -> 2
                                }
                            },
                        )
                    }
                    // 二级（榜单类型）切换：指标条（若有）+ 表格一起滑动，二级 Tab 本身不动
                    TabSlideSection(
                        targetState = mode,
                        tabIndex = { it },
                        modifier = Modifier.fillMaxWidth(),
                    ) { modePage ->
                        Column(Modifier.fillMaxWidth()) {
                            if (modePage == 0) {
                                val spec = DqPageSpec(compPage, 0, personMetric, teamMetric)
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                    Spacer(Modifier.height(12.dp))
                                    DqRankTableSlot(
                                        spec = spec,
                                        currentKey = tabKey,
                                        section = rendered[spec.key],
                                        failed = failed,
                                        onRetry = { retryTab(spec) },
                                    )
                                }
                            } else {
                                val currentMetric = if (modePage == 1) personMetric else teamMetric
                                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                    Column(Modifier.fillMaxWidth()) {
                                        // 1.413：指标玻璃 chip 自身上下各 4dp（前后 Spacer 相应缩减，总高不变）
                                        Spacer(Modifier.height(4.dp))
                                        DqMetricRow(
                                            modePage = modePage,
                                            personMetric = personMetric,
                                            teamMetric = teamMetric,
                                            onPersonMetricChange = { personMetric = it },
                                            onTeamMetricChange = { teamMetric = it },
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                }
                                // 三级指标切换：只有表格参与滑动，指标条不动
                                val metrics = if (modePage == 1) DQ_PERSON_METRICS else DQ_TEAM_METRICS
                                TabSlideSection(
                                    targetState = currentMetric,
                                    tabIndex = { m ->
                                        metrics.indexOfFirst { it.key == m }.coerceAtLeast(0)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { m ->
                                    val spec = if (modePage == 1) {
                                        DqPageSpec(compPage, 1, personMetric = m, teamMetric = teamMetric)
                                    } else {
                                        DqPageSpec(compPage, 2, personMetric = personMetric, teamMetric = m)
                                    }
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                        DqRankTableSlot(
                                            spec = spec,
                                            currentKey = tabKey,
                                            section = rendered[spec.key],
                                            failed = failed,
                                            onRetry = { retryTab(spec) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 1.399：足球数据页一级赛事条（英超 / 西甲 / 德甲…）—— 固定，不参与页面切换动画 */
@Composable
private fun DqCompRow(compIdx: Int, onCompChange: (Int) -> Unit) {
    val compCenter = rememberChipAutoCenter()
    ChipAutoCenterRow(
        center = compCenter,
        selectedIndex = compIdx,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DQ_COMPETITIONS.forEachIndexed { i, c ->
            ChipSlot(compCenter, i) {
                Box(Modifier.padding(vertical = 4.dp)) {
                    Chip(text = c.name, selected = compIdx == i, glass = true, onClick = { onCompChange(i) })
                }
            }
        }
    }
}

/** 1.399：足球数据页三级指标条（球员榜 / 球队榜）—— 固定，只切表格时不参与动画 */
@Composable
private fun DqMetricRow(
    modePage: Int,
    personMetric: String,
    teamMetric: String,
    onPersonMetricChange: (String) -> Unit,
    onTeamMetricChange: (String) -> Unit,
) {
    val metrics = if (modePage == 1) DQ_PERSON_METRICS else DQ_TEAM_METRICS
    val current = if (modePage == 1) personMetric else teamMetric
    val mIdx = metrics.indexOfFirst { it.key == current }
    val mCenter = rememberChipAutoCenter()
    ChipAutoCenterRow(
        center = mCenter,
        selectedIndex = mIdx,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        metrics.forEachIndexed { i, m ->
            ChipSlot(mCenter, i) {
                Box(Modifier.padding(vertical = 4.dp)) {
                    Chip(text = m.label, selected = current == m.key, glass = true, onClick = {
                        if (modePage == 1) onPersonMetricChange(m.key) else onTeamMetricChange(m.key)
                    })
                }
            }
        }
    }
}

/** 1.399：足球数据某一页（赛事 × 榜单类型 × 指标）的内容区，按缓存显示表格 / 失败 / 骨架 */
@Composable
private fun DqRankTableSlot(
    spec: DqPageSpec,
    currentKey: String,
    section: DqSection?,
    failed: Boolean,
    onRetry: () -> Unit,
) {
    when {
        section != null -> DqMixedContent(section)
        spec.key == currentKey && failed -> FailureView(onRetry = onRetry)
        else -> NbaTableSkeleton()
    }
}

/** 1.398：足球数据页一次切换的目标快照 */
private data class DqPageSpec(
    val compIdx: Int,
    val mode: Int,
    val personMetric: String,
    val teamMetric: String,
) {
    val key: String
        get() {
            val id = DQ_COMPETITIONS[compIdx].id
            val metric = if (mode == 1) personMetric else teamMetric
            return "${id}_${mode}" + if (mode == 0) "" else "_$metric"
        }
}

// ---------------------------------------------------------------------------
@Composable
private fun DqMixedContent(section: DqSection) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 淘汰赛各阶段：一张卡一个阶段
        section.stages.forEach { stage ->
            BracketStageCard(stage)
        }
        // 小组 / 分区名次表
        section.tables.forEach { table ->
            Column {
                if (table.title.isNotBlank()) {
                    Text(
                        table.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                }
                DqTableCard(table)
            }
        }
    }
}

/**
 * 淘汰赛**阶段卡**：标题（决赛/半决赛/四分之一决赛…）+ 每场一行
 * 「主队（右对齐） · 比分 · 客队（左对齐）」，胜者加粗、负者次要色 —— 比塞进表格更符合语义。
 */
@Composable
private fun BracketStageCard(stage: DqBracketStage) {
    val dark = isAppDarkTheme()
    val cardBg = if (dark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
    else MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.10f else 0.07f)
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(0.8.dp, cardBorder, shape),
    ) {
        Text(
            stage.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
        )
        stage.matches.forEachIndexed { i, m ->
            KnockedRow(m)
            if (i != stage.matches.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(0.5.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun KnockedRow(m: DqKnockout) {
    val strong = MaterialTheme.colorScheme.onSurface
    val weak = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            m.home,
            fontSize = 14.sp,
            fontWeight = if (m.homeWin) FontWeight.SemiBold else FontWeight.Normal,
            color = if (m.homeWin || !m.awayWin) strong else weak,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier.width(84.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                m.score.ifBlank { "–" },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        Text(
            m.away,
            fontSize = 14.sp,
            fontWeight = if (m.awayWin) FontWeight.SemiBold else FontWeight.Normal,
            color = if (m.awayWin || !m.homeWin) strong else weak,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 杯赛里的小组名次表（LazyColumn 里的一张卡，可横向滑动） */
@Composable
private fun DqTableCard(table: NbaRankTable) {
    val density = LocalDensity.current
    val dark = isAppDarkTheme()
    val cardBg = if (dark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
    else MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.10f else 0.07f)
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.07f else 0.05f)
    val zebraColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.035f else 0.022f)
    val shape = RoundedCornerShape(18.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val containerW = maxWidth
        val fontScale = density.fontScale
        val widths = remember(table, containerW, fontScale) {
            dqWidths(table, containerW, density.density, fontScale)
        }
        val nameIdx = table.headers.indexOfFirst { it == "队名" || it == "球员" || it == "球队" }
            .let { if (it >= 0) it else 1 }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cardBg)
                .border(0.8.dp, cardBorder, shape)
                .horizontalScroll(rememberScrollState()),
        ) {
            Column {
                // 表头
                Row(Modifier.height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                    table.headers.forEachIndexed { i, h ->
                        DqCell(
                            text = h,
                            width = widths.getOrElse(i) { 56.dp },
                            alignStart = i == nameIdx,
                            header = true,
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(lineColor),
                )
                // 数据行（斑马纹 + 行分隔线）
                table.rows.forEachIndexed { ri, row ->
                    Row(
                        Modifier
                            .height(48.dp)
                            .background(if (ri % 2 == 1) zebraColor else androidx.compose.ui.graphics.Color.Transparent),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEachIndexed { i, c ->
                            DqCell(
                                text = c,
                                width = widths.getOrElse(i) { 56.dp },
                                alignStart = i == nameIdx,
                            )
                        }
                    }
                    if (ri != table.rows.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(lineColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DqCell(
    text: String,
    width: Dp,
    alignStart: Boolean,
    header: Boolean = false,
) {
    Text(
        text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp),
        // 1.319：Text 没有 fontFeatureSettings 参数，统一走 TextStyle
        style = androidx.compose.ui.text.TextStyle(
            fontSize = if (header) 12.5.sp else 14.sp,
            fontWeight = if (header) FontWeight.Medium else FontWeight.Normal,
            // 等宽数字：数值列不会左右跳
            fontFeatureSettings = "tnum",
            letterSpacing = if (header) 0.2.sp else 0.sp,
            color = if (header) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 列宽：内容实测（后台已预热）→ 加内边距；总宽不足一屏时均分铺满。
 *
 * 1.317：**名称列单独放宽**。
 * 名称列（排名后的「球队 / 球员」）是加粗渲染的，同样字号下比正文宽 ~8~10%，
 * 而杯赛小组表列数多（排名/球队/赛/胜/平/负/进失/积分），按普通字重测出来的宽度
 * 会把球队名截断（真机反馈：几乎每个队名都显示不全）。这里给它额外补偿并放宽上限。
 */
private fun dqWidths(
    table: NbaRankTable,
    containerW: Dp,
    density: Float,
    fontScale: Float,
): List<Dp> {
    if (table.headers.isEmpty()) return emptyList()
    // 1.321：fontScale 折进测量（理由同 NBA 页），缓存键带上它
    val key = dqWidthKey(table) + "|fs$fontScale"
    val basePx = DqWidthCache.get(key)
        ?: NbaColWidthMeasurer.computePx(table, 12.5f, 14f, density * fontScale).also {
            DqWidthCache.put(key, it)
        }
    val nameIdx = table.headers.indexOfFirst { it == "队名" || it == "球员" || it == "球队" }
        .let { if (it >= 0) it else 1 }
    // 1.320：**中文兜底估算**。
    // 只靠 Paint 实测偶尔会给出偏小的宽度（不同 ROM 的字体度量差异），
    // 于是长中文名被截成「阿尔巴…」。这里再按字符数估一遍，取两者较大值：
    //  · 中文/全角按 1.0 个字号宽
    //  · 其余（数字/字母）按 0.55 个字号宽
    fun estimateDp(text: String): Float {
        var cjk = 0
        var other = 0
        for (ch in text) {
            if (ch.code > 0x2E80) cjk++ else other++
        }
        return (cjk * 1.0f + other * 0.55f) * 14f * fontScale
    }
    val longestName = table.rows.asSequence()
        .map { it.getOrNull(nameIdx).orEmpty() }
        .maxByOrNull { it.length } ?: ""

    var list = basePx.mapIndexed { i, px ->
        var dp = (px / density).dp + 18.dp
        if (i == nameIdx) {
            val est = estimateDp(longestName).dp
            if (est > dp) dp = est
            dp = dp.coerceIn(72.dp, 260.dp)
        } else {
            dp = dp.coerceIn(46.dp, 140.dp)
        }
        dp
    }
    val total = list.fold(0.dp) { a, d -> a + d }
    if (total < containerW && list.isNotEmpty()) {
        val extra = (containerW - total) / list.size
        list = list.map { it + extra }
    }
    return list
}

/**
 * 1.318：足球数据自己的列宽缓存。
 *
 * 不复用 `NbaColWidthCache` 的原因：那份缓存是按「表头 + 行数」做 key 的，
 * 我们改了测量字号（12/13sp，与真实渲染一致）后，**旧条目仍然会被命中**，
 * 于是算出来的还是偏小的宽度 —— 这正是「队名依旧被截断」的隐藏原因。
 * 这里用独立的 key（额外带字号版本号），升级后自然失效。
 */
private object DqWidthCache {
    private val map = java.util.concurrent.ConcurrentHashMap<String, List<Float>>()

    fun get(key: String): List<Float>? = map[key]

    fun put(key: String, v: List<Float>) {
        if (v.isNotEmpty()) map[key] = v
    }
}

private fun dqWidthKey(table: NbaRankTable): String =
    "v3|12.5/14|" + table.headers.joinToString(",") + "|" + table.rows.size


@Composable
private fun FailureView(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "这个赛事暂无榜单数据",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "点击重试",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onRetry)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}