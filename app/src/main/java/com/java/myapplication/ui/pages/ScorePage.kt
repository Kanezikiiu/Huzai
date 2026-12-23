package com.java.myapplication.ui.pages

import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import com.java.myapplication.ui.components.SheetGrabber
import com.java.myapplication.ui.components.rememberSheetSideInset
import com.java.myapplication.ui.components.sheetTopCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import com.java.myapplication.ui.components.animateChipCenterTo
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.java.myapplication.ui.glass.LiquidGlassDialog
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.java.myapplication.data.HupuCommonSubject
import com.java.myapplication.data.HupuCommonTree
import com.java.myapplication.data.HupuImage
import com.java.myapplication.data.HupuMatch
import com.java.myapplication.data.HupuMatchApi
import com.java.myapplication.data.HotSport
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.ui.components.HupuIcons
import com.java.myapplication.ui.components.LiquidIconButton
import com.java.myapplication.ui.glass.LiquidButton
import com.java.myapplication.ui.glass.buttonBorder
import com.java.myapplication.ui.glass.buttonFill
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.java.myapplication.data.isLocalStickerUrl
import com.java.myapplication.data.HupuMatchDay
import com.java.myapplication.data.HupuMatchTeam
import com.java.myapplication.data.HupuPlayerScore
import com.java.myapplication.data.HupuRepository
import com.java.myapplication.data.HupuUiSignals
import com.java.myapplication.data.HupuScoreGroup
import com.java.myapplication.data.HupuScoreItem
import com.java.myapplication.data.HupuScoreTree
import com.java.myapplication.data.HupuAccount
import com.java.myapplication.data.HupuSelfDetail
import com.java.myapplication.data.GrandExpandState
import com.java.myapplication.data.flattenWithDescendants
import com.java.myapplication.data.ScoreCommentState
import com.java.myapplication.data.mergeWithOptimistic
import com.java.myapplication.data.nbaBeijingDate
import com.java.myapplication.data.isNbaStatsSupported
import com.java.myapplication.ui.components.Chip
import com.java.myapplication.ui.components.ErrorRetry
import com.java.myapplication.ui.components.PageHeader
import com.java.myapplication.ui.glass.FrostedHeaderLayout
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.SkeletonHome
import com.java.myapplication.ui.components.SkeletonSchedule
import com.java.myapplication.ui.components.SkeletonScoreCards
import com.java.myapplication.ui.components.normalizeCover
import com.java.myapplication.ui.components.tabSwipeSwitch
import com.java.myapplication.ui.components.TabSlideContent
import com.java.myapplication.ui.components.rememberTabSwipeState
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.java.myapplication.ui.components.chipBarClip
import com.java.myapplication.ui.components.HuzaiToast

/**
 * 评分页：6 大电竞项目赛程 + 选手评分（浏览，打分需登录暂不做）
 * 数据：match-api.hupu.com 匿名接口（实测可用）
 */
/** 1.224o：matchId → 赛程项（进程内缓存）。同一场比赛重复打开时**秒开**，不必再走网络换算评分钥匙。 */
private val matchByIdCache = mutableMapOf<String, HupuMatch>()

@Composable
fun ScorePage(
    modifier: Modifier = Modifier,
    /**
     * 1.224o：**内嵌模式**。传非 null 时本页只渲染「选手 / 对局」详情浮层（不渲染评分首页），
     * 并立即打开该深链 —— 供帖子正文的超链接在**帖子页内**盖一层原生评分页使用：
     * 返回只回帖子、不切 Tab、计数天然正确。
     */
    embedded: HupuUiSignals.ScoreDeepLink? = null,
    /** 内嵌模式下，详情浮层退场结束（父级据此卸载本内嵌页） */
    onEmbeddedClosed: () -> Unit = {},
) {
    val repo = remember { HupuRepository() }
    // 1.191: 记录层——供 Liquid Glass 弹窗采样背后像素（挂在内容层上，弹窗在其后）
    // 1.191: 先铺一层不透明页面底色再画内容——与 ThreadDetailPage 的
    // actionBackdrop 同一套做法。记录层若透明，卡片会显得「非常透明」
    val dialogBg = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop {
        drawRect(dialogBg)
        drawContent()
    }
    // 评分频道（即时生效）：订阅 scoreGamesVersion——ScorePickerPage 每次保存后
    // version+1，此处 remember 重算，横滑条立即增删/重排，无需重启或重进页面
    val effectiveGames = remember(HupuPrefs.scoreGamesVersion) {
        HupuPrefs.effectiveScoreGames(HupuMatchApi.GAMES)
    }
    // 1.192: 「虎扑评分」隐藏开关——隐藏后横滑条不再显示它
    // （设置页已保证「虎扑评分 + 已选赛事」≥1；这里再兜底：赛事为空时仍显示，页面不会 0 tab）
    val commonHidden = remember(HupuPrefs.scoreGamesVersion) { HupuPrefs.isScoreCommonHidden() }
    val showCommon = !commonHidden || effectiveGames.isEmpty()
    // 项目横滑条单选（默认英雄联盟）
    var selectedGame by remember { mutableStateOf(HupuMatchApi.GAMES.first().first) }
    // 各项目的赛程缓存（切回不重载）
    val schedules = remember { mutableStateMapOf<String, List<HupuMatchDay>>() }
    // 电竞项目赛程的加载态（按频道记）：进电竞 chip 时由 onClick/LaunchedEffect 同步置位
    // 1.373: 原来是单个 loadingGame 槽位 —— 后台预取相邻频道时会把当前页的加载态顶掉
    //（当前页还在拉 → refreshing 变 false → 闪一下 ErrorRetry）。改成按频道 id 记。
    val loadingGames = remember { mutableStateMapOf<String, Boolean>() }
    // 1.370: 拖动时邻页一露头就预加载赛程 → 记下发过预加载的 game id，防重复
    val preloadingGames = remember { mutableSetOf<String>() }
    var refreshTick by remember { mutableIntStateOf(0) }
    var refreshVersion by remember { mutableIntStateOf(0) }

    // ---------- 比赛详情二级页（盖入式；状态外置：返回再进不重载） ----------
    val scope = rememberCoroutineScope()
    var openedMatch by remember { mutableStateOf<HupuMatch?>(null) }
    // 1.192: 本层「已计数」标记——连点多个条目时 enter 只发生一次，防 Tab 栏计数泄漏
    var matchEntered by remember { mutableStateOf(false) }
    var detailClosing by remember { mutableStateOf(false) }
    var detailLoading by remember { mutableStateOf(false) }
    val matchTrees = remember { mutableStateMapOf<String, HupuScoreTree>() }
    // 服务端分组（getSubGroups）：flat 结构的「全部/队名/趣评」分类条数据源（官方所有赛事通用）
    val matchGroups = remember { mutableStateMapOf<String, List<HupuScoreGroup>>() }
    // 分组成员缓存（groupAndSubNodes，按 rootNodeId → groupId 键）
    val groupMembers = remember { mutableStateMapOf<Long, List<HupuScoreItem>>() }

    // ---------- 选手详情三级页（盖入式；评分分布 + 热评 + 评论流） ----------
    var openedPlayer by remember { mutableStateOf<HupuScoreItem?>(null) }
    // 1.192: 本层「已计数」标记——连点多个条目时 enter 只发生一次，防 Tab 栏计数泄漏
    var playerEntered by remember { mutableStateOf(false) }
    // 评论排序（官方 queryType：brightest=最亮 / latest=最晚 / earliest=最早）。
    // 默认最亮（对齐官方客户端）；每位选手打开时重置为默认。
    var playerSort by remember { mutableStateOf(HupuPrefs.loadDefaultScoreSort()) }
    // 排序是否处于默认态：仅默认态下「最亮无评论」才自动降级到最晚，
    // 用户手动切到最亮且为空时保持空态（不抢用户的操作）
    var playerSortIsDefault by remember { mutableStateOf(true) }
    // 各排序的评论缓存（key = "bizType-bizId-queryType"，切排序/切选手互不干扰、返回不重载）
    val playerComments = remember { mutableStateMapOf<String, ScoreCommentState>() }
    // 1.59 切排序「留旧显示」：displaySort=数据源索引（新排序数据到位才切换），
    // playerSort=排序条高亮（点击即时反馈）；switching=切换加载中角标
    var playerDisplaySort by remember { mutableStateOf(HupuPrefs.loadDefaultScoreSort()) }
    var playerSwitching by remember { mutableStateOf(false) }
    var playerClosing by remember { mutableStateOf(false) }
    var playerLoading by remember { mutableStateOf(false) }
    var playerLoadingMore by remember { mutableStateOf(false) }
    val selfDetails = remember { mutableStateMapOf<String, HupuSelfDetail>() }

    // ---------- 评分评论楼中楼 sheet（subCommentList 全量；母评论 → 子回复流） ----------
    var scoreSubSheet by remember { mutableStateOf<SubCommentSheetData?>(null) }
    var subSheetLoading by remember { mutableStateOf(false) }
    var subSheetLoadingMore by remember { mutableStateOf(false) }
    var subSheetClosing by remember { mutableStateOf(false) }
    // 楼中楼内排序（1.2xx：跟随「默认排序」设置；官方 sheet 默认 brightest）
    var subSheetSort by remember { mutableStateOf(HupuPrefs.loadDefaultScoreSort()) }
    // 各母评论的子回复缓存（key="bizType-bizId-parentCommentId-sortKey"，切排序互不干扰）
    val subComments = remember { mutableStateMapOf<String, ScoreCommentState>() }
    // ---------- 1.64 评分 & 点亮（登录态；key 与 PlayerDetailPage 的 litKey 同构） ----------
    // 提示条（点亮/打分结果；2600ms 自动清除，点击立即消失——与帖子详情页同手感）
    // 打分面板（按选手键控：同一时间只挂一个打开位）
    var scorePanelOpen by remember { mutableStateOf(false) }
    var scorePanelKey by remember { mutableStateOf("") }
    var scorePanelSubmitting by remember { mutableStateOf(false) }
    // 本会话已提交的评分（打分成功即时回显；k=选手键）
    val myScores = remember { mutableStateMapOf<String, Int>() }
    // 点亮状态（k=litKey = subjectId:commentId；本地乐观值优先于 hasLight）
    val scoreLightState = remember { mutableStateMapOf<String, Boolean>() }
    fun lightKey(c: com.java.myapplication.data.HupuScoreComment): String =
        (c.subjectId.ifEmpty { c.commentId }) + ":" + c.commentId
    fun subCacheKey(bizType: String, bizNo: String, pid: String, sort: String): String =
        "sub-$bizType-$bizNo-$pid-$sort"

    // ---------- 1.145 评分评论回复（登录态；回复嵌套进被回复评论的楼中楼） ----------
    var scoreReplyTarget by remember { mutableStateOf<com.java.myapplication.data.HupuScoreComment?>(null) }
    var scoreReplyText by remember { mutableStateOf("") }
    var scoreReplySending by remember { mutableStateOf(false) }
    // 1.150: 本机刚发送的回复（乐观层）：key = 被回复评论 commentId。
    // 服务端有延迟（实测发送后不会立刻出现在列表里），本地先上屏；条目用服务端回包的真实
    // commentId 作 id，服务端稍后返回同一条时按 id 去重——修复 1.148「两条我的回复」。
    val optimisticScoreReplies = remember {
        mutableStateMapOf<String, List<com.java.myapplication.data.HupuScoreComment>>()
    }

    // ---------- 1.146 回复框扩展（对齐帖子回复框：表情/表情包/图片） ----------
    // 图片附件（Uri，最多 9 张；发送时顺序上传换 URL）
    var scoreReplyImages by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var scoreReplyImageUploading by remember { mutableStateOf(false) }
    // 表情面板（覆盖式：贴屏底，键盘盖其上；高度 = IME 峰值）
    var scoreReplyEmojiOpen by remember { mutableStateOf(false) }
    var scoreReplyEmojiTab by remember { mutableStateOf(0) }
    var scoreStickerAdding by remember { mutableStateOf(false) }
    var scoreStickerToDelete by remember { mutableStateOf<com.java.myapplication.data.HupuSticker?>(null) }
    // IME 峰值跟踪（ViewTree insets 监听器，非组合 API——键盘动画每帧零组合开销）
    var scoreReplyLastImePx by remember { mutableStateOf(0) }
    // 面板→键盘切换（点输入框先升键盘，IME 到面板高才撤面板——零跳变）
    var scorePanelToKeyboardPending by remember { mutableStateOf(false) }
    var scorePanelTargetPx by remember { mutableStateOf(0) }
    val scoreCtx = androidx.compose.ui.platform.LocalContext.current
    val scoreDensity = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        val view = (scoreCtx as? android.app.Activity)?.window?.decorView
        val cb = android.view.View.OnApplyWindowInsetsListener { v, insets ->
            val ime = androidx.core.view.WindowInsetsCompat.toWindowInsetsCompat(insets, v)
                .getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom
            if (ime > scoreReplyLastImePx) scoreReplyLastImePx = ime
            insets
        }
        if (view != null) view.setOnApplyWindowInsetsListener(cb)
        onDispose {
            if (view != null) view.setOnApplyWindowInsetsListener(null)
        }
    }
    // 图片选择器（多选，最多 9 张）
    val scorePickImages = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) scoreReplyImages = (scoreReplyImages + uris).distinct().take(9)
    }
    // 表情包下载落盘 → 图片附件（对齐帖子 insertSticker）
    fun scoreInsertSticker(s: com.java.myapplication.data.HupuSticker) {
        if (scoreStickerAdding) return
        scoreStickerAdding = true
        scope.launch {
            HupuPrefs.stickerToast = "表情包处理中…"
            // 1.165: 本地导入的表情直接读盘；远程收藏的表情走下载
            val bytes = if (isLocalStickerUrl(s.url)) {
                runCatching { java.io.File(s.url.removePrefix("file://")).readBytes() }.getOrNull()
            } else {
                // 1.191: adoutu 图片有防盗链，下载必须带 Referer（虎扑图床返回 null → 原样请求）
                HupuAccount.downloadImageBytes(s.url, com.java.myapplication.data.stickerReferer(s.url))
            }
            if (bytes == null || bytes.isEmpty()) {
                scoreStickerAdding = false
                HupuPrefs.stickerToast = "表情包下载失败"
                return@launch
            }
            val lower = s.url.lowercase()
            val ext = when {
                lower.contains(".gif") -> "gif"
                lower.contains(".png") -> "png"
                lower.contains(".webp") -> "webp"
                else -> "jpg"
            }
            val file = try {
                val dir = java.io.File(scoreCtx.cacheDir, "stickers").apply { mkdirs() }
                val f = java.io.File(dir, "sticker_" + System.currentTimeMillis() + "." + ext)
                f.writeBytes(bytes)
                f
            } catch (e: Exception) {
                scoreStickerAdding = false
                HupuPrefs.stickerToast = "表情包写入失败：" + (e.message ?: e.javaClass.simpleName)
                return@launch
            }
            scoreReplyImages = scoreReplyImages + android.net.Uri.fromFile(file)
            scoreStickerAdding = false
            HupuPrefs.stickerToast = "已加入图片，发送时随回复一起上传"
        }
    }
    // 面板→键盘翻转超时兜底（800ms 无 IME 变化直接切换——悬浮键盘等场景）
    LaunchedEffect(scorePanelToKeyboardPending) {
        if (!scorePanelToKeyboardPending) return@LaunchedEffect
        if (scoreReplyLastImePx <= 0) {
            if (scoreReplyEmojiOpen) scoreReplyEmojiOpen = false
            scorePanelToKeyboardPending = false
            return@LaunchedEffect
        }
        withTimeoutOrNull(800) {
            androidx.compose.runtime.snapshotFlow { scorePanelToKeyboardPending }.first { !it }
        }
        if (scorePanelToKeyboardPending && scoreReplyEmojiOpen) scoreReplyEmojiOpen = false
        scorePanelToKeyboardPending = false
    }
    // 收藏表情包 toast 自动消失（2s）
    LaunchedEffect(HupuPrefs.stickerToast) {
        val t = HupuPrefs.stickerToast
        if (t != null) {
            kotlinx.coroutines.delay(2000)
            if (HupuPrefs.stickerToast == t) HupuPrefs.stickerToast = null
        }
    }
    // 回复框关闭统一复位表情面板（点空白/发送/返回，防止下次打开键盘+面板同时出现）
    LaunchedEffect(scoreReplyTarget) {
        if (scoreReplyTarget == null) {
            scoreReplyEmojiOpen = false
            scorePanelToKeyboardPending = false
        }
    }

    // ---------- 虎扑通用评分（非赛事体系）：独立 chip + 主题卡流 + 主题详情 overlay ----------
    // 默认选中虎扑评分（用户指定）
    // 1.192: 「虎扑评分」被隐藏时，默认直接落在第一个赛事上
    var commonOpen by remember { mutableStateOf(!HupuPrefs.isScoreCommonHidden()) }
    var commonSubjects by remember { mutableStateOf<List<HupuCommonSubject>>(emptyList()) }
    var commonLoading by remember { mutableStateOf(false) }
    var commonFailed by remember { mutableStateOf(false) }
    var commonScrollTick by remember { mutableIntStateOf(0) } // 1.179: 虎扑评分刷新完回顶信号
    var openedCommon by remember { mutableStateOf<HupuCommonSubject?>(null) }
    // 1.192: 本层「已计数」标记——连点多个条目时 enter 只发生一次，防 Tab 栏计数泄漏
    var commonEntered by remember { mutableStateOf(false) }
    var commonClosing by remember { mutableStateOf(false) }
    var commonDetailLoading by remember { mutableStateOf(false) }
    var commonLoadingMore by remember { mutableStateOf(false) }
    val commonTrees = remember { mutableStateMapOf<String, HupuCommonTree>() }

    fun openMatch(m: HupuMatch) {
        // 1.196：国际足球的赛程项没有 outBizNo——先盖章式打开（骨架屏第一帧），
        // 再后台换取评分钥匙并回填；LaunchedEffect(openedMatch?.scoreBizNo) 会在
        // scoreBizNo 落地后自动续拉评分树，用户体验与其它赛事一致。
        if (m.scoreBizType == HupuMatchApi.FOOTBALL_MATCH && m.scoreBizNo == null) {
            detailClosing = false
            if (!matchEntered) { matchEntered = true; SecondaryPage.enter() }
            openedMatch = m
            detailLoading = true
            scope.launch {
                val no = repo.footballScoreNo(m.matchId)
                if (openedMatch?.matchId != m.matchId) return@launch // 已切到别的比赛，丢弃结果
                if (no != null) {
                    openedMatch = m.copy(scoreBizNo = no)
                } else {
                    detailLoading = false // 换取失败：交给 overlay 的失败态
                }
            }
            return
        }
        if (m.scoreBizNo == null) return
        val key = "${m.scoreBizType}-${m.scoreBizNo}"
        detailClosing = false
        if (!matchEntered) { matchEntered = true; SecondaryPage.enter() }
        openedMatch = m
        // 加载态在交互瞬间同步置位（自定义频道同款策略）：无缓存 → 骨架屏第一帧
        // 就出现；失败态只在网络真正失败后才出现，打开瞬间不再闪「加载失败」
        detailLoading = !matchTrees.containsKey(key)
    }

    fun closeMatch() {
        // 先播返回动画（overlay 滑回右侧），动画结束后真正移除
        detailClosing = true
    }

    fun openPlayer(p: HupuScoreItem) {
        val key = "${p.bizType}-${p.bizId}"
        playerClosing = false
        if (!playerEntered) { playerEntered = true; SecondaryPage.enter() }
        // 每位选手都从「默认排序」设置开始（排序选择不跨选手沿用）
        val defaultSort = HupuPrefs.loadDefaultScoreSort()
        playerSort = defaultSort
        playerDisplaySort = defaultSort
        playerSwitching = false
        playerSortIsDefault = true
        openedPlayer = p
        // 同上：同步置位，骨架屏第一帧出现，失败只在真实网络失败后出现
        playerLoading = !selfDetails.containsKey(key)
    }

    fun closePlayer() {
        playerClosing = true
    }

    /**
     * 1.224o：按 matchId 打开对局 —— **多源查找**，不区分赛事/足球。
     *
     * 官方深链的 host 五花八门（`general` / `soccerleagues` / `lol` / `kog`…），
     * 但共同点是**都能取出 matchId**。所以这里按 id 逐层找：
     *   ① 已加载过的任意频道赛程（零网络）→ ② 热门聚合（强制刷新）
     *   → ③ 足球赛程（不同源 SSR）→ ④ 足球评分钥匙兜底
     * 任一层找到就打开，全部失败才提示。
     */
    suspend fun openMatchById(matchId: String, channel: String? = null): Boolean {
        // 0) 进程内缓存优先：同一场重复打开直接秒开
        matchByIdCache[matchId]?.let { cached ->
            openMatch(cached)
            return openedMatch != null
        }

        fun find(days: List<HupuMatchDay>): HupuMatch? =
            days.flatMap { it.matches }.firstOrNull { it.matchId == matchId }

        fun tryOpen(hit: HupuMatch?): Boolean {
            if (hit == null) return false
            openMatch(hit)
            if (openedMatch == null) return false
            matchByIdCache[matchId] = hit
            return true
        }

        /** 拉某频道赛程并找（先吃缓存；[refresh] 时强制联网） */
        suspend fun searchChannel(bizId: String, refresh: Boolean = false): Boolean {
            val cachedDays = schedules[bizId]
            if (cachedDays != null && !refresh) {
                if (tryOpen(find(cachedDays))) return true
            }
            val days = repo.matchSchedule(bizId, refresh = refresh)
            if (days.isNotEmpty()) schedules[bizId] = days
            return tryOpen(find(days))
        }

        // ① 已加载过的任意频道（零网络）
        for (days in schedules.values) if (tryOpen(find(days))) return true

        val supported = HupuMatchApi.GAMES.map { it.first }
        val hint = channel?.lowercase()?.takeIf { it in supported }

        // ② 深链 host 恰好是受支持频道（如 lol）→ 只拉这一个，命中率最高、成本最低
        if (hint != null && hint != HupuMatchApi.SOCCER_ID &&
            hint != HupuMatchApi.COMMON_HOT_SPORTS_ID
        ) {
            if (searchChannel(hint, refresh = true)) return true
        }

        // ③ 热门聚合（覆盖大多数赛事；强制刷新）
        com.java.myapplication.ui.components.HuzaiToast.show("正在查找该比赛…")
        if (searchChannel(HupuMatchApi.COMMON_HOT_SPORTS_ID, refresh = true)) return true

        // ④ 足球赛程（不同源 SSR）
        if (searchChannel(HupuMatchApi.SOCCER_ID)) return true

        // ⑤ 其余所有受支持频道（缓存优先，没加载过的才联网；命中即止）
        for (id in supported) {
            if (id == HupuMatchApi.COMMON_HOT_SPORTS_ID || id == HupuMatchApi.SOCCER_ID) continue
            if (id == hint) continue
            if (searchChannel(id)) return true
        }

        // ⑥ 兜底：现换评分钥匙（赛程里没有 scoreItemKey 的赛事）
        val no = repo.footballScoreNo(matchId)
        if (!no.isNullOrBlank()) {
            openMatch(
                HupuMatch(
                    matchId = matchId,
                    statusDesc = "",
                    status = "",
                    matchType = "",
                    introduction = "",
                    matchName = "",
                    startTimeText = "",
                    startTimestamp = 0L,
                    scoreCountText = "",
                    home = null,
                    away = null,
                    winnerMemberId = null,
                    playerScore = null,
                    scoreBizType = HupuMatchApi.FOOTBALL_MATCH,
                    scoreBizNo = no,
                ),
            )
            if (openedMatch != null) return true
        }

        com.java.myapplication.ui.components.HuzaiToast.show("没找到这场比赛")
        return false
    }

    /**
     * 1.224o：**内嵌模式** —— 父级（帖子正文）已经决定「在当前页面展开」，
     * 这里直接打开传入的详情。不经过全局信号、不切 Tab，
     * 所以返回只回帖子、二级页计数天然正确。
     */
    LaunchedEffect(embedded) {
        val req = embedded ?: return@LaunchedEffect
        val opened = when (req) {
            is HupuUiSignals.ScoreDeepLink.Item -> {
                // 评分对象详情：bizType/bizNo 就是原生页的钥匙（名字/头像由详情接口回填）
                openPlayer(
                    HupuScoreItem(
                        bizId = req.bizNo,
                        bizType = req.bizType,
                        name = "",
                        image = null,
                        scoreAvg = "",
                        scorePersonCount = 0L,
                        hotComment = "",
                    ),
                )
                true
            }
            is HupuUiSignals.ScoreDeepLink.Match -> openMatchById(req.matchId, req.channel)
        }
        // 打开失败 → 让父级卸载本内嵌页（否则会留一层空白遮挡帖子）
        if (!opened) onEmbeddedClosed()
    }

    // ---------- 虎扑通用评分：打开/关闭/加载（同款「同步置位 + 错峰请求」策略） ----------
    /**
     * 1.132: 冷启动时评分页与首页/专区并发发起首屏请求，评分首页 SSR（桌面 UA）偶发超时 /
     * 返回不含 __NEXT_DATA__ 的页面 → 空列表被判为失败。这里做三件事：
     *  ① 首次加载 [stagger] 延后错峰，不与冷启动其余页面首屏请求争网络；
     *  ② 失败自动重试（递增退避，共 3 次尝试），消除偶发失败；
     *  ③ 已有数据时刷新失败不清空（保留旧数据，不闪失败态）。
     * commonLoading 同步置位——骨架屏第一帧出现，失败态只在真实失败后出现。
     */
    fun loadCommonSubjects(forceNetwork: Boolean = false, stagger: Boolean = false) {
        commonLoading = true
        commonFailed = false
        scope.launch {
            if (stagger) delay(400) // 错峰：等冷启动首屏请求先发
            var list = repo.commonSubjects(refresh = forceNetwork)
            var tries = 0
            while (list.isEmpty() && tries < 2) {
                tries++
                delay(600L * tries)
                list = repo.commonSubjects(refresh = forceNetwork)
            }
            if (list.isNotEmpty()) {
                commonSubjects = list
                // 1.179: 刷新（forceNetwork）拿到的是全新一批卡 → 回顶
                if (forceNetwork) commonScrollTick++
            } else if (commonSubjects.isEmpty()) {
                commonFailed = true
            }
            commonLoading = false
        }
    }

    fun openCommon(s: HupuCommonSubject) {
        val key = "${s.bizType}-${s.bizNo}"
        commonClosing = false
        if (!commonEntered) { commonEntered = true; SecondaryPage.enter() }
        openedCommon = s
        commonDetailLoading = !commonTrees.containsKey(key)
        if (commonSubjects.isEmpty()) loadCommonSubjects()
    }

    fun closeCommon() {
        commonClosing = true
    }

    // 默认选中虎扑评分：首帧即触发加载（chip 的 onClick 在默认态不会执行）
    // 同款「同步置位」：commonLoading 同步置 true，第一帧就是骨架屏；
    // 1.132: 首次加载错峰（stagger）——避开冷启动其余页面的首屏请求洪峰
    LaunchedEffect(Unit) {
        // 1.224o：内嵌模式（帖子正文深链）**不预热评分首页** —— 否则每次点链接都要
        // 拉一次虎扑评分 SSR，与盖入动画争主线程 → 真机表现为"打开有点卡/有延迟"。
        if (embedded != null) return@LaunchedEffect
        if (commonSubjects.isEmpty() && !commonLoading && !commonFailed) loadCommonSubjects(stagger = true)
    }

    fun loadMoreCommon() {
        val s = openedCommon ?: return
        val key = "${s.bizType}-${s.bizNo}"
        val t = commonTrees[key] ?: return
        if (commonLoadingMore || t.items.size >= t.totalCount) return
        scope.launch {
            commonLoadingMore = true
            val next = repo.commonTree(s.bizType, s.bizNo, page = t.items.size / 20 + 1)
            if (next != null) {
                val merged = (t.items + next.items).distinctBy { it.bizId }
                commonTrees[key] = next.copy(items = merged, totalCount = maxOf(t.totalCount, next.totalCount))
            }
            commonLoadingMore = false
        }
    }

    // Tab 重选刷新信号：已选中时再点评分 Tab → 当前视图强刷（虎扑评分主题流 / 电竞赛程）
    LaunchedEffect(HupuUiSignals.scoreTabTap) {
        if (embedded != null) return@LaunchedEffect
        if (HupuUiSignals.scoreTabTap == 0) return@LaunchedEffect
        if (commonOpen) loadCommonSubjects(forceNetwork = true) else refreshTick++
    }
    // 1.132: 切入评分页时补偿重试——页面常驻组合，冷启动首屏加载若失败（含重试后仍失败），
    // 用户切过来会看到残留失败态；此时若仍为空且不在加载中，再补一次加载。
    LaunchedEffect(HupuUiSignals.scoreTabShown) {
        if (embedded != null) return@LaunchedEffect
        if (HupuUiSignals.scoreTabShown == 0) return@LaunchedEffect
        if (commonOpen && commonSubjects.isEmpty() && !commonLoading) loadCommonSubjects()
    }
    // 评分频道自定义：当前选中的赛事项目被移除 → 回落到虎扑评分
    // （effectiveGames 即上面的订阅值，保存后立即重跑）
    LaunchedEffect(effectiveGames) {
        if (commonOpen) return@LaunchedEffect
        if (effectiveGames.none { it.first == selectedGame }) commonOpen = true
    }
    // 1.192: 「虎扑评分」被隐藏后不允许停在它上面 → 回落到第一个赛事
    LaunchedEffect(showCommon, effectiveGames) {
        if (showCommon || effectiveGames.isEmpty()) return@LaunchedEffect
        if (commonOpen) commonOpen = false
        if (effectiveGames.none { it.first == selectedGame }) {
            selectedGame = effectiveGames.first().first
        }
    }

    // 服务端分组：树就绪后加载分组定义+全部成员，全部完成才一次性写入状态（分类条与内容
        // 同帧出现，无中途闪态/插入跳动）。维度：flat=比赛维度；CS2 等 common_sports 三层=
        // 按地图(second)维度并行请求按 groupId 去重合并；LOL（lol_match）无服务端分组 →
        // 写空列表标记已解析（该类赛事走赛程卡两队 teamId 方案）
        suspend fun loadGroupsResolved(key: String, m: HupuMatch, t: HupuScoreTree) {
            if (matchGroups.containsKey(key)) return
            val no = m.scoreBizNo ?: return
            val base = m.scoreBizType ?: "lol_match"
            val groups = when {
                t.flat -> repo.scoreGroups(base, no)
                base == "common_sports_first" && t.rounds.isNotEmpty() -> {
                    val subType = base.removeSuffix("first") + "second"
                    coroutineScope {
                        t.rounds.map { r -> async { repo.scoreGroups(subType, r.bizId) } }
                            .flatMap { it.await() }
                            .distinctBy { it.groupId }
                    }
                }
                else -> emptyList()
            }
            val resolved = if (groups.isEmpty()) groups else coroutineScope {
                groups.map { g -> async { g to repo.scoreGroupNodes(g.rootNodeId) } }
                    .map { it.await() }
                    .mapNotNull { (g, mem) ->
                        if (mem.isNotEmpty()) { groupMembers[g.groupId] = mem; g } else null
                    }
            }
            matchGroups[key] = resolved
        }

    // 当前打开的比赛：树+分组都就绪后才关 loading——内容与分类条同帧出现，不跳动；
    // 二次进入（此前提前 return 导致分组丢失的 bug）也走同一入口补齐分组
    LaunchedEffect(openedMatch?.scoreBizNo) {
        val m = openedMatch ?: return@LaunchedEffect
        val no = m.scoreBizNo ?: return@LaunchedEffect
        val key = "${m.scoreBizType}-$no"
        if (matchTrees.containsKey(key) && matchGroups.containsKey(key)) {
            detailLoading = false
            return@LaunchedEffect
        }
        delay(120) // 盖入动画 280ms + 余量（首个网络请求前）
        // 1.224n（真机反馈「趣评 tab 一闪而过」）：
        // 树与分组必须**同帧**进组合。此前是这里先把树写进 matchTrees，而 MatchDetailPage 只要
        // `tree != null` 就立刻渲染（忽略 loading）→ 那一帧里 groups 还是空的，分类条先按
        // 「赛程卡两队 teamId」的本地方案画一条（其中会凭空多出一个「趣评」），
        // 等分组到位再整条换成服务端分组 → 趣评就"出现又消失"了。
        // 改法：分组解析完再写树（两次状态写入在同一个同步块内 → 同一帧生效）。
        val cached = matchTrees[key]
        val t = cached ?: repo.scoreTree(m.scoreBizType ?: "lol_match", no)
        if (t == null) {
            if (openedMatch?.scoreBizNo == no) detailLoading = false
            return@LaunchedEffect
        }
        loadGroupsResolved(key, m, t)
        if (cached == null) matchTrees[key] = t
        if (openedMatch?.scoreBizNo == no) detailLoading = false
    }

    // 当前打开的选手：无缓存则拉详情 + 首页评论（loading 已在打开瞬间置位；仅错峰网络请求）
    LaunchedEffect(openedPlayer?.bizId, playerSort) {
        val p = openedPlayer ?: return@LaunchedEffect
        val key = "${p.bizType}-${p.bizId}"
        val cKey = "$key-$playerSort"
        if (selfDetails.containsKey(key) && playerComments[cKey] != null) {
            // 缓存已填充：零延迟同步显示，清 loading 与切换角标（缓存秒开不与动画争帧）
            if (openedPlayer?.bizId == p.bizId) {
                playerDisplaySort = playerSort
                playerSwitching = false
                playerLoading = false
            }
            return@LaunchedEffect
        }
        // 1.60 恢复 delay(120)：盖入动画 280ms + 余量错峰，网络请求不与转场动画争帧
        // （1.59 误删导致打开即卡——一边加载一边动画，缓存未命中时尤其明显）
        if (!selfDetails.containsKey(key)) {
            delay(120)
        }
        if (!selfDetails.containsKey(key)) {
            val d = repo.scoreSelf(p.bizType, p.bizId)
            if (d != null) selfDetails[key] = d
        }
        if (playerComments[cKey] == null) {
            val c = repo.scoreComments(p.bizType, p.bizId, cursor = 0L, queryType = playerSort)
            if (c != null) playerComments[cKey] = c
            // 最亮默认降级：hottest 端点无评论（scoreComments 返回 null）且排序仍处于
            // 默认态（非用户手动选择）→ 自动切到最晚；playerSort 变化触发本 effect 重跑。
            // 降级时保持 loading=true（骨架屏无缝衔接最晚加载，不闪空态帧）
            val fallback = c == null && playerSort == "brightest" && playerSortIsDefault &&
                openedPlayer?.bizId == p.bizId
            if (fallback) playerSort = "latest"
            if (!fallback && openedPlayer?.bizId == p.bizId) {
                playerLoading = false
                playerDisplaySort = playerSort
                playerSwitching = false
            }
        } else if (openedPlayer?.bizId == p.bizId) {
            playerLoading = false
            playerDisplaySort = playerSort
            playerSwitching = false
        }
    }

    // 当前打开的通用评分主题：无缓存则拉树（loading 已在打开瞬间置位；仅错峰网络请求）
    LaunchedEffect(openedCommon?.bizNo) {
        val s = openedCommon ?: return@LaunchedEffect
        val key = "${s.bizType}-${s.bizNo}"
        if (commonTrees.containsKey(key)) return@LaunchedEffect
        delay(120) // 盖入动画 280ms + 余量
        if (commonTrees.containsKey(key)) {
            if (openedCommon?.bizNo == s.bizNo) commonDetailLoading = false
            return@LaunchedEffect
        }
        val t = repo.commonTree(s.bizType, s.bizNo)
        if (t != null) commonTrees[key] = t
        if (openedCommon?.bizNo == s.bizNo) commonDetailLoading = false
    }

    // 1.373: 「先过场、后加载」——
    // · scoreTabNow = 当前目标频道（点击即变）；settledTab = 过场落定后的频道（TabSlideContent.onSettled 写入）。
    // · 加载 effect 以 settledTab 为 key：点击远处未缓存频道时，260ms 过场期间 settledTab 不变 → 不发请求，
    //   目标页只显示骨架；过场走完 settledTab 才变 → 才开始加载（已缓存/预加载好的则直接命中，不等）。
    // · 拖动补完（无过场）与冷启动初始值会立刻落定。
    val scoreTabNow = if (commonOpen) ScoreFeedTab(common = true, game = "")
        else ScoreFeedTab(common = false, game = selectedGame)
    var settledTab by remember { mutableStateOf(scoreTabNow) }
    // 每次过场落定自增：连点「远处 Tab 又切回原 Tab」时 settledTab 没变，也要让加载 effect 重新检查一次
    var settleTick by remember { mutableIntStateOf(0) }

    // 首次进入某频道：缓存优先，无缓存才加载（切回不重载）
    // 默认选中虎扑评分：首帧不再拉 lol 赛程，仅当切到电竞 chip（commonOpen=false）或落定到某赛事时才加载
    LaunchedEffect(settledTab, settleTick) {
        val tab = settledTab
        if (tab.common) {
            // 1.373: 虎扑评分频道落定（或冷启动默认页）且没有数据、也没有在拉/已失败时才发起加载
            if (embedded != null) return@LaunchedEffect
            if (commonSubjects.isEmpty() && !commonLoading && !commonFailed) loadCommonSubjects()
            return@LaunchedEffect
        }
        val id = tab.game
        if (schedules.containsKey(id)) return@LaunchedEffect
        // 1.370: 拖动/预取已经为这个频道发过预加载 → 等它落到 schedules 即可，不重复发请求
        if (preloadingGames.contains(id)) return@LaunchedEffect
        loadingGames[id] = true
        try {
            val days = repo.matchSchedule(id)
            if (days.isNotEmpty()) schedules[id] = days
        } finally {
            loadingGames.remove(id)
        }
    }

    // 下拉刷新 / 失败重试：强制走网络（绕过缓存），成功后回顶
    LaunchedEffect(refreshTick) {
        if (refreshTick == 0) return@LaunchedEffect
        loadingGames[selectedGame] = true
        try {
            val days = repo.matchSchedule(selectedGame, refresh = true)
            if (days.isNotEmpty()) {
                schedules[selectedGame] = days
                refreshVersion++
            }
        } finally {
            loadingGames.remove(selectedGame)
        }
    }

    // 1.186: 顶部 Tab 左右滑动切换（仅本大页面内；顺序与横滑条一致：虎扑评分 + 各赛事项目）
    fun swipeScoreTab(delta: Int) {
        // 1.192: 偏移随「虎扑评分」是否显示而变（隐藏时第一个赛事就是下标 0）
        val offset = if (showCommon) 1 else 0
        val cur = if (commonOpen) 0 else {
            val i = effectiveGames.indexOfFirst { it.first == selectedGame }
            if (i < 0) 0 else i + offset
        }
        val ni = cur + delta
        if (ni < 0 || ni > offset + effectiveGames.size - 1) return
        if (ni == 0 && showCommon) {
            if (commonOpen) return
            commonOpen = true
            // 1.373: 这里只切目标；过场落定（拖动补完会立刻落定）后由 LaunchedEffect(settledTab) 负责加载，
            // 过场中无数据只显示骨架
        } else {
            val gi = ni - offset
            if (gi !in effectiveGames.indices) return
            val id = effectiveGames[gi].first
            if (!commonOpen && selectedGame == id) return
            commonOpen = false
            selectedGame = id
        }
    }
    // 1.368: 评分频道 Tab 左右滑动手势 + TabSlideContent 共用的「跟手」拖动状态
    val scoreSwipeState = rememberTabSwipeState()
    // 1.370: 左右拖动时邻页一露头就预加载赛程（不等松手/换页）
    fun preloadScoreGame(id: String) {
        if (!commonOpen && id == selectedGame) return
        if (schedules.containsKey(id) || loadingGames[id] == true || !preloadingGames.add(id)) return
        loadingGames[id] = true
        scope.launch {
            try {
                val days = repo.matchSchedule(id)
                if (days.isNotEmpty()) schedules[id] = days
            } finally {
                preloadingGames.remove(id)
                loadingGames.remove(id)
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        // 1.198：顶栏浮空（可选效果，默认关；关闭时退回原形态）
        // 1.224l：热门赛事的「项目筛选」—— **改为持久化**。
        // 1.199 起是不持久化（当时用户要求"不记"），但真机反馈正是"重启就被清了"，
        // 所以这里按用户诉求记住它。过滤按**类别名**匹配（见 HupuPrefs.loadHotExcluded），
        // 与列表顺序 / 当前场次 / 某项今天有没有比赛都无关 —— 不会因列表变化而出错。
        var hotExcluded by remember { mutableStateOf(HupuPrefs.loadHotExcluded()) }
        // 统一出口：改内存 + 落盘，保证重启后仍生效
        fun setHotExcluded(next: Set<String>) {
            hotExcluded = next
            HupuPrefs.saveHotExcluded(next)
        }
        // 1.246：项目筛选与队伍筛选合并为**同一个面板**，原来的 hotFilterOpen 并入 teamFilterOpen
        // 1.243：**赛事频道的队伍筛选**（NBA / CBA / LOL…各自独立，按频道持久化）。
        // 与热门赛事不同：那里筛的是「项目」，这里筛的是「参赛队伍」。
        var teamFilterOpen by remember { mutableStateOf(false) }
        // 1.258：NBA 数据（战绩 / 排行）二级页
        var nbaRankOpen by remember { mutableStateOf(false) }
        // 1.291：足球数据（懂球帝数据源）二级页——仅在「国际足球」tab 下可进入
        var dqRankOpen by remember { mutableStateOf(false) }
        var teamFilter by remember(selectedGame) {
            mutableStateOf(HupuPrefs.loadTeamFilter(selectedGame))
        }
        fun setTeamFilter(next: Set<String>) {
            teamFilter = next
            HupuPrefs.saveTeamFilter(selectedGame, next)
        }
        // 注意：切到「虎扑评分」（commonOpen）时 selectedGame 仍停留在上一个频道，
        // 所以要同时排除 commonOpen，否则评分 tab 上也会冒出筛选按钮。
        val isHotChannel = !commonOpen && selectedGame == HupuMatchApi.COMMON_HOT_SPORTS_ID
        // 1.243：单个赛事频道（非虎扑评分、非热门赛事）→ 可以按参赛队伍筛选
        // 该频道当前可筛选的队伍（有数据才显示按钮，避免空面板）
        val teamItems = remember(schedules[selectedGame], teamFilter) {
            TeamFilter.items(schedules[selectedGame].orEmpty(), teamFilter)
        }
        val teamFilterActive = TeamFilter.selectedIds(teamFilter).isNotEmpty()
        // 1.247：项目维度统一成「选中 = 只显示选中项，空 = 不筛选」（与队伍一致）。
        // 旧版存的是「被排除的项目名」，这里在读取时换算成「选中集合」——
        // 存储格式（KEY_HOT_EXCLUDED）完全不变，老用户的筛选结果保持一致。
        val hotVisibleNames = remember(schedules[HupuMatchApi.COMMON_HOT_SPORTS_ID], isHotChannel) {
            if (!isHotChannel) emptyList()
            else HotSport.counts(schedules[HupuMatchApi.COMMON_HOT_SPORTS_ID].orEmpty()).map { it.first }
        }
        // 1.248：**选中集合显式保存**。
        // 之前把它从「排除集」派生，于是"全选"写进存储后就是空排除集，读回来又成了"全没选"——
        // 全选与全不选塌缩成同一个状态（点全选看起来毫无反应）。现在单独存一份，两者可区分。
        var hotSelectedProjects by remember { mutableStateOf(HupuPrefs.loadHotSelectedProjects()) }
        val hotSelected: Set<String> =
            hotSelectedProjects ?: HotSport.selectedFromExcluded(hotVisibleNames, hotExcluded)
        fun setHotSelected(next: Set<String>) {
            hotSelectedProjects = next
            HupuPrefs.saveHotSelectedProjects(next)
            // 旧字段同步（filterDays 与旧版本回退都依赖它）
            setHotExcluded(HotSport.excludedFromSelected(hotVisibleNames, next))
        }
        // 老用户迁移：新字段从未写过时，由旧「排除集」换算一次并落盘
        LaunchedEffect(hotVisibleNames) {
            if (hotSelectedProjects == null && hotVisibleNames.isNotEmpty()) {
                setHotSelected(HotSport.selectedFromExcluded(hotVisibleNames, hotExcluded))
            }
        }
        // 1.224o：内嵌模式下**不渲染评分首页本体**（只保留后面的详情浮层）
        if (embedded == null) {
        FrostedHeaderLayout(
            modifier = Modifier
                .fillMaxSize()
                .tabSwipeSwitch(
                    onPrevious = { swipeScoreTab(-1) },
                    onNext = { swipeScoreTab(1) },
                    state = scoreSwipeState,
                ),
            header = {
            PageHeader(title = "评分") {
                // 1.199：热门赛事是混装聚合 → 右上角给「筛选项目」入口
                //     （组件与首页搜索键同源：LiquidIconButton 液态玻璃圆钮，24dp 图标）
                //     过滤生效时图标转主题色，避免「明明有比赛却看不到」的困惑
                // 1.258b：PageHeader 的 trailing 是**单个 Box（居中叠放）**，
                // 直接并排写两个按钮会重叠 —— 这里显式用 Row 横向排开。
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 1.258：NBA tab → 「数据」入口（战绩 / 排行二级页）
                    if (!commonOpen && selectedGame == "nba") {
                        LiquidIconButton(
                            icon = HupuIcons.BarChart,
                            contentDescription = "NBA 数据",
                            onClick = { nbaRankOpen = true },
                            iconSize = 24.dp,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    // 1.291：国际足球 tab → 「足球数据」入口（积分榜 / 球员榜 / 球队榜）
                    // 数据源是懂球帝，与虎扑赛事体系无关，所以只在这个 tab 出现。
                    if (!commonOpen && selectedGame == HupuMatchApi.SOCCER_ID) {
                        LiquidIconButton(
                            icon = HupuIcons.BarChart,
                            contentDescription = "足球数据",
                            onClick = { dqRankOpen = true },
                            iconSize = 24.dp,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    // 1.246：所有赛事 tab（含热门赛事）共用同一个筛选入口；
                    // 热门赛事的面板里同时有「项目」与「队伍」两个分段。
                    if (!commonOpen && teamItems.isNotEmpty()) {
                        // 1.283：热门赛事的「项目」筛选**只属于热门赛事频道**。
                        // 之前不看频道，于是在热门赛事勾了项目后，切到 NBA/CBA 等
                        // 单赛事 tab 时筛选图标仍是主题色（看起来像这些 tab 也被筛了）。
                        val anyFilter = teamFilterActive ||
                            (isHotChannel && hotExcluded.isNotEmpty())
                        LiquidIconButton(
                            icon = HupuIcons.FilterSliders,
                            contentDescription = "筛选",
                            onClick = { teamFilterOpen = true },
                            iconSize = 24.dp,
                            tint = if (anyFilter) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        // 项目横滑条（与首页/专区同款裁剪）——首项为通用评分（虎扑评分，非赛事体系）
        val barState = rememberLazyListState()
        // 1.192: 虎扑评分被隐藏时，赛事 chip 的下标整体前移 1
        val selIdx = if (commonOpen) 0
        else (if (showCommon) 1 else 0) + effectiveGames.indexOfFirst { it.first == selectedGame }
        LaunchedEffect(commonOpen, selectedGame) { if (selIdx >= 0) barState.animateChipCenterTo(selIdx) }
        LazyRow(
            state = barState,
            modifier = Modifier
                .fillMaxWidth()
                // 1.197：裁剪边界退到 8dp，给首个/末个 chip 的浮起阴影留空间（内容仍从 16dp 起）
                .chipBarClip()
                // 1.413：与首页一致 —— 上下总留白 10dp 不变，其中 8dp 分给每个 chip 自身
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1.192: 「虎扑评分」可在设置页隐藏
            if (showCommon) {
            item(key = "common") {
                Box(Modifier.padding(vertical = 4.dp)) {
                    Chip(
                        text = "虎扑评分",
                        selected = commonOpen,
                        glass = true,
                    ) {
                        if (commonOpen) return@Chip
                        commonOpen = true
                        // 1.373: 只切目标。过场期间若还没有主题数据 → 骨架（见下方 when 的 commonSubjects.isEmpty()），
                        // 等 260ms 过场落定后 LaunchedEffect(settledTab) 才真正发加载请求
                    }
                }
            }
            }
            items(effectiveGames, key = { it.first }) { (id, name) ->
                Box(Modifier.padding(vertical = 4.dp)) {
                    Chip(text = name, selected = !commonOpen && selectedGame == id, glass = true) {
                        if (!commonOpen && selectedGame == id) return@Chip
                        commonOpen = false
                        selectedGame = id
                        // 1.373: 加载态不在这里置位（原来置在 loadingGame 上会被邻页预取顶掉）：
                        // 过场期间目标页因未落定直接显示骨架；落定后由 onSettled + LaunchedEffect(settledTab) 接管
                    }
                }
            }
}
            },
        ) { topInset ->
        // 1.191: 内容层挂记录层——弹窗画在根 Box 里本层之后的兄弟位置
        Column(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
        // 列表区：通用评分与赛事赛程二选一
        // 1.367: 评分频道的频道切换也改成「页面左移右移」过场
        val scoreFeedTabs = buildList {
            if (showCommon) add(ScoreFeedTab(common = true, game = ""))
            effectiveGames.forEach { (id, _) -> add(ScoreFeedTab(common = false, game = id)) }
        }
        TabSlideContent(
            targetState = scoreTabNow,
            tabIndex = { t ->
                if (t.common) 0
                else (if (showCommon) 1 else 0) +
                    effectiveGames.indexOfFirst { it.first == t.game }.coerceAtLeast(0)
            },
            modifier = Modifier.fillMaxSize(),
            swipeState = scoreSwipeState,
            pageStates = scoreFeedTabs,
            onNeighborVisible = { t ->
                if (t.common) {
                    if (commonSubjects.isEmpty() && !commonLoading && !commonFailed) loadCommonSubjects()
                } else {
                    preloadScoreGame(t.game)
                }
            },
            // 1.373: 过场落定才允许加载（见 settledTab 注释）。
            // 落定时同步置好该频道的加载态：骨架无缝续上，加载 effect 再真正发请求（不会闪一帧 ErrorRetry）
            onSettled = { tab ->
                if (!tab.common && !schedules.containsKey(tab.game)) loadingGames[tab.game] = true
                settledTab = tab
                settleTick++
            },
        ) { tab ->
        if (tab.common) {
            when {
                // 1.198：骨架也从浮空栏下开始（否则首行骨架块会被顶栏盖住）
                // 1.373: 无数据且未失败 → 一律骨架（不管是正在加载还是等过场落定/等预载回来）
                commonSubjects.isEmpty() && commonFailed -> ErrorRetry { loadCommonSubjects(forceNetwork = true) }
                commonSubjects.isEmpty() -> SkeletonScoreCards(topPadding = topInset)
                else -> {
                    // 与电竞侧同款：下拉刷新（虎扑评分首页每次刷新换一批）
                    val pullState = rememberPullToRefreshState()
                    PullToRefreshBox(
                        isRefreshing = commonLoading,
                        onRefresh = { loadCommonSubjects(forceNetwork = true) },
                        state = pullState,
                        modifier = Modifier.fillMaxSize(),
                        // 1.198：指示器落在浮空顶栏下方（关闭该效果时 topInset = 0，位置不变）
                        indicator = {
                            PullToRefreshDefaults.Indicator(
                                state = pullState,
                                isRefreshing = commonLoading,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = topInset),
                            )
                        },
                    ) {
                        CommonSubjectsFeed(
                            subjects = commonSubjects,
                            onOpenSubject = { openCommon(it) },
                            onOpenItem = { openPlayer(it) },
                            scrollToTopTick = commonScrollTick,
                            topInset = topInset,
                        )
                    }
                }
            }
        } else {
        val pageGame = tab.game
        val pageIsHotChannel = pageGame == HupuMatchApi.COMMON_HOT_SPORTS_ID
        val pageTeamFilter = if (pageGame == selectedGame) teamFilter else HupuPrefs.loadTeamFilter(pageGame)
        val days = schedules[pageGame]
        // 1.199：只在「热门赛事」下按项目过滤；被排除项目的比赛整条不显示，
        // 过滤后为空的**日期块会被丢掉** —— 这样列表的「定位到最近比赛日」不会落到空日子上。
        val shownDays = remember(days, hotExcluded, pageIsHotChannel, pageTeamFilter) {
            val hot = if (pageIsHotChannel) HotSport.filterDays(days.orEmpty(), hotExcluded) else days.orEmpty()
            // 1.243/1.246：再按「参赛队伍」过滤 —— 热门赛事与单赛事频道都适用
            // （两个维度叠加：先按项目排除，再按队伍包含；空日期块一并丢掉）
            TeamFilter.filterDays(hot, pageTeamFilter)
        }
        val pullState = rememberPullToRefreshState()
        val refreshing = loadingGames[pageGame] == true
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    loadingGames[pageGame] = true
                    try {
                        val ds = repo.matchSchedule(pageGame, refresh = true)
                        if (ds.isNotEmpty()) {
                            schedules[pageGame] = ds
                            refreshVersion++
                        }
                    } finally {
                        loadingGames.remove(pageGame)
                    }
                }
            },
            state = pullState,
            modifier = Modifier.fillMaxSize(),
            // 1.198：指示器落在浮空顶栏下方（关闭该效果时 topInset = 0，位置不变）
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = refreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topInset),
                )
            },
        ) {
            when {
                // 1.373: 还在过场中（tab 尚未落定）或正在加载 → 骨架；落定且加载失败才显示 ErrorRetry
                days == null && (refreshing || tab != settledTab) -> SkeletonSchedule(topPadding = topInset)
                days == null -> ErrorRetry { refreshTick++ }
                days.isEmpty() -> EmptySchedule()
                // 1.199：筛选把比赛全筛掉了 → 给一条「清除筛选」的出路，而不是白屏
                // （1.224l：清除 = 清空整个排除集，连带清掉历史遗留项）
                // 1.243：单赛事频道下由队伍筛选清空 → 清队伍筛选（两者互斥）
                shownDays.isEmpty() -> HotFilterEmpty(
                    onClear = {
                        // 1.246：热门赛事可能同时有「项目」与「队伍」筛选 → 一起清
                        // 1.248：选中的项目是显式状态，也必须清（否则面板残留旧勾选）
                        // 1.283：但项目筛选只属于热门赛事频道，单赛事 tab 只清队伍筛选
                        setTeamFilter(emptySet())
                        if (pageIsHotChannel) setHotSelected(emptySet())
                    },
                )
                else -> ScheduleList(
                    shownDays,
                    resetKey = "$pageGame-$refreshVersion",
                    topInset = topInset,
                    onOpenMatch = { openMatch(it) },
                )
            }
        }
        }
        }
        }
        }

        // ---------- 1.246：统一筛选面板（热门 = 项目 + 队伍；单赛事 = 只有队伍） ----------
        if (teamFilterOpen && !commonOpen) {
            val days = schedules[selectedGame].orEmpty()
            // 热门赛事的「项目」维度：当前出现的类别 ∪ 已被排除的类别（历史项必须能取消）
            val hotCategories: List<Pair<String, Int>>? = if (isHotChannel) {
                val counts = HotSport.counts(days)
                counts + hotExcluded
                    .filter { n -> counts.none { it.first == n } }
                    .sorted()
                    .map { it to 0 }
            } else {
                null
            }
            TeamFilterSheet(
                title = "筛选",
                items = teamItems,
                selected = teamFilter,
                totalMatches = days.sumOf { it.matches.size },
                onToggle = { item, raw ->
                    val ids = TeamFilter.selectedIds(teamFilter)
                    setTeamFilter(
                        if (item.id in ids) {
                            teamFilter.filterNot { TeamFilter.decode(it)?.first == item.id }.toSet()
                        } else {
                            teamFilter + raw
                        },
                    )
                },
                onInvertTeams = { next -> setTeamFilter(next) },
                onClear = {
                    setTeamFilter(emptySet())
                    // 1.283：项目筛选是热门赛事的，别在单赛事 tab 里顺手清掉
                    if (isHotChannel) setHotSelected(emptySet())
                },
                onDismiss = { teamFilterOpen = false },
                categories = hotCategories,
                // 1.283：非热门赛事频道不携带「项目」选中集合。
                // 面板的「清除筛选」可用性 = 两段都为空才禁用；若把热门的选中集合
                // 带进来，单赛事 tab 打开面板时清除按钮会莫名可用。
                selectedCategories = if (isHotChannel) hotSelected else emptySet(),
                onToggleCategory = { name ->
                    if (isHotChannel) {
                        setHotSelected(if (name in hotSelected) hotSelected - name else hotSelected + name)
                    }
                },
                onInvertCategories = { next -> if (isHotChannel) setHotSelected(next) },
            )
        }
            // 1.258：NBA 数据二级页（盖在评分页之上）
            if (nbaRankOpen) {
                NbaRankOverlay(
                    repo = repo,
                    onClose = { nbaRankOpen = false },
                )
            }
        } // ← if (embedded == null) 结束：内嵌模式到此为止，下面只有详情浮层

        // ---------- 比赛详情二级页：盖入式转场 ----------
        val om = openedMatch
        if (om != null) {
            // 1.192: 本层离开组合时兜底回收计数（正常退场已由 onExitStart 提前回收）
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose { if (matchEntered) { matchEntered = false; SecondaryPage.exit() } }
            }
            // 1.198b：赛程卡的「进行中」判定 ——
            // 解析器（HupuMatchParser.soccerMatchFrom）对足球/score 分支产出的是**无下划线**的 INPROGRESS，
            // 与 match-api 的约定一致（ScorePageSchedule 也是用 "INPROGRESS"）。原书写成 "IN_PROGRESS" 不命中，
            // 导致：① 状态胶囊不走主题色分支 ② live=false → 30s 轮询根本没起来（真机反馈）。
            // 这里两种拼写都认，并用中文状态字面兜底。
            val liveMatch = om.status.equals("INPROGRESS", true) ||
                om.status.equals("IN_PROGRESS", true) ||
                om.statusDesc.contains("进行") || om.statusDesc.contains("中场")
            // 1.199：**只有一对一对抗才显示记分板与轮询**。
            // match-api 的 matchType: against = 对抗、not_against = 多人/非对抗；
            // 后者的 memberName / memberBaseScore 全为 null（实测 pubg 100/100 not_against），
            // 记分板画出来只有空白 —— 这类比赛（绝地求生、和平精英小组赛、举重、F1 练习赛…）直接不显示。
            val isVersus = om.matchType.equals("against", true) &&
                !om.home?.name.isNullOrBlank() && !om.away?.name.isNullOrBlank()
            val key = "${om.scoreBizType}-${om.scoreBizNo}"
            MatchDetailOverlay(
                title = om.introduction.ifBlank { om.matchName.ifBlank { om.startTimeText } },
                tree = matchTrees[key],
                loading = detailLoading,
                closing = detailClosing,
                teams = listOfNotNull(
                    om.home?.let { it.memberId to it.name },
                    om.away?.let { it.memberId to it.name },
                ),
                groups = matchGroups[key] ?: emptyList(),
                groupMembers = groupMembers,
                // 1.198：顶部记分板（数据全部来自赛程卡，无需新接口）
                scoreboard = if (isVersus) MatchScoreboard(
                    stage = om.introduction.ifBlank { om.matchName },
                    statusDesc = om.statusDesc,
                    live = liveMatch && isVersus,
                    bestOf = om.home?.bigScore?.takeIf { it.isNotBlank() },
                    homeName = om.home?.name.orEmpty(),
                    homeLogo = om.home?.logo,
                    homeScore = om.home?.baseScore.orEmpty(),
                    awayName = om.away?.name.orEmpty(),
                    awayLogo = om.away?.logo,
                    awayScore = om.away?.baseScore.orEmpty(),
                    homeWon = om.winnerMemberId != null && om.winnerMemberId == om.home?.memberId,
                    awayWon = om.winnerMemberId != null && om.winnerMemberId == om.away?.memberId,
                    timeText = om.startTimeText,
                ) else null,
                live = liveMatch,
                // 1.200：NBA（basketball_match + NBA 联赛）→ 详情页多出「数据统计 / 文字实录」两个入口。
                // 两套 id 空间互不相通（评分侧 outBizNo vs nba 侧 match_id），唯一桥梁是按「北京时间日期」
                // 抓 nba.hupu.com/games/{date} 再用两队中文名 join 出 gameId（比分兜底）。
                // CBA 也是 basketball_match，但其 introduction 为「CBA夏季联赛」，不含 NBA → 自动排除。
                nbaQuery = if (isNbaStatsSupported(om.scoreBizType, om.introduction) && isVersus) {
                    NbaStatsQuery(
                        date = nbaBeijingDate(om.startTimestamp),
                        home = om.home?.name.orEmpty(),
                        away = om.away?.name.orEmpty(),
                        homeScore = om.home?.baseScore.orEmpty(),
                        awayScore = om.away?.baseScore.orEmpty(),
                        live = liveMatch,
                    )
                } else null,
                onLiveTick = {
                    // 1.198：实时记分板 —— 静默刷新（**不动 detailLoading**，否则会闪骨架）
                    val no = om.scoreBizNo
                    val game = selectedGame
                    scope.launch {
                        // ① 赛程卡：比分/状态/胜队（顺带把 openedMatch 换成新对象，banner 才会更新）
                        val ds = repo.matchSchedule(game, refresh = true)
                        if (ds.isNotEmpty()) {
                            schedules[game] = ds
                            ds.asSequence().flatMap { it.matches.asSequence() }
                                .firstOrNull { it.matchId == om.matchId }
                                ?.let { openedMatch = it }
                        }
                        // ② 评分树：总分/评分人数/选手分
                        if (no != null) {
                            val t = repo.scoreTree(om.scoreBizType ?: "lol_match", no, refresh = true)
                            if (t != null) matchTrees[key] = t
                        }
                    }
                },
                onBack = { closeMatch() },
                onExitStart = { if (matchEntered) { matchEntered = false; SecondaryPage.exit() } },
                onClosed = {
                    detailClosing = false
                    openedMatch = null
                    // 1.224o：内嵌模式且下面没有选手页时才卸载内嵌页（同选手页注释）
                    if (embedded != null && openedPlayer == null) onEmbeddedClosed()
                },
                onRefresh = {
                    val no = om.scoreBizNo ?: return@MatchDetailOverlay
                    scope.launch {
                        detailLoading = true
                        val t = repo.scoreTree(om.scoreBizType ?: "lol_match", no, refresh = true)
                        if (t != null) matchTrees[key] = t
                        detailLoading = false
                    }
                },
                onOpenPlayer = { openPlayer(it) },
            )
        }

        // ---------- 虎扑通用评分主题详情（盖入式，zIndex 2；叶子详情 3 盖其上） ----------
        val oc = openedCommon
        if (oc != null) {
            // 1.192: 本层离开组合时兜底回收计数（正常退场已由 onExitStart 提前回收）
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose { if (commonEntered) { commonEntered = false; SecondaryPage.exit() } }
            }
            val cKey = "${oc.bizType}-${oc.bizNo}"
            CommonDetailOverlay(
                subject = oc,
                tree = commonTrees[cKey],
                loading = commonDetailLoading,
                loadingMore = commonLoadingMore,
                closing = commonClosing,
                onBack = { closeCommon() },
                onExitStart = { if (commonEntered) { commonEntered = false; SecondaryPage.exit() } },
                onClosed = {
                    commonClosing = false
                    openedCommon = null
                },
                onRefresh = {
                    scope.launch {
                        commonDetailLoading = true
                        val t = repo.commonTree(oc.bizType, oc.bizNo, refresh = true)
                        if (t != null) commonTrees[cKey] = t
                        commonDetailLoading = false
                    }
                },
                onOpenItem = { openPlayer(it) },
                onLoadMore = { loadMoreCommon() },
            )
        }

        // ---------- 选手详情三级页：盖入式转场 ----------
        val op = openedPlayer
        if (op != null) {
            // 1.192: 本层离开组合时兜底回收计数（正常退场已由 onExitStart 提前回收）
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose { if (playerEntered) { playerEntered = false; SecondaryPage.exit() } }
            }
            val pKey = "${op.bizType}-${op.bizId}"
            // 1.59 数据源索引 displaySort（切排序时留旧数据），高亮仍用 playerSort（即时）
            val cState = playerComments["$pKey-$playerDisplaySort"]
            PlayerDetailOverlay(
                bizType = op.bizType,
                bizNo = op.bizId,
                playerName = op.name,
                self = selfDetails[pKey],
                comments = cState?.comments ?: emptyList(),
                commentCount = cState?.commentCount ?: 0L,
                hasMore = cState?.hasMore ?: false,
                loadingMore = playerLoadingMore,
                loading = playerLoading,
                closing = playerClosing,
                onBack = { closePlayer() },
                onExitStart = { if (playerEntered) { playerEntered = false; SecondaryPage.exit() } },
                onClosed = {
                    playerClosing = false
                    openedPlayer = null
                    // 1.224o：内嵌模式且**下面没有别的详情页**时才卸载内嵌页。
                    // （此前无条件卸载 → 从"对局页 → 选手页"返回一次就会被整个送回帖子，
                    // 对局页只闪一帧；真机反馈正是这个现象。）
                    if (embedded != null && openedMatch == null) onEmbeddedClosed()
                },
                onRefresh = {
                    scope.launch {
                        playerLoading = true
                        val d = repo.scoreSelf(op.bizType, op.bizId, refresh = true)
                        if (d != null) selfDetails[pKey] = d
                        val c = repo.scoreComments(op.bizType, op.bizId, cursor = 0L, refresh = true, queryType = playerSort)
                        if (c != null) playerComments["$pKey-$playerSort"] = c
                        playerLoading = false
                    }
                },
                onLoadMore = {
                    val cur = playerComments["$pKey-$playerSort"] ?: return@PlayerDetailOverlay
                    if (playerLoadingMore || !cur.hasMore) return@PlayerDetailOverlay
                    scope.launch {
                        playerLoadingMore = true
                        val next = repo.scoreComments(op.bizType, op.bizId, cursor = cur.cursor, queryType = playerSort)
                        if (next != null) {
                            val merged = (cur.comments + next.comments).distinctBy { it.commentId }
                            playerComments["$pKey-$playerSort"] = next.copy(
                                comments = merged,
                                hasMore = next.hasMore,
                            )
                        }
                        playerLoadingMore = false
                    }
                },
                sortKey = playerSort,
                switching = playerSwitching,
                onSortChange = {
                    playerSort = it
                    playerSortIsDefault = false
                    val cKey = "$pKey-$it"
                    if (playerComments[cKey] != null) {
                        // 有缓存：零延迟切换（本地内存读取，无网络）
                        playerDisplaySort = it
                        playerSwitching = false
                    } else {
                        // 无缓存：留旧列表 + 顶部小转圈，数据到达后原位替换
                        // （与楼中楼切排序同款手感，1.59）
                        playerSwitching = true
                    }
                },
                subSheet = scoreSubSheet,
                onOpenSubSheet = { parent ->
                    subSheetSort = HupuPrefs.loadDefaultScoreSort()
                    val ck = subCacheKey(op.bizType, op.bizId, parent.commentId, subSheetSort)
                    val cached = subComments[ck]
                    if (cached != null) {
                        // 缓存命中：直接出数据，无 loading（二次打开秒开，不与弹入动画争帧）
                        scoreSubSheet = SubCommentSheetData(parent = parent, data = cached, sortKey = subSheetSort)
                        subSheetLoading = false
                    } else {
                        // 同步置位 loading：sheet 第一帧就是骨架屏，网络失败才显示失败态
                        subSheetLoading = true
                        scoreSubSheet = SubCommentSheetData(parent = parent, data = null, sortKey = subSheetSort)
                        val sort0 = subSheetSort
                        scope.launch {
                            // 1.60 恢复 delay(120)：sheet 弹入 280ms + 余量。骨架屏已同步置位，
                            // 但网络解析/重组仍会与弹入动画争帧（1.59 删 delay 后实测打开卡顿）
                            delay(120)
                            val d = repo.scoreSubComments(op.bizType, op.bizId, parent.commentId, queryType = sort0)
                            if (d != null) subComments[ck] = d
                            // 1.60 三重匹配：sheet 开着、母评论没换、排序没被切——加载途中切排序/切
                            // 母评论/关闭重开时，旧回调不得污染新 sheet，也不得错清新请求的 loading
                            if (scoreSubSheet != null && scoreSubSheet?.parent?.commentId == parent.commentId && subSheetSort == sort0) {
                                scoreSubSheet = scoreSubSheet?.copy(data = subComments[ck])
                                subSheetLoading = false
                            }
                        }
                    }
                },
                // 1.61 修复：1.60 补丁块替换时误删了楼中楼宿主接线，参数落回默认值
                // （loading 恒 false → 打开/切排序闪「加载失败」；onCloseSubSheet 恒空操作
                // → 点遮罩/返回手势关不掉 sheet；subSheetClosing 恒 false → 退场动画不触发）
                subSheetLoading = subSheetLoading,
                subSheetLoadingMore = subSheetLoadingMore,
                subSheetClosing = subSheetClosing,
                onCloseSubSheet = { subSheetClosing = true },
                onClosedSubSheet = {
                    subSheetClosing = false
                    scoreSubSheet = null
                },
                onLoadMoreSub = {
                    val cur = scoreSubSheet?.data ?: return@PlayerDetailOverlay
                    // 1.58 切排序加载中不翻页：当前显示的是旧排序数据，其 cursor 不能
                    // 用于新排序（否则新排序列表会把旧排序下一页混进来）。1.60 切排序即清
                    // data 退回 loading，本守卫继续兜底
                    if (subSheetLoadingMore || subSheetLoading || !cur.hasMore) return@PlayerDetailOverlay
                    val pid = scoreSubSheet?.parent?.commentId ?: return@PlayerDetailOverlay
                    // 1.60 发起时固定排序与缓存键：完成后仅当排序未变才更新 sheet——
                    // 请求途中切排序时旧排序分页结果不得写进新排序缓存键污染数据
                    val reqSort = subSheetSort
                    val ck = subCacheKey(op.bizType, op.bizId, pid, reqSort)
                    scope.launch {
                        subSheetLoadingMore = true
                        val next = repo.scoreSubCommentsMore(
                            op.bizType, op.bizId, pid,
                            queryType = reqSort, cursor = cur.cursor,
                        )
                        if (next != null && scoreSubSheet != null) {
                            val merged = (cur.comments + next.comments).distinctBy { it.commentId }
                            val newState = next.copy(comments = merged, hasMore = next.hasMore)
                            subComments[ck] = newState
                            if (scoreSubSheet?.parent?.commentId == pid && subSheetSort == reqSort) {
                                scoreSubSheet = scoreSubSheet?.copy(data = newState)
                            }
                        }
                        subSheetLoadingMore = false
                    }
                },
                onSubSheetSortChange = { sort ->
                    subSheetSort = sort
                    val pid = scoreSubSheet?.parent?.commentId ?: return@PlayerDetailOverlay
                    val ck = subCacheKey(op.bizType, op.bizId, pid, sort)
                    // 1.60 恢复旧交互并修「切换后内容不变」：点击瞬间立即切高亮 + 清 data
                    // （sheet 退回 loading 骨架——先切换过去、再播加载动画、再加载）。
                    // 1.58 的「留旧数据」有两宗罪：①缓存命中分支只切 sortKey 不换 data，
                    // 来回切换已加载过的排序时内容永远停在旧排序（确定性复现）；②留旧列表
                    // +小角标偏离此前确认的旧交互。grandMap 经 copy 跨排序保留
                    scoreSubSheet = scoreSubSheet?.copy(sortKey = sort, data = null)
                    subSheetLoading = true
                    scope.launch {
                        // 1.60 恢复 delay(120)：tab 点击→请求错峰（避免与 tab 切换+列表
                        // 重组同帧争抢）；同时对同 pid 并发请求去重
                        delay(120)
                        val live = subComments[ck]
                        if (live == null) {
                            val d = repo.scoreSubComments(op.bizType, op.bizId, pid, queryType = sort)
                            if (d != null) subComments[ck] = d
                        }
                        // 三重匹配：sheet 开着、母评论没换、排序仍是要切的目标——
                        // 快速连点排序时旧请求只回填缓存，不得污染新排序的 sheet/loading
                        if (scoreSubSheet != null && scoreSubSheet?.parent?.commentId == pid && subSheetSort == sort) {
                            scoreSubSheet = scoreSubSheet?.copy(data = subComments[ck])
                            subSheetLoading = false
                        }
                    }
                },
                onSubSheetRetry = {
                    val pid = scoreSubSheet?.parent?.commentId ?: return@PlayerDetailOverlay
                    // 1.60 发起时固定排序与缓存键：重试途中切排序时不得把旧排序结果
                    // 写进新排序缓存键，也不得错清新请求的 loading
                    val reqSort = subSheetSort
                    val ck = subCacheKey(op.bizType, op.bizId, pid, reqSort)
                    subSheetLoading = true
                    scope.launch {
                        val d = repo.scoreSubComments(op.bizType, op.bizId, pid, queryType = reqSort)
                        if (d != null) subComments[ck] = d
                        // 三重匹配：sheet 还开着、parent 没换、排序没被切换，才换数据并清 loading
                        if (scoreSubSheet != null && scoreSubSheet?.parent?.commentId == pid && subSheetSort == reqSort) {
                            scoreSubSheet = scoreSubSheet?.copy(data = subComments[ck])
                            subSheetLoading = false
                        }
                    }
                },
                scorePanelOpen = scorePanelOpen && scorePanelKey == pKey,
                onScorePanelOpen = { open ->
                    if (open) {
                        if (!HupuAccount.isLoggedIn) {
                            com.java.myapplication.ui.components.HuzaiToast.show("请先在「我的」页登录")
                        } else {
                            scorePanelKey = pKey
                            scorePanelOpen = true
                        }
                    } else scorePanelOpen = false
                },
                myScore = myScores[pKey] ?: (selfDetails[pKey]?.userScore ?: 0),
                onScoreSubmit = { v, comment ->
                    if (scorePanelSubmitting) return@PlayerDetailOverlay
                    scorePanelSubmitting = true
                    scope.launch {
                        val err = HupuAccount.scoreSave(op.bizType, op.bizId, v)
                        if (err != null) {
                            scorePanelSubmitting = false
                            com.java.myapplication.ui.components.HuzaiToast.show(err)
                            return@launch
                        }
                        myScores[pKey] = v
                        scorePanelOpen = false
                        // 1.153: 打分随带评论——官方打分弹窗本就是「打分 + 评论」一体流：
                        // 先落分，紧接着把评论以一级评论发出（parentCommentId 空、subjectId 空）。
                        if (comment.isNotEmpty()) {
                            val res = HupuAccount.publishScoreComment(
                                op.bizType, op.bizId, comment,
                                parentCommentId = "",
                                subjectId = "",
                            )
                            val cKey = "$pKey-$playerSort"
                            if (res.error == null) {
                                // 乐观上屏（服务端有延迟）：用回包真实 commentId 建一级评论条目，
                                // 服务端稍后返回同一条时按 id 去重，不会出现两条。
                                val me = HupuAccount.profile
                                val local = com.java.myapplication.data.HupuScoreComment(
                                    commentId = res.commentId.ifEmpty { "local-" + System.currentTimeMillis() },
                                    userName = me?.name ?: "我",
                                    userHead = me?.avatar,
                                    // 1.163: 本机评论也带自己的 euid（点头像/昵称同样可进主页）
                                    userId = me?.euid.orEmpty(),
                                    content = comment,
                                    score = v,
                                    lightCount = 0L,
                                    date = "刚刚",
                                    ipLocation = "",
                                    parentCommentId = "",
                                    subjectId = "",
                                )
                                val cur = playerComments[cKey]
                                playerComments[cKey] = if (cur == null) {
                                    ScoreCommentState(comments = listOf(local), commentCount = 1L, cursor = 0L, hasMore = false)
                                } else {
                                    cur.copy(
                                        comments = mergeWithOptimistic(cur.comments, listOf(local)),
                                        commentCount = maxOf(cur.commentCount, cur.commentCount + 1),
                                    )
                                }
                                com.java.myapplication.ui.components.HuzaiToast.show("已打 $v 分，评论已发布")
                                // 静默重拉第一页并合并（服务端数据到位后接管，本地条目同 id 去重）
                                val c = repo.scoreComments(
                                    op.bizType, op.bizId, cursor = 0L,
                                    refresh = true, queryType = playerSort,
                                )
                                if (c != null) {
                                    val base = playerComments[cKey]
                                    playerComments[cKey] = if (base == null) c else c.copy(
                                        comments = mergeWithOptimistic(c.comments, listOf(local)),
                                        commentCount = maxOf(c.commentCount, base.commentCount),
                                    )
                                }
                            } else {
                                com.java.myapplication.ui.components.HuzaiToast.show("已打 $v 分，评论发布失败：" + res.error)
                            }
                        } else {
                            com.java.myapplication.ui.components.HuzaiToast.show("已打 $v 分")
                        }
                        scorePanelSubmitting = false
                        // 强刷 self：更新评分分布/均分/评分人数（登录态缓存分键）
                        val d = repo.scoreSelf(op.bizType, op.bizId, refresh = true)
                        if (d != null) selfDetails[pKey] = d
                    }
                },
                onScoreDelete = {
                    if (scorePanelSubmitting) return@PlayerDetailOverlay
                    scorePanelSubmitting = true
                    scope.launch {
                        val err = HupuAccount.scoreDelete(op.bizType, op.bizId)
                        scorePanelSubmitting = false
                        if (err == null) {
                            myScores[pKey] = 0
                            scorePanelOpen = false
                            com.java.myapplication.ui.components.HuzaiToast.show("已取消评分")
                            val d = repo.scoreSelf(op.bizType, op.bizId, refresh = true)
                            if (d != null) selfDetails[pKey] = d
                        } else {
                            com.java.myapplication.ui.components.HuzaiToast.show(err)
                        }
                    }
                },
                scorePanelSubmitting = scorePanelSubmitting,
                onLightComment = { target ->
                    if (!HupuAccount.isLoggedIn) {
                        com.java.myapplication.ui.components.HuzaiToast.show("请先在「我的」页登录")
                        return@PlayerDetailOverlay
                    }
                    val k = lightKey(target)
                    val cur = scoreLightState[k] ?: target.hasLight
                    scoreLightState[k] = !cur
                    scope.launch {
                        val state = ArrayList<String>(1)
                        val err = HupuAccount.scoreLight(target.subjectId, target.commentId, !cur, state)
                        if (err != null) {
                            scoreLightState[k] = cur  // 失败回滚
                            com.java.myapplication.ui.components.HuzaiToast.show(err)
                        } else if (state.isNotEmpty()) {
                            scoreLightState[k] = state.first() == "lit"  // 服务端真相自愈
                        }
                    }
                },
                lightState = scoreLightState,
                replyTarget = scoreReplyTarget,
                replyText = scoreReplyText,
                replySending = scoreReplySending,
                optimisticReplies = optimisticScoreReplies,
                // ---------- 1.146 回复框扩展接线 ----------
                replyImages = scoreReplyImages,
                onAddReplyImages = { scorePickImages.launch("image/*") },
                onRemoveReplyImage = { u -> scoreReplyImages = scoreReplyImages - u },
                replyImageUploading = scoreReplyImageUploading,
                replyEmojiOpen = scoreReplyEmojiOpen,
                onReplyEmojiToggle = { scoreReplyEmojiOpen = !scoreReplyEmojiOpen },
                // 1.191: 表情搜索入口弹出半屏面板前，显式收起表情面板（不用 toggle，避免误反转）
                onReplyEmojiClose = { scoreReplyEmojiOpen = false },
                replyEmojiTab = scoreReplyEmojiTab,
                onReplyEmojiTabChange = { scoreReplyEmojiTab = it },
                stickerAdding = scoreStickerAdding,
                onInsertSticker = { scoreInsertSticker(it) },
                onStickerLongClick = { scoreStickerToDelete = it },
                stickerToast = HupuPrefs.stickerToast,
                replyLastImePx = scoreReplyLastImePx,
                replyPanelToKeyboardPending = scorePanelToKeyboardPending,
                onReplyPanelToKeyboard = {
                    scorePanelTargetPx = maxOf(scoreReplyLastImePx, 280)
                    scorePanelToKeyboardPending = true
                },
                onReply = { _, target ->
                    if (!HupuAccount.isLoggedIn) {
                        com.java.myapplication.ui.components.HuzaiToast.show("请先在「我的」页登录")
                    } else {
                        scoreReplyTarget = target
                        scoreReplyText = ""
                    }
                },
                onReplyTextChange = { scoreReplyText = it },
                onReplyCancel = {
                    scoreReplyTarget = null
                    scoreReplyText = ""
                    scoreReplyImages = emptyList()
                },
                onReplySend = {
                    val target = scoreReplyTarget
                    if (target != null && !scoreReplySending && !scoreReplyImageUploading) {
                        val text = scoreReplyText.trim()
                        if (text.isNotEmpty() || scoreReplyImages.isNotEmpty()) {
                            scope.launch {
                                scoreReplySending = true
                                // 图片先上传拿 URL（顺序上传，失败跳过该张）——对齐帖子回复链路
                                val urls = ArrayList<String>()
                                val uploadErrs = ArrayList<String>()
                                if (scoreReplyImages.isNotEmpty()) {
                                    scoreReplyImageUploading = true
                                    val cr = scoreCtx.contentResolver
                                    for (u in scoreReplyImages) {
                                        try {
                                            // 1.170: 带上限读取（>32MB 或读取失败 → null）
                                            val bytes = HupuImage.readCapped(cr, u)
                                            if (bytes == null) {
                                                uploadErrs.add("图片过大或无法读取")
                                                continue
                                            }
                                            // 1.157: 统一走魔数嗅探（与帖子回复同一实现），
                                            // GIF/动画 WebP 原样上传，不再被误标成 jpeg 丢动画
                                            val img = HupuImage.prepareForUpload(
                                                bytes,
                                                cr.getType(u) ?: "",
                                                u.lastPathSegment ?: "",
                                            )
                                            if (img == null) {
                                                uploadErrs.add("不支持的图片格式")
                                                continue
                                            }
                                            val r = HupuAccount.uploadReplyImage(img.bytes, img.ext, img.width, img.height)
                                            if (r.url != null) {
                                                urls.add(r.url)
                                            } else uploadErrs.add(r.error ?: "未知错误")
                                        } catch (e: Exception) {
                                            uploadErrs.add("读取图片失败: " + (e.message ?: e.javaClass.simpleName))
                                        }
                                    }
                                    scoreReplyImageUploading = false
                                    if (uploadErrs.any { it.contains("登录已过期") }) {
                                        scoreReplySending = false
                                        com.java.myapplication.ui.components.HuzaiToast.show("登录已过期，请在「我的」页重新登录")
                                        return@launch
                                    }
                                    if (urls.isEmpty() && scoreReplyImages.isNotEmpty()) {
                                        // 图片全失败：仅当文本也空时终止；否则仅发文本
                                        if (text.isEmpty()) {
                                            scoreReplySending = false
                                            com.java.myapplication.ui.components.HuzaiToast.show("图片上传失败：" + (uploadErrs.firstOrNull() ?: "未知错误"))
                                            return@launch
                                        }
                                    }
                                    if (urls.size < scoreReplyImages.size) {
                                        com.java.myapplication.ui.components.HuzaiToast.show("部分图片上传失败(${uploadErrs.firstOrNull() ?: ")"} ，已发送${urls.size}张")
                                    }
                                }
                                val res = HupuAccount.publishScoreComment(
                                    op.bizType, op.bizId, text,
                                    parentCommentId = target.commentId,
                                    subjectId = target.subjectId,
                                    images = urls,
                                )
                                if (res.error == null) {
                                    // 1.150: 恢复乐观层——实测服务端有延迟，发送后不会立刻返回这条回复，
                                    // 本地先上屏。id 用服务端回包的真实 commentId（缺失才退回 local-临时 id），
                                    // 服务端稍后返回同一条时按 commentId 去重，不会再出现「两条我的回复」。
                                    val me = HupuAccount.profile
                                    val realId = res.commentId.ifEmpty { "local-" + System.currentTimeMillis() }
                                    val local = com.java.myapplication.data.HupuScoreComment(
                                        commentId = realId,
                                        userName = me?.name ?: "我",
                                        userHead = me?.avatar,
                                        // 1.163: 本机回复也带自己的 euid
                                        userId = me?.euid.orEmpty(),
                                        content = text,
                                        score = 0,
                                        lightCount = 0,
                                        date = "刚刚",
                                        ipLocation = "",
                                        parentCommentId = target.commentId,
                                        subjectId = res.subjectId.ifEmpty { target.subjectId },
                                        images = urls,
                                    )
                                    optimisticScoreReplies[target.commentId] =
                                        (optimisticScoreReplies[target.commentId].orEmpty() + local)
                                            .distinctBy { it.commentId }
                                    com.java.myapplication.ui.components.HuzaiToast.show("回复成功")
                                    scoreReplyTarget = null
                                    scoreReplyText = ""
                                    scoreReplyImages = emptyList()
                                    // ① 楼中楼正开着：强制重拉该层（绕缓存），拿到服务端真实数据
                                    val sheetNow = scoreSubSheet
                                    if (sheetNow != null) {
                                        val pid = sheetNow.parent.commentId
                                        val sort0 = subSheetSort
                                        val ck = subCacheKey(op.bizType, op.bizId, pid, sort0)
                                        subComments.remove(ck)
                                        // 孙评论展开态失效：回复可能落在已展开的子评论下，重开会重新拉
                                        scoreSubSheet = sheetNow.copy(grandMap = emptyMap())
                                        scope.launch {
                                            val d = repo.scoreSubComments(
                                                op.bizType, op.bizId, pid,
                                                queryType = sort0, refresh = true,
                                            )
                                            if (d != null) {
                                                subComments[ck] = d
                                                if (scoreSubSheet != null &&
                                                    scoreSubSheet?.parent?.commentId == pid &&
                                                    subSheetSort == sort0
                                                ) {
                                                    scoreSubSheet = scoreSubSheet?.copy(data = d)
                                                }
                                            }
                                        }
                                    }
                                    // ② 楼层列表：静默重拉第一页并原位替换同 id 条目（保序、不缩列表、不闪骨架）
                                    val curKey = "$pKey-$playerSort"
                                    val prev = playerComments[curKey]
                                    scope.launch {
                                        val c = repo.scoreComments(
                                            op.bizType, op.bizId, cursor = 0L,
                                            refresh = true, queryType = playerSort,
                                        )
                                        if (c != null) {
                                            if (prev == null) {
                                                playerComments[curKey] = c
                                            } else {
                                                val fresh = c.comments.associateBy { it.commentId }
                                                val kept = prev.comments.map { fresh[it.commentId] ?: it }
                                                val added = c.comments.filter { n ->
                                                    prev.comments.none { it.commentId == n.commentId }
                                                }
                                                playerComments[curKey] = prev.copy(
                                                    comments = kept + added,
                                                    commentCount = maxOf(prev.commentCount, c.commentCount),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    com.java.myapplication.ui.components.HuzaiToast.show(res.error)
                                }
                                scoreReplySending = false
                            }
                        }
                    }
                },
                onExpandGrand = { sub ->
                    // 孙评论「展开更多回复」：拉该子评论的孙评论端点（subCommentList?parentCommentId=子评论id），
                    // 返回 direct 孙评论（每条自带全量内嵌后代树）；分页 getMore 可多次点击
                    val sheet0 = scoreSubSheet ?: return@PlayerDetailOverlay
                    val cur = sheet0.grandMap[sub.commentId]
                    if (cur?.loading == true) return@PlayerDetailOverlay
                    scoreSubSheet = sheet0.copy(
                        grandMap = sheet0.grandMap + (sub.commentId to (cur ?: GrandExpandState()).copy(loading = true)),
                    )
                    scope.launch {
                        val existing = scoreSubSheet?.grandMap?.get(sub.commentId) ?: GrandExpandState()
                        // Official behavior (verified against official JS + live API): the expand
                        // button ALWAYS pages via getMore as long as a cursor exists. The first
                        // subCommentList response's hasMore is unreliable (it reports false even
                        // when deeper descendants exist), so gating the second click on hasMore
                        // made it re-fetch page 1 -> zero new items -> attempted -> button gone.
                        // Fix: cursor > 0 means we have a paging position -> continue with getMore.
                        val next: ScoreCommentState? = if (existing.cursor > 0L) {
                            repo.scoreSubCommentsMore(op.bizType, op.bizId, sub.commentId, queryType = "latest", cursor = existing.cursor)
                        } else {
                            repo.scoreSubComments(op.bizType, op.bizId, sub.commentId, queryType = "latest")
                        }
                        val sheetNow = scoreSubSheet
                        if (sheetNow != null) {
                            val base = sheetNow.grandMap[sub.commentId] ?: GrandExpandState()
                            val updated = if (next != null) {
                                // 端点返回 direct 孙（自带嵌套深层后代树）——拉平后合并去重
                                val flat = next.comments.flatMap { flattenWithDescendants(it) }
                                val merged = (base.comments + flat).distinctBy { it.commentId }
                                base.copy(
                                    comments = merged,
                                    cursor = next.cursor,
                                    hasMore = next.hasMore,
                                    loading = false,
                                    // 无新增且无下一页：置 attempted（按钮退场，防端点空转）；有进展则按钮保留
                                    attempted = merged.size == base.comments.size && !next.hasMore,
                                )
                            } else {
                                // 失败：解除 loading 保留按钮可重试
                                base.copy(loading = false)
                            }
                            scoreSubSheet = sheetNow.copy(
                                grandMap = sheetNow.grandMap + (sub.commentId to updated),
                            )
                        }
                    }
                },
            )
        }
        // 1.64 评分/点亮提示条（与帖子详情页同形态：顶部胶囊、点击消失）
        // 1.146: 删除收藏表情确认弹窗（评分回复框「我的表情」长按触发）
        // 1.191: 换成 Liquid Glass 同款外观（Q 弹出入场）
        scoreStickerToDelete?.let { st ->
            LiquidGlassDialog(
                backdrop = backdrop,
                title = "删除表情",
                message = "确定从「我的表情」中移除这个表情吗？",
                confirmText = "删除",
                dismissText = "取消",
                onConfirm = {
                    HupuPrefs.removeSticker(st.url)
                    HupuPrefs.stickerToast = "已删除"
                },
                onDismiss = { scoreStickerToDelete = null },
            )
        }
        // 1.296：足球数据二级页放在**组合树最末尾** —— PredictiveBackHandler 是
        // 「最后组合的那个生效」，放在中间会被后面其它浮层/页面的手势处理器盖掉。
        if (dqRankOpen) {
            DqRankOverlay(onClose = { dqRankOpen = false })
        }
    }
}

/** 1.367: 评分页一级频道（虎扑评分 / 赛事项目）的过场状态。 */
private data class ScoreFeedTab(val common: Boolean, val game: String)

/** 1.199：筛选后没有任何比赛时的兜底（给「清除筛选」的出路，而不是白屏） */
@Composable
private fun HotFilterEmpty(onClear: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "没有符合当前筛选的比赛",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // 1.199b（真机反馈）：改用 kyant 液态玻璃按钮（与「关注/发布」同源），
            // 不再自绘文字胶囊
            // 1.224o：空态里的"清除筛选"是**次级操作**，改玻璃底 + 主题色文字
            //（实心主题色在白底空态里过于抢眼，与整体玻璃语言不搭）
            val clearDark = isAppDarkTheme()
            LiquidButton(
                onClick = onClear,
                fill = buttonFill(clearDark),
                border = buttonBorder(clearDark),
                shape = RoundedCornerShape(50),
                height = 40.dp,
                contentPadding = 18.dp,
            ) {
                Text(
                    "清除筛选",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
