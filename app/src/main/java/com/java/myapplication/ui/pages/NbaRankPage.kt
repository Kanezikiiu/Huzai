package com.java.myapplication.ui.pages

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.HupuRepository
import com.java.myapplication.data.NBA_PLAYER_METRICS
import com.java.myapplication.data.NbaColWidthCache
import com.java.myapplication.data.NbaColWidthMeasurer
import com.java.myapplication.data.NbaRankParser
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 1.277：**NBA 数据**二级页（战绩排名 + 数据排名）。
 *
 * 结构大改（解决「切换卡顿」+「旧表瞬间位移」）：
 *
 *  · **头部固定**：标题栏 / 主分段 / 二级排序条 / 指标条都不再随内容滚动；
 *  · **表格区改成 LazyColumn（行虚拟化）**：行数再多也只组合可见的 ~10 行，
 *    切换表格时不再一次性重建 600 个单元格 → 这是此前卡顿的根因；
 *  · **横向滚动只有一个容器**：外层 `horizontalScroll` 包住整个 LazyColumn，
 *    避免"每行各自滚动"的发涩手感，也避免"表格容器参与 weight"导致宽度为 0；
 *  · **表头吸顶**：用 `stickyHeader`，纵向滚动时列名始终可见；
 *  · 切换 tab 时列表**立刻归位到顶部**，新旧表格不会互相"顶一下"。
 */
@Composable
internal fun NbaRankOverlay(
    repo: HupuRepository,
    title: String = "NBA 数据",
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
            withContext(NonCancellable) { progress.snapTo(1f) }
            throw e
        }
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var mode by remember { mutableIntStateOf(0) }        // 0 战绩排名 / 1 数据排名
    var standKey by remember { mutableStateOf("east") }  // east / west / division
    var rankKey by remember { mutableStateOf("players") } // players / teams
    var metric by remember { mutableStateOf(NBA_PLAYER_METRICS.first().key) }

    // 1.281：**每个 tab 各自保留一份已加载数据**（最多 2 份：当前 + 上一次）。
    // 切换时内容**在同一帧就换过去**（数据本来就在内存里），不再"tab 切了、表格稍后才变"，
    // 也不会因为清空-重建而闪一下。首次进入某个 tab 仍会走一次加载。
    val rendered = remember { androidx.compose.runtime.mutableStateMapOf<String, List<NbaRankTable>>() }
    var lastTabKey by remember { mutableStateOf("") }
    val currentSpec = NbaPageSpec(mode, standKey, rankKey, metric)
    val tabKey = currentSpec.key

    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }


    suspend fun fetchNba(spec: NbaPageSpec): List<NbaRankTable> = when {
        spec.mode == 0 -> {
            val all = repo.nbaStandings(spec.standKey == "division")
            if (spec.standKey == "division") all
            else all.filter {
                it.title.startsWith(if (spec.standKey == "east") "东部" else "西部")
            }.ifEmpty { all }
        }
        spec.rankKey == "players" -> listOfNotNull(repo.nbaPlayerStats(spec.metric))
        else -> listOfNotNull(repo.nbaTeamStats())
    }

    LaunchedEffect(mode, standKey, rankKey, metric) {
        // 本页第一次加载（从评分页进来）：用户此刻看的是骨架，直接建表即可
        val firstLoadOfPage = !entered
        if (firstLoadOfPage) {
            delay(240)
            entered = true
        }
        failed = false
        // 这个 tab 已经加载过 → 直接显示，无需 loading / 无骨架
        if (rendered.containsKey(tabKey)) {
            loading = false
            return@LaunchedEffect
        }
        loading = true

        val loaded = fetchNba(currentSpec)
        // 后台预热列宽（Paint 测量），界面组合时零测量
        if (loaded.isNotEmpty()) {
            val d = density.density
            val fs = density.fontScale
            withContext(kotlinx.coroutines.Dispatchers.Default) {
                loaded.forEach { t ->
                    val k = NbaColWidthCache.key(t) + "|v321|fs$fs"
                    if (NbaColWidthCache.get(k) == null) {
                        NbaColWidthCache.put(
                            k,
                            NbaColWidthMeasurer.computePx(t, HEAD_SP, BODY_SP, d * fs),
                        )
                    }
                }
            }
        }
        // 1.282：**切 tab 时把"建表"推迟到胶囊动画结束之后**。
        // 数据请求与列宽预热已经在后台完成，这里只推迟「把数据交给 UI 去组合」的时刻，
        // 于是动画期间主线程没有重活（掉帧被藏进骨架屏那段），切换手感就顺了。
        if (!firstLoadOfPage) delay(260)

        // 写入缓存：只保留「当前 + 上一次」两个 tab 的数据，控制内存
        rendered[tabKey] = loaded
        if (rendered.size > 2) {
            val keep = setOf(tabKey, lastTabKey)
            rendered.keys.filter { it !in keep }.forEach { rendered.remove(it) }
        }
        lastTabKey = tabKey
        loading = false
        if (loaded.isEmpty()) failed = true
    }

    fun retryTab(spec: NbaPageSpec) {
        scope.launch {
            failed = false
            loading = true
            val retried = fetchNba(spec)
            rendered[spec.key] = retried
            loading = false
            if (retried.isEmpty()) failed = true
        }
    }

    val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding()

    FrostedHeaderLayout(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex)
            .graphicsLayer { translationX = (1f - progress.value) * size.width },
        header = {
            CenteredTopBar(title = title, onBack = { if (!closing) closing = true })
        },
    ) { topInset ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(top = topInset)
                .padding(bottom = 20.dp + navBottom),
        ) {
            // 1.399：按层级拆分的页面过场 —— 一级 Tab 固定，只让「二级 Tab + 下方内容」滑动；
            // 二级 Tab 固定，只让「指标条 + 表格」滑动；指标固定，只让表格滑动。
            // 所有层都不接手势，表格自身仍可左右滑动查看列。
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(4.dp))
                    NbaModeRow(mode = mode, onModeChange = { mode = it })
                    Spacer(Modifier.height(8.dp))
                }
            }
            // 一级切换：二级 Tab + 下方全部内容参与滑动，一级 Tab 不动
            TabSlideSection(
                targetState = mode,
                tabIndex = { it },
                modifier = Modifier.fillMaxWidth(),
            ) { modePage ->
                Column(Modifier.fillMaxWidth()) {
                    // 二级 Tab（固定在当前页面内，不参与二级 / 三级切换动画）
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        if (modePage == 0) {
                            SortBar(
                                sorts = listOf(
                                    SortTab(0, "东部", "east"),
                                    SortTab(1, "西部", "west"),
                                    SortTab(2, "按赛区", "division"),
                                ),
                                selected = standKey,
                                hPad = 0.dp,
                                bottomPad = 0.dp,
                                glass = true,
                                onSelect = { standKey = it },
                            )
                        } else {
                            SortBar(
                                sorts = listOf(
                                    SortTab(0, "球员", "players"),
                                    SortTab(1, "球队", "teams"),
                                ),
                                selected = rankKey,
                                hPad = 0.dp,
                                bottomPad = 0.dp,
                                glass = true,
                                onSelect = { rankKey = it },
                            )
                        }
                    }
                    if (modePage == 0) {
                        // 二级切换：只有表格参与滑动（一级 / 二级 Tab 都不动）
                        TabSlideSection(
                            targetState = standKey,
                            tabIndex = { sk -> NBA_STAND_ORDER.indexOf(sk).coerceAtLeast(0) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { sk ->
                            val spec = NbaPageSpec(0, sk, rankKey, metric)
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                Spacer(Modifier.height(10.dp))
                                NbaRankTableSlot(
                                    spec = spec,
                                    currentKey = tabKey,
                                    tables = rendered[spec.key],
                                    failed = failed,
                                    onRetry = { retryTab(spec) },
                                )
                            }
                        }
                    } else {
                        // 二级切换（球员 / 球队）：指标条 + 表格一起滑动，二级 Tab 本身不动
                        TabSlideSection(
                            targetState = rankKey,
                            tabIndex = { rk -> if (rk == "players") 0 else 1 },
                            modifier = Modifier.fillMaxWidth(),
                        ) { rk ->
                            Column(Modifier.fillMaxWidth()) {
                                if (rk == "players") {
                                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                        Column(Modifier.fillMaxWidth()) {
                                            // 1.413：指标 chip 自身上下各 4dp（前后 Spacer 相应减 4dp，总高不变）给按压形变留余量
                                            Spacer(Modifier.height(4.dp))
                                            NbaMetricRow(metric = metric, onMetricChange = { metric = it })
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                    // 三级指标切换：只有表格参与滑动，指标条不动
                                    TabSlideSection(
                                        targetState = metric,
                                        tabIndex = { m ->
                                            NBA_PLAYER_METRICS.indexOfFirst { it.key == m }.coerceAtLeast(0)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { m ->
                                        val spec = NbaPageSpec(1, standKey, "players", m)
                                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                            NbaRankTableSlot(
                                                spec = spec,
                                                currentKey = tabKey,
                                                tables = rendered[spec.key],
                                                failed = failed,
                                                onRetry = { retryTab(spec) },
                                            )
                                        }
                                    }
                                } else {
                                    val spec = NbaPageSpec(1, standKey, "teams", metric)
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                        Spacer(Modifier.height(10.dp))
                                        NbaRankTableSlot(
                                            spec = spec,
                                            currentKey = tabKey,
                                            tables = rendered[spec.key],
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

/** 1.399：NBA 数据页一级 Tab 行（战绩排名 / 数据排名）—— 固定，不参与页面切换动画 */
@Composable
private fun NbaModeRow(mode: Int, onModeChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip(text = "战绩排名", selected = mode == 0, glass = true) { onModeChange(0) }
        Chip(text = "数据排名", selected = mode == 1, glass = true) { onModeChange(1) }
    }
}

/** 1.399：NBA 数据页三级指标条（仅球员榜）—— 固定，只切表格时不参与动画 */
@Composable
private fun NbaMetricRow(metric: String, onMetricChange: (String) -> Unit) {
    val metricCenter = rememberChipAutoCenter()
    val metricIdx = NBA_PLAYER_METRICS.indexOfFirst { it.key == metric }
    ChipAutoCenterRow(
        center = metricCenter,
        selectedIndex = metricIdx,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NBA_PLAYER_METRICS.forEachIndexed { i, m ->
            ChipSlot(metricCenter, i) {
                Box(Modifier.padding(vertical = 4.dp)) {
                    Chip(
                        text = m.label,
                        selected = metric == m.key,
                        glass = true,
                        onClick = { onMetricChange(m.key) },
                    )
                }
            }
        }
    }
}

/** 1.399：某一页（战绩 / 球员指标 / 球队）的表格内容区，按数据缓存显示表格 / 失败 / 骨架 */
@Composable
private fun NbaRankTableSlot(
    spec: NbaPageSpec,
    currentKey: String,
    tables: List<NbaRankTable>?,
    failed: Boolean,
    onRetry: () -> Unit,
) {
    when {
        tables != null -> NbaTablesContent(tables, sortable = spec.key.startsWith("1_"))
        spec.key == currentKey && failed -> Column(
            Modifier.fillMaxWidth().padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("加载失败", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        else -> NbaTableSkeleton()
    }
}

/** 1.398：NBA 数据页一次切换的目标快照 */
private data class NbaPageSpec(
    val mode: Int,
    val standKey: String,
    val rankKey: String,
    val metric: String,
) {
    val key: String get() = "${mode}_${standKey}_${rankKey}_$metric"
}

private val NBA_STAND_ORDER = listOf("east", "west", "division")

private val RANK_W: Dp = 34.dp
private val NAME_W: Dp = 96.dp
private val NUM_W: Dp = 62.dp
// 1.319：表格重设计 —— 行高 44→48、表头 44→46，配合正文 12→14sp
private val HEADER_H: Dp = 46.dp
private val ROW_H: Dp = 48.dp
/** 表体字号（与列宽测量保持一致） */
private const val BODY_SP = 14f
private const val HEAD_SP = 12.5f

/**
 * 1.277：**虚拟化表格**。
 *
 * - 外层**一个** `horizontalScroll` 包住整个 `LazyColumn`（横向只有一个手势消费方）；
 * - `LazyColumn` 只组合可见行（行数再多也不卡）；
 * - 每张表的表头用 `stickyHeader` 吸顶。
 */
/**
 * 1.399：NBA / 足球数据页的表格主体（无内部纵向滚动、无 Tab 头）。
 * 页面级纵向滚动由外层统一负责；这里只拼表格卡片，横滑状态仍按表独立保留。
 */
@Composable
internal fun NbaTablesContent(
    tables: List<NbaRankTable>,
    sortable: Boolean,
) {
    if (tables.isEmpty()) return
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val containerW = maxWidth
        val fontScale = density.fontScale
        val widthMap = remember(tables, containerW, fontScale) {
            tables.map { t -> computeWidths(t, containerW, density.density, fontScale) }
        }
        // 1.319：改成「白卡 + 细描边 + 行分隔线 + 斑马纹」——
        // 之前的整块灰底（#EEF0F3）既不贴合全站 iOS 风格，字也压不住。
        val dark = isAppDarkTheme()
        val cardBg = if (dark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
        else MaterialTheme.colorScheme.surface
        val cardBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.10f else 0.07f)
        val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.07f else 0.05f)
        val zebraColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.035f else 0.022f)
        val tableShape = RoundedCornerShape(18.dp)

        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            tables.forEachIndexed { ti, table ->
                // 1.284：**每张表各自的横向滚动状态**。
                val hScroll = remember(ti) { ScrollState(0) }
                val widths = widthMap[ti]
                val nameIdx = table.headers.indexOfFirst {
                    it == "队名" || it == "球员" || it == "球队"
                }.let { if (it >= 0) it else 1 }

                var sortCol by remember(ti) { mutableIntStateOf(-1) }
                var sortDesc by remember(ti) { mutableStateOf(true) }
                val rows = remember(table.rows, sortCol, sortDesc) {
                    if (sortCol < 0) table.rows
                    else table.rows.sortedBy { row ->
                        val v = row.getOrNull(sortCol)?.let { NbaRankParser.numeric(it) }
                            ?: Double.NEGATIVE_INFINITY
                        if (sortDesc) -v else v
                    }
                }
                val arrowW = if (sortCol < 0) 0.dp else 12.dp

                Column {
                    // 标题：只有多表（按赛区）时才显示，东部/西部单表不显示
                    if (tables.size > 1 && table.title.isNotBlank()) {
                        Text(
                            table.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(tableShape)
                            .background(cardBg)
                            .border(0.8.dp, cardBorder, tableShape)
                            .horizontalScroll(hScroll),
                    ) {
                        Column {
                            Row(Modifier.height(HEADER_H), verticalAlignment = Alignment.CenterVertically) {
                                table.headers.forEachIndexed { i, h ->
                                    HeadCell(
                                        text = h,
                                        width = widths.getOrElse(i) { NUM_W } +
                                            if (i == sortCol) arrowW else 0.dp,
                                        alignStart = i == nameIdx,
                                        clickable = sortable && table.sortable && i != 0 && i != nameIdx,
                                        active = sortable && sortCol == i,
                                        desc = sortDesc,
                                    ) {
                                        if (sortCol == i) sortDesc = !sortDesc else {
                                            sortCol = i
                                            sortDesc = true
                                        }
                                    }
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(lineColor),
                            )
                            rows.forEachIndexed { ri, row ->
                                Row(
                                    Modifier
                                        .height(ROW_H)
                                        .background(if (ri % 2 == 1) zebraColor else androidx.compose.ui.graphics.Color.Transparent),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    row.forEachIndexed { i, c ->
                                        BodyCell(
                                            text = c,
                                            width = widths.getOrElse(i) { NUM_W } +
                                                if (i == sortCol && sortable && table.sortable) arrowW else 0.dp,
                                            alignStart = i == nameIdx,
                                            bold = false,
                                        )
                                    }
                                }
                                if (ri != rows.lastIndex) {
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
        }
    }
}

/** 列宽：内容基础宽度（后台已预热）→ 加内边距 → 铺满均分 */
private fun computeWidths(
    table: NbaRankTable,
    containerW: Dp,
    density: Float,
    fontScale: Float,
): List<Dp> {
    if (table.headers.isEmpty()) return emptyList()
    val nameIdx = table.headers.indexOfFirst {
        it == "队名" || it == "球员" || it == "球队"
    }.let { if (it >= 0) it else 1 }
    // 1.321：测量口径 = 渲染口径。
    // 系统字体放大时 sp 会按 fontScale 放大，而 Paint 的 textSize 只认 px ——
    // 之前没乘 fontScale，于是"大字体用户"的列宽偏窄、内容被截断。
    // 这里把 fontScale 折进 px 测量（随后再 /density 换回 dp），并且缓存键带上它。
    val key = NbaColWidthCache.key(table) + "|v321|fs$fontScale"
    val basePx = NbaColWidthCache.get(key)
        ?: NbaColWidthMeasurer.computePx(table, HEAD_SP, BODY_SP, density * fontScale).also {
            NbaColWidthCache.put(key, it)
        }
    val base = table.headers.indices.map { i ->
        val needDp = (basePx.getOrElse(i) { 0f } / density).dp
        (needDp + 18.dp).coerceIn(
            if (i == 0) 34.dp else if (i == nameIdx) 64.dp else 48.dp,
            if (i == nameIdx) 240.dp else 140.dp,
        )
    }
    val total = base.fold(0.dp) { acc, d -> acc + d }
    return if (containerW > total && base.isNotEmpty()) {
        val extra = (containerW - total) / base.size
        base.map { it + extra }
    } else {
        base
    }
}

@Composable
private fun HeadCell(
    text: String,
    width: Dp,
    alignStart: Boolean = false,
    clickable: Boolean = false,
    active: Boolean = false,
    desc: Boolean = true,
    onClick: () -> Unit = {},
) {
    val color = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    BasicText(
        text = if (active) text + if (desc) " ▾" else " ▴" else text,
        style = TextStyle(
            fontSize = 12.5.sp,
            color = color,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 0.2.sp,
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
        ),
        maxLines = 1,
        modifier = Modifier
            .width(width)
            .then(if (clickable) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    )
}

@Composable
private fun BodyCell(
    text: String,
    width: Dp,
    alignStart: Boolean = false,
    bold: Boolean = false,
) {
    BasicText(
        text = text,
        style = TextStyle(
            fontSize = 14.sp,
            color = if (bold) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal,
            // 等宽数字：数值列不会因为数字宽度不同而左右跳
            fontFeatureSettings = "tnum",
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 4.dp),
    )
}

/**
 * 表格式骨架：与真实表格同底色、同行高（替换时不跳动），
 * 表头不再整行加深（避免"屏幕花一下"的观感）。
 */
@Composable
internal fun NbaTableSkeleton(rows: Int = 10) {
    val c = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Row(
                Modifier.fillMaxWidth().height(HEADER_H).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Bar(44.dp, 13.dp, c.copy(alpha = 0.10f))
                Spacer(Modifier.weight(1f))
                Bar(52.dp, 13.dp, c.copy(alpha = 0.10f))
            }
            repeat(rows) {
                Row(
                    Modifier.fillMaxWidth().height(ROW_H).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Bar(64.dp, 13.dp, c.copy(alpha = 0.08f))
                    Spacer(Modifier.weight(1f))
                    Bar(34.dp, 13.dp, c.copy(alpha = 0.06f))
                }
            }
        }
    }
}

@Composable
private fun Bar(w: Dp, h: Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .width(w)
            .height(h)
            .clip(RoundedCornerShape(h / 2))
            .background(color),
    )
}