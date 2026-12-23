package com.java.myapplication.ui.pages

import androidx.activity.compose.PredictiveBackHandler
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.java.myapplication.data.HupuAccount
import com.java.myapplication.data.HupuBlacklist
import com.java.myapplication.data.HupuFollowStore
import com.java.myapplication.ui.components.HupuIcons
import com.java.myapplication.data.HupuFollowUser
import com.java.myapplication.data.HupuFloorReplies
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.data.HupuProfileReply
import com.java.myapplication.data.HupuProfileThread
import com.java.myapplication.data.HupuRepository
import com.java.myapplication.data.HupuThread
import com.java.myapplication.data.HupuThreadDetail
import com.java.myapplication.data.HupuUserProfile
import com.java.myapplication.ui.components.ErrorRetry
import com.java.myapplication.ui.components.FeedItem
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.formatCount
import com.java.myapplication.ui.components.thumbnailUrl
import com.java.myapplication.ui.components.glassBorder
import com.java.myapplication.ui.components.glassFill
import com.java.myapplication.ui.components.glassPress
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.glass.LiquidButton
import com.java.myapplication.ui.glass.LiquidGlassButton
import com.java.myapplication.ui.glass.LiquidGlassCard
import com.java.myapplication.ui.glass.buttonBorder
import com.java.myapplication.ui.glass.buttonFill
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.topBarGlassBorder
import com.java.myapplication.ui.glass.topBarGlassSurface
import com.java.myapplication.ui.glass.liquidPressTransform
import com.java.myapplication.ui.glass.rememberLiquidHighlight
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.java.myapplication.ui.theme.isAppDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.glass.FrostedHeaderLayout
import com.java.myapplication.ui.components.LiquidBackButton
import com.java.myapplication.ui.components.LiquidIconButton
import com.java.myapplication.ui.components.TabSlideContent
import com.java.myapplication.ui.components.rememberTabSwipeState
import com.java.myapplication.ui.components.tabSwipeSwitch
import com.java.myapplication.ui.components.tabSwipeTargetIndex
import com.java.myapplication.ui.components.HuzaiToast

/**
 * \u7528\u6237\u4e3b\u9875\uff08\u76d6\u5165\u5f0f\u4e8c\u7ea7\u9875\uff09\uff1a\u8d44\u6599\u5361\uff08\u65e0\u80cc\u666f\u56fe\uff0c\u65b9\u6848A\uff09+ \u7edf\u8ba1\u884c + \u53d1\u5e16/\u56de\u5e16\u53cc Tab\u3002
 * \u6570\u636e\uff1am.hupu.com/user/{euid} \u79fb\u52a8 UA SSR\uff0c\u4e00\u6b21\u8bf7\u6c42\u62ff\u5230\u8d44\u6599\u5361 + 20+20 \u6761\u76ee\u3002
 * \u6761\u76ee\u70b9\u51fb \u2192 \u5e16\u5b50\u8be6\u60c5\uff08\u672c\u9875\u81ea\u5e26 ThreadDetailOverlay \u5bbf\u4e3b\uff0c\u4e0e HistoryPage \u540c\u6b3e\u7f13\u5b58\u7b56\u7565\uff09\u3002
 */
@Composable
fun UserProfilePage(
    euid: String,
    onClose: () -> Unit,
    /** 1.222: 层叠序号——从「黑名单管理页」再进主页时需盖在该页之上（该页 zIndex=2f） */
    zIndex: Float = 1f,
) {
    val repo = remember { HupuRepository() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // 1.222: 顶栏「更多」→ Liquid Glass 弹窗（按钮纵向排列）。
    // 弹窗必须采样同一窗口的 LayerBackdrop，所以给「内容」挂记录层，
    // 弹窗自身作为它之后的兄弟节点（否则会采到自己 / 跨窗口取不到像素）。
    val pageBg = MaterialTheme.colorScheme.background
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(pageBg)
        drawContent()
    }
    var showMore by remember { mutableStateOf(false) }
    // \u540c\u4e00 euid \u7684\u4e0a\u5c42\u53cd\u590d\u8fdb\u51fa\u4e0d\u91cd\u62c9\uff1brefresh=true \u65f6\u91cd\u62c9
    var profile by remember { mutableStateOf<HupuUserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) } // 0=\u53d1\u5e16 1=\u56de\u5e16 2=\u63a8\u8350 3=\u6536\u85cf 4=\u5173\u6ce8
    // \u5355\u8def\u5f84\uff1a\u767b\u5f55\u540e\u624d\u53ef\u67e5\u770b\u4e3b\u9875\uff0c\u4e0d\u518d\u56de\u9000\u79fb\u52a8\u7248 SSR
    val logged = HupuAccount.isLoggedIn
    var followType by remember { mutableStateOf(1) }
    // 1.127 本地关注态（服务端无关注状态查询，见 HupuFollowStore）；null = 未知/不适用
    // 入参可能是短 puid（关注列表入口）或 euid：能确定「已关注」就第一帧直接渲染
    var followed by remember(euid) { mutableStateOf(HupuFollowStore.fastFollowed(euid)) }
    var followBusy by remember { mutableStateOf(false) }
    // 1.221：本地黑名单态（纯本地、**不需要登录**；拉黑后该人的帖子/回复/评分评论不再出现）
    var blacklisted by remember(euid) { mutableStateOf(false) }
    // \u76d6\u5165\u52a8\u753b + \u4e8c\u7ea7\u9875\u8ba1\u6570\uff08Tab \u680f\u9690\u85cf\uff09\uff1a\u4e0e HistoryPage \u540c\u6b3e
    val progress = remember { Animatable(0f) }
    DisposableEffect(Unit) {
        SecondaryPage.enter()
        onDispose { SecondaryPage.exit() }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(280)) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (closing) {
            // \u8ba1\u6570\u56de\u6536\u7edf\u4e00\u7531 onDispose \u5b8c\u6210\uff1a\u6b64\u5904\u518d exit \u4f1a\u5728\u5d4c\u5957\u65f6\u505a\u8d70\u4e0b\u5c42\u9875\u8ba1\u6570\uff0c\u5bfc\u81f4 Tab \u680f\u63d0\u524d\u56de\u5f52
            progress.animateTo(0f, tween(280))
            onClose()
        }
    }
    // \u8fd4\u56de\u624b\u52bf\uff1a\u8ddf\u624b\u900f\u660e\u5ea6\uff08\u4e0e\u5176\u4ed6\u4e8c\u7ea7\u9875\u540c\u6b3e\uff09
    PredictiveBackHandler { events ->
        if (closing) {
            events.collect { }
            return@PredictiveBackHandler
        }
        try {
            events.collect { event ->
                progress.snapTo(1f - event.progress)
            }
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

    // ---------- \u5e16\u5b50\u8be6\u60c5\u5bbf\u4e3b\uff08\u4e0e HistoryPage \u540c\u6b3e\uff1a\u72b6\u6001\u5916\u7f6e\u7f13\u5b58\uff09 ----------
    var openedThread by remember { mutableStateOf<HupuThread?>(null) }
    // 1.192: 本层「已计数」标记——连点多个条目时 enter 只发生一次，防 Tab 栏计数泄漏
    var upThreadEntered by remember { mutableStateOf(false) }
    var threadClosing by remember { mutableStateOf(false) }
    var threadLoading by remember { mutableStateOf(false) }
    var threadLoadingMore by remember { mutableStateOf(false) }
    var threadSortSeq by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val threadDetails = remember { mutableStateMapOf<String, HupuThreadDetail>() }
    val floorStates = remember { mutableStateMapOf<String, HupuFloorReplies>() }
    val floorLoading = remember { mutableStateMapOf<String, Boolean>() }
    val floorLoadingMore = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()
    // \u7528\u6237\u4e3b\u9875\u6808\uff1a\u5173\u6ce8\u5217\u8868\u70b9\u8fdb\u5176\u4ed6\u7528\u6237\u65f6\u5c42\u5c42\u53e0\u52a0\uff08\u6bcf\u5c42\u72ec\u7acb\u7ec4\u5408\u3001\u72b6\u6001\u4fdd\u7559\uff09\uff0c\u8fd4\u56de\u9010\u5c42\u5f39\u51fa
    val userPageStack = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    // 1.104: 私信入口——从用户主页直接开聊（复用 PmChatPage，puid 即数字型 euid）
    var pmConv by remember { mutableStateOf<PmConversation?>(null) }
    var pmEpoch by remember { mutableIntStateOf(0) }

    /** 1.126 关注 / 取关：本地乐观翻转，请求失败回滚并提示 */
    fun toggleFollow() {
        val p = profile ?: return
        if (followBusy) return
        if (!HupuAccount.isLoggedIn) {
            com.java.myapplication.ui.components.HuzaiToast.show("请先在「我的」页登录")
            return
        }
        if (p.puid.isEmpty()) {
            com.java.myapplication.ui.components.HuzaiToast.show("用户信息不完整，稍后再试")
            return
        }
        val target = !(followed ?: false)
        followed = target
        followBusy = true
        scope.launch {
            val err = if (target) HupuAccount.followUser(p.puid) else HupuAccount.unfollowUser(p.puid)
            if (err == null) {
                HupuFollowStore.markFollowed(p.puid, target)
                com.java.myapplication.ui.components.HuzaiToast.show(if (target) "已关注" else "已取消关注")
            } else {
                followed = !target
                com.java.myapplication.ui.components.HuzaiToast.show(err)
            }
            followBusy = false
        }
    }

    /**
     * 1.221 拉黑 / 取消拉黑：**纯本地**操作（不影响服务端、不需要登录），
     * 立即生效并给出与「关注」同款的顶部提示。
     * 同时记下 puid 与 euid —— 不同接口给的 id 不一定同值，两个都记才不会漏过滤。
     */
    fun toggleBlacklist() {
        val p = profile ?: return
        val ids = listOf(p.puid, p.euid)
        if (ids.all { it.isBlank() }) {
            com.java.myapplication.ui.components.HuzaiToast.show("用户信息不完整，稍后再试")
            return
        }
        if (!blacklisted) {
            if (HupuPrefs.addToBlacklist(ids, p.name, p.avatar)) {
                blacklisted = true
                com.java.myapplication.ui.components.HuzaiToast.show("已拉黑 ${p.name}")
            } else {
                // 已存在（幂等）或已达上限
                blacklisted = HupuPrefs.isBlacklistedAny(ids)
                com.java.myapplication.ui.components.HuzaiToast.show(if (blacklisted) "已在黑名单中" else "黑名单已满（${HupuBlacklist.MAX_ENTRIES}）")
            }
        } else {
            HupuPrefs.removeFromBlacklist(ids)
            blacklisted = false
            com.java.myapplication.ui.components.HuzaiToast.show("已移出黑名单")
        }
    }

    fun openDetail(t: HupuThread) {
        // 1.223y: 补写浏览记录 —— 此前只有首页/专区/浏览记录三个宿主会写，
        // 从「用户主页」进来的帖子不会进历史（老问题，与本次改动无关）。
        HupuPrefs.addHistory(
            com.java.myapplication.data.HupuHistoryEntry(
                tid = t.tid,
                title = t.title,
                topicName = t.topic?.name ?: "",
                lights = t.lights,
                replies = t.replies,
                read = t.read,
                visitedAt = System.currentTimeMillis(),
            )
        )
        threadClosing = false
        if (!upThreadEntered) { upThreadEntered = true; SecondaryPage.enter() }
        openedThread = t
        threadLoading = !threadDetails.containsKey(t.tid)
    }
    fun openFloor(tid: String, pid: String, r: com.java.myapplication.data.HupuReply) {
        if (floorStates.containsKey(r.pid)) return
        floorLoading[r.pid] = true
        scope.launch {
            delay(120)
            if (floorStates.containsKey(r.pid)) {
                floorLoading[r.pid] = false
                return@launch
            }
            val fr = repo.floorReplies(tid, r)
            if (fr != null) floorStates[r.pid] = fr
            floorLoading[r.pid] = false
        }
    }
    fun loadFloorMore(tid: String, pid: String, fr: HupuFloorReplies) {
        if (floorLoadingMore[pid] == true || !fr.hasMore) return
        val lastPid = fr.subReplies.lastOrNull { it.depth == 0 }?.pid ?: return
        floorLoadingMore[pid] = true
        scope.launch {
            val next = repo.floorReplies(tid, com.java.myapplication.data.HupuReply(pid = pid), maxpid = lastPid)
            val cur = floorStates[pid]
            if (next != null && cur != null) {
                val merged = (cur.subReplies + next.subReplies).distinctBy { it.pid }
                floorStates[pid] = cur.copy(subReplies = merged, hasMore = next.hasMore)
            }
            floorLoadingMore[pid] = false
        }
    }
    fun closeDetail() {
        threadClosing = true
    }
    // 1.123: 详情页时效性——每次进入都强刷；有缓存秒开第一帧，新数据到达后无缝替换
    LaunchedEffect(openedThread?.tid) {
        val t = openedThread ?: return@LaunchedEffect
        val tid = t.tid
        val mySeq = threadSortSeq
        if (threadDetails.containsKey(tid)) {
            val old = threadDetails[tid]
            val fresh = repo.threadDetail(tid, refresh = true)
            if (fresh != null && openedThread?.tid == tid && mySeq == threadSortSeq) {
                threadDetails[tid] = repo.mergeThreadDetail(old, fresh)
            }
        } else {
            threadLoading = true
            val cached = repo.threadDetailCached(tid)
            if (cached != null && openedThread?.tid == tid && mySeq == threadSortSeq) {
                threadDetails[tid] = cached
                threadLoading = false
                val fresh = repo.threadDetail(tid, refresh = true)
                if (fresh != null && openedThread?.tid == tid && mySeq == threadSortSeq) {
                    threadDetails[tid] = repo.mergeThreadDetail(threadDetails[tid], fresh)
                }
            } else {
                delay(120)
                if (threadDetails.containsKey(tid)) return@LaunchedEffect
                val d = repo.threadDetail(tid)
                if (d != null && mySeq == threadSortSeq) threadDetails[tid] = d
                if (openedThread?.tid == tid) threadLoading = false
            }
        }
    }

    // \u6570\u636e\u62c9\u53d6\uff08\u6253\u5f00\u77ac\u95f4\u7f6e loading\uff0c\u5931\u8d25\u6001\u53ea\u5728\u771f\u5b9e\u5931\u8d25\u540e\u51fa\u73b0\uff09
    LaunchedEffect(euid) {
        // 1.190: 命中内存缓存 → 第一帧就用真实资料渲染（零骨架），随后仍请求刷新覆盖
        val cached = repo.cachedUserInfo(euid)
        if (cached != null && profile == null) profile = cached
        loading = profile == null
        failed = false
        // \u767b\u5f55\u6001\u4f18\u5148 PC \u4e2a\u4eba\u4e2d\u5fc3 getUserInfo\uff08\u58f0\u671b/IP/\u771f\u5b9e\u8ba1\u6570/isSelf\uff09\uff1b\u5931\u8d25\u56de\u9000\u79fb\u52a8 SSR
        val p = if (HupuAccount.isLoggedIn) repo.spaceUserInfo(euid) else null
        if (p != null) {
            profile = p
            loading = false
        } else {
            // \u7f13\u51b2\uff1a\u547d\u4e2d\u78c1\u76d8\u7f13\u5b58\u65f6\u4e0d\u95ea\u5931\u8d25\u6001
            delay(200)
            if (profile == null) {
                failed = true
                loading = false
            }
        }
    }

    fun refresh() {
        scope.launch {
            loading = profile == null
            val p = if (HupuAccount.isLoggedIn) repo.spaceUserInfo(euid) else null
            if (p != null) profile = p
            loading = false
        }
    }

    // 1.127 关注态：先读本地集合；未校准时后台全量同步一次（失败保留旧值）
    LaunchedEffect(profile?.puid, HupuFollowStore.version) {
        val p = profile
        if (p == null || p.isSelf || p.puid.isEmpty() || !HupuAccount.isLoggedIn) {
            followed = null
            return@LaunchedEffect
        }
        // 集合未校准（冷启动首次）时「未命中」不足以下结论，保持未知，等同步结果
        followed = if (HupuFollowStore.isFollowed(p.puid)) true
        else if (HupuFollowStore.synced) false
        else null
    }
    // 1.221 黑名单态：资料到达后按本地表同步；订阅版本号 → 管理页删除后本页按钮即时回位
    LaunchedEffect(profile?.puid, profile?.euid, HupuPrefs.blacklistVersion) {
        val p = profile ?: return@LaunchedEffect
        blacklisted = HupuPrefs.isBlacklistedAny(listOf(p.puid, p.euid))
    }
    LaunchedEffect(profile?.puid) {
        val p = profile
        if (p == null || p.isSelf || p.puid.isEmpty() || !HupuAccount.isLoggedIn) return@LaunchedEffect
        HupuFollowStore.rememberId(p.euid, p.puid)
        if (HupuFollowStore.shouldSync()) {
            val ok = HupuFollowStore.sync()
            if (!ok && !HupuFollowStore.synced) {
                // 同步失败且从未校准：退化为「未关注」，否则按钮永远不出现
                followed = false
            }
        }
    }
    // ---------- 用户主页 Tab：每页各自维护列表状态，支持左右跟手滑动切换 ----------
    // 1.193: Tab 行横滑状态提到页面级 —— 若 remember 写在 LazyColumn item 内部，
    // 该 item 划出屏幕被回收后滚动位置会被重置回最左。
    val tabsScroll = rememberScrollState()
    // 1.394：与首页 / 专区 / 搜索结果同款的 Tab 左右滑动切换
    val profileSwipeState = rememberTabSwipeState()
    // 1.400：信息流列表状态按页面 key 持久化（资料卡 / Tab 条静止后，由当前信息流滚动驱动头部收起）
    val feedListStates = remember(euid) { mutableMapOf<String, LazyListState>() }
    fun feedListStateFor(key: String): LazyListState = feedListStates.getOrPut(key) { LazyListState() }
    // 1.401：信息流数据缓存提到页面级 —— 滑动预览页与松手提交后的正式页共用同一份状态，
    // 避免预览加载一次、提交重建后又加载一次；同一页面在本页存活期内只拉一次首屏。
    val feedStates = remember(euid) { mutableMapOf<String, ProfileFeedState>() }
    fun feedStateFor(key: String): ProfileFeedState = feedStates.getOrPut(key) { ProfileFeedState() }

    fun ensureFeedLoaded(spec: ProfileFeedSpec) {
        val st = feedStateFor(spec.key)
        if (st.loaded || st.loading) return
        val prof = profile ?: return
        if (!logged) return
        if (spec.tab == 3 && !prof.isSelf) return
        st.loading = true
        st.endReached = false
        st.page = 1
        scope.launch {
            try {
                when (spec.tab) {
                    0 -> {
                        val its = repo.spaceThreads(euid, 1)
                        st.items.addAll(its.map { ListItem.Th(it) })
                        st.endReached = its.size < 30
                    }
                    1 -> {
                        val pr = repo.spaceReplies(euid, 1)
                        st.cursor = pr.second
                        st.items.addAll(pr.first.map { ListItem.Rp(it) })
                        st.endReached = pr.first.isEmpty()
                    }
                    2 -> {
                        val its = repo.spaceRecommends(euid, 1)
                        st.items.addAll(its.map { ListItem.Th(it) })
                        st.endReached = its.size < 30
                    }
                    3 -> {
                        val its = repo.spaceFavorites(euid, 1)
                        st.items.addAll(its.map { ListItem.Th(it) })
                        st.endReached = its.size < 30
                    }
                    4 -> {
                        val its = repo.spaceFollows(euid, spec.followType, 1)
                        st.items.addAll(its.map { ListItem.Fo(it) })
                        st.endReached = its.size < 30
                    }
                }
                st.loaded = true
            } finally {
                st.loading = false
            }
        }
    }

    fun loadMoreFeed(spec: ProfileFeedSpec) {
        val st = feedStateFor(spec.key)
        if (!logged || st.loading || !st.loaded || st.endReached) return
        val prof = profile ?: return
        if (spec.tab == 3 && !prof.isSelf) return
        st.loading = true
        scope.launch {
            try {
                when (spec.tab) {
                    0 -> {
                        val its = repo.spaceThreads(euid, st.page + 1)
                        if (its.isEmpty()) st.endReached = true
                        else {
                            st.page += 1
                            st.items.addAll(its.map { ListItem.Th(it) })
                        }
                    }
                    1 -> {
                        val pr = repo.spaceReplies(euid, st.page + 1, st.cursor)
                        if (pr.first.isEmpty()) st.endReached = true
                        else {
                            st.page += 1
                            st.cursor = pr.second
                            st.items.addAll(pr.first.map { ListItem.Rp(it) })
                        }
                    }
                    2 -> {
                        val its = repo.spaceRecommends(euid, st.page + 1)
                        if (its.isEmpty()) st.endReached = true
                        else {
                            st.page += 1
                            st.items.addAll(its.map { ListItem.Th(it) })
                        }
                    }
                    3 -> {
                        val its = repo.spaceFavorites(euid, st.page + 1)
                        if (its.isEmpty()) st.endReached = true
                        else {
                            st.page += 1
                            st.items.addAll(its.map { ListItem.Th(it) })
                        }
                    }
                    4 -> {
                        val its = repo.spaceFollows(euid, spec.followType, st.page + 1)
                        if (its.isEmpty()) st.endReached = true
                        else {
                            st.page += 1
                            st.items.addAll(its.map { ListItem.Fo(it) })
                        }
                    }
                }
            } finally {
                st.loading = false
            }
        }
    }

    // 账号身份变化（例如刷新后确认是否本人）时，若停在仅本人可见的「收藏」页则回到发帖页
    LaunchedEffect(profile?.isSelf) {
        if (profile?.isSelf == false && tab == 3) tab = 0
    }
    Box(
        Modifier
            .fillMaxSize()
            .zIndex(zIndex)
            .graphicsLayer { translationX = (1f - progress.value) * size.width }
            .background(MaterialTheme.colorScheme.background)
            .tapGuard(),
    ) {
        // 1.198：顶栏浮空（可选效果，默认关；关闭时退回原有观感）
        FrostedHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            header = {

            // \u9876\u680f\uff1a\u8fd4\u56de + \u6635\u79f0\uff08\u907f\u8ba9\u72b6\u6001\u680f\uff09
            CenteredTopBar(
                title = "用户主页",
                onBack = { closing = true },
                actions = {
                    // 1.222: 顶栏右侧「更多」——打开 Liquid Glass 操作弹窗（按钮纵向排列）。
                    // 只有存在可用操作（非本人主页、且有 id）时才显示，避免弹出空菜单。
                    val canMore = profile?.let {
                        !it.isSelf && (it.puid.isNotEmpty() || it.euid.isNotEmpty())
                    } == true
                    if (canMore) {
                        LiquidIconButton(
                            icon = HupuIcons.MoreHoriz,
                            contentDescription = "更多",
                            onClick = { showMore = true },
                        )
                    }
                },
            )
            },
        ) { topInset ->
        Column(Modifier.fillMaxSize().layerBackdrop(pageBackdrop)) {

            when {
                loading -> LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp + topInset, bottom = 16.dp)) {
                    items(6) { i ->
                        Box(
                            Modifier
                                .padding(vertical = 8.dp)
                                .fillMaxWidth()
                                .height(if (i == 0) 180.dp else 88.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface),
                        )
                    }
                }
                failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorRetry { refresh() }
                }
                else -> {
                    // 1.198：内容已在 FrostedHeaderLayout 的 lambda 内，裸 return 不允许 → 带标签返回
                    val p = profile ?: return@FrostedHeaderLayout
                    // 1.193: 数据行已并入资料卡，回调在这里算好再传进去
                    //   （1.179 语义不变：粉丝 → 关注我的/关注TA的；关注 → 我关注的/TA关注的）
                    val openFollowers: (() -> Unit)? =
                        if (logged) ({ tab = 4; followType = 2 }) else null
                    val openFollowing: (() -> Unit)? =
                        if (logged) ({ tab = 4; followType = 1 }) else null
                    val openPm: (() -> Unit)? = if (!p.isSelf && p.puid.isNotEmpty()) {
                        {
                            pmConv = PmConversation(
                                puid = p.puid.toLongOrNull() ?: 0L,
                                sid = 0L,
                                name = p.name,
                                avatar = p.avatar.ifEmpty { null },
                                lastContent = "",
                                lastTime = 0L,
                                unread = 0,
                                isSystem = false,
                            )
                            pmEpoch++
                        }
                    } else null
                    // 1.400：信息流分页顺序（主 Tab；关注页再拆成两个二级页）—— 用于滑动方向和手势切换
                    val feedPages = remember(logged, p.isSelf) {
                        when {
                            !logged -> listOf(
                                ProfileFeedSpec(0, 1),
                                ProfileFeedSpec(1, 1),
                            )
                            p.isSelf -> listOf(
                                ProfileFeedSpec(0, 1),
                                ProfileFeedSpec(1, 1),
                                ProfileFeedSpec(2, 1),
                                ProfileFeedSpec(3, 1),
                                ProfileFeedSpec(4, 1),
                                ProfileFeedSpec(4, 2),
                            )
                            else -> listOf(
                                ProfileFeedSpec(0, 1),
                                ProfileFeedSpec(1, 1),
                                ProfileFeedSpec(2, 1),
                                ProfileFeedSpec(4, 1),
                                ProfileFeedSpec(4, 2),
                            )
                        }
                    }
                    val feedSpec = ProfileFeedSpec(tab, if (tab == 4) followType else 1)
                    fun swipeFeed(delta: Int) {
                        val next = tabSwipeTargetIndex(
                            feedPages.indexOf(feedSpec), delta, feedPages.size,
                        ) ?: return
                        val target = feedPages[next]
                        tab = target.tab
                        if (target.tab == 4) followType = target.followType
                    }
                    val activeListState = feedListStateFor(feedSpec.key)
                    var headerPx by remember { mutableIntStateOf(0) }
                    val density = LocalDensity.current
                    // 资料卡 + Tab 条总高度（含顶栏避让）作为信息流首个占位；滚动时按当前信息流位移同步收起
                    val collapsePx by remember(activeListState) {
                        derivedStateOf {
                            if (headerPx <= 0) 0
                            else if (activeListState.firstVisibleItemIndex == 0) {
                                activeListState.firstVisibleItemScrollOffset.coerceAtMost(headerPx)
                            } else headerPx
                        }
                    }
                    val headerHeight = with(density) { headerPx.toDp() }
                    Box(Modifier.fillMaxSize()) {
                        // 1.400：只有 Tab 条下面的信息流参与左右滑动与页面切换动画；
                        // 资料卡与 Tab 条（含关注二级分组）作为静止头部覆盖在上方，不参与切换动画。
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (logged) Modifier.tabSwipeSwitch(
                                        onPrevious = { swipeFeed(-1) },
                                        onNext = { swipeFeed(1) },
                                        state = profileSwipeState,
                                    ) else Modifier
                                ),
                        ) {
                            TabSlideContent(
                                targetState = feedSpec,
                                tabIndex = { spec -> feedPages.indexOf(spec).coerceAtLeast(0) },
                                modifier = Modifier.fillMaxSize(),
                                swipeState = profileSwipeState,
                                pageStates = feedPages,
                            ) { spec ->
                                ProfileFeedPage(
                                    p = p,
                                    logged = logged,
                                    selectedTab = spec.tab,
                                    followType = spec.followType,
                                    state = feedStateFor(spec.key),
                                    listLs = feedListStateFor(spec.key),
                                    headerSpacerHeight = headerHeight,
                                    onLoad = { ensureFeedLoaded(spec) },
                                    onLoadMore = { loadMoreFeed(spec) },
                                    onOpenThread = { openDetail(it) },
                                    onOpenUser = { pu -> if (pu.isNotEmpty()) userPageStack.add(pu) },
                                )
                            }
                        }
                        // 静止头部：资料卡 + 主 Tab 条 + 关注二级 Tab。纵向随信息流滚动收起，横向不随切换滑动。
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                                .graphicsLayer { translationY = -collapsePx.toFloat() }
                                .background(MaterialTheme.colorScheme.background)
                                .onSizeChanged { headerPx = it.height }
                                .padding(top = topInset)
                                .padding(horizontal = 16.dp),
                        ) {
                            Spacer(Modifier.height(4.dp))
                            ProfileCard(
                                p = p,
                                onOpenFollowers = openFollowers,
                                onOpenFollowing = openFollowing,
                                showFollow = !p.isSelf && logged && p.puid.isNotEmpty(),
                                followed = followed,
                                followBusy = followBusy,
                                onToggleFollow = { toggleFollow() },
                                onPm = openPm,
                            )
                            Spacer(Modifier.height(10.dp))
                            // 1.193: Tab 行可横向滑动（登录态 5 个 chip 窄屏会溢出）
                            // 1.413：上下各 3dp 内边距在滚动视口内，给玻璃 Tab 按压形变留余量
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(tabsScroll)
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (logged) {
                                    TabChip("发帖 ${formatCount(p.msgCount)}", tab == 0) { tab = 0 }
                                    TabChip("回帖 ${formatCount(p.postCount)}", tab == 1) { tab = 1 }
                                    TabChip("推荐 ${formatCount(p.recommendCount)}", tab == 2) { tab = 2 }
                                    if (p.isSelf) TabChip("收藏", tab == 3) { tab = 3 }
                                    TabChip("关注", tab == 4) { tab = 4 }
                                } else {
                                    TabChip("发帖 ${formatCount(p.msgCount)}", tab == 0) { tab = 0 }
                                    TabChip("回帖 ${formatCount(p.postCount)}", tab == 1) { tab = 1 }
                                }
                            }
                            // 关注 Tab 的二级分组（同样属于 Tab 条，不参与信息流切换动画）
                            if (logged && tab == 4) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TabChip(if (p.isSelf) "我关注的" else "TA关注的", followType == 1) {
                                        if (followType != 1) followType = 1
                                    }
                                    TabChip(if (p.isSelf) "关注我的" else "关注TA的", followType == 2) {
                                        if (followType != 2) followType = 2
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // \u5e16\u5b50\u8be6\u60c5\u9875\uff08\u76d6\u5165\u5f0f\uff1b\u7ec4\u5408\u987a\u5e8f\u5728\u5217\u8868\u4e4b\u540e \u2192 \u76d6\u5728\u5176\u4e0a\uff09
        val ot = openedThread
        if (ot != null) {
            // 1.192: 本层离开组合时兜底回收计数（正常退场已由 onExitStart 提前回收）
            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose { if (upThreadEntered) { upThreadEntered = false; SecondaryPage.exit() } }
            }
            val d = threadDetails[ot.tid]
            ThreadDetailOverlay(
                tid = ot.tid,
                titleText = ot.title,
                detail = d,
                loading = threadLoading,
                loadingMore = threadLoadingMore,
                closing = threadClosing,
                onBack = { closeDetail() },
                onExitStart = { if (upThreadEntered) { upThreadEntered = false; SecondaryPage.exit() } },
                onClosed = {
                    threadClosing = false
                    openedThread = null
                    // 1.228c：关闭即清掉该帖缓存 —— 页码跳转是临时视图状态，
                    // 重开必须回到第 1 页（否则会停在上次跳到的页）。
                    threadDetails.remove(ot.tid)
                },
                onRefresh = {
                    val mySeq = threadSortSeq
                    scope.launch {
                        threadLoading = true
                        val cur = threadDetails[ot.tid]
                        val desc = cur?.descReplies == true
                        val nd = repo.threadDetailDirected(ot.tid, desc, refresh = true)
                        if (nd != null && mySeq == threadSortSeq && openedThread?.tid == ot.tid) threadDetails[ot.tid] = if (desc) nd else repo.mergeThreadDetail(cur, nd)
                        threadLoading = false
                    }
                },
                onLoadMore = {
                    val cur = threadDetails[ot.tid] ?: return@ThreadDetailOverlay
                    if (threadLoadingMore || !repo.hasMoreReplies(cur)) return@ThreadDetailOverlay
                    val mySeq = threadSortSeq
                    scope.launch {
                        threadLoadingMore = true
                        val next = repo.threadRepliesNext(ot.tid, cur)
                        if (next != null && mySeq == threadSortSeq && openedThread?.tid == ot.tid) {
                            val merged = (cur.replies + next.replies).distinctBy { it.pid }
                            threadDetails[ot.tid] = next.copy(replies = merged)
                        }
                        threadLoadingMore = false
                    }
                },
                onJumpReplyPage = { page ->
                    val cur = threadDetails[ot.tid] ?: return@ThreadDetailOverlay
                    if (threadLoadingMore) return@ThreadDetailOverlay
                    val mySeq = threadSortSeq
                    scope.launch {
                        threadLoadingMore = true
                        val jumped = repo.threadRepliesJump(ot.tid, cur, page)
                        if (jumped != null && mySeq == threadSortSeq && openedThread?.tid == ot.tid) {
                            threadDetails[ot.tid] = jumped
                        }
                        threadLoadingMore = false
                    }
                },
                onSortChanged = { desc ->
                    // 1.185c: 每次意图推进序号——迟到的旧响应据此被丢弃（连点不再来回闪）
                    val mySeq = ++threadSortSeq
                    val cur = threadDetails[ot.tid]
                    if (cur != null && cur.descReplies != desc) {
                        scope.launch {
                            val d = repo.repliesDirected(ot.tid, cur, desc)
                            if (d != null && mySeq == threadSortSeq && openedThread?.tid == ot.tid) threadDetails[ot.tid] = d
                        }
                    }
                },
                floorStates = floorStates,
                floorLoading = floorLoading.keys,
                floorLoadingMore = floorLoadingMore.keys,
                onOpenFloor = { r -> openedThread?.let { t -> openFloor(t.tid, r.pid, r) } },
                onFloorLoadMore = { pid, fr -> openedThread?.let { t -> loadFloorMore(t.tid, pid, fr) } },
            )
        }
        // \u5b50\u7528\u6237\u4e3b\u9875\u6808\uff1a\u9010\u5c42\u76d6\u5165\uff0c\u8fd4\u56de\u9010\u5c42\u9000\u51fa
        userPageStack.forEachIndexed { si, subEuid ->
            androidx.compose.runtime.key(si) {
                UserProfilePage(euid = subEuid, onClose = { userPageStack.removeAt(si) })
            }
        }
        // 1.104: 用户主页私信聊天页（盖入，puid 即 euid；点顶栏可跳对方主页——此处传 null 防循环）
        // 1.126 关注反馈（置顶显示，点击立即消失）
        pmConv?.let { c ->
            if (pmEpoch > 0) {
                androidx.compose.runtime.key(pmEpoch) {
                    PmChatPage(
                        conv = c,
                        onClose = { pmEpoch = 0; pmConv = null },
                    )
                }
            }
        }
        // ---------- 1.222 「更多」弹窗（Liquid Glass，按钮纵向排列） ----------
        // 位置：作为「内容记录层」之后的兄弟节点（毛玻璃才能正确采样背后的页面像素）。
        // 目前只有一项：拉黑 / 取消拉黑该用户（纯本地、不需要登录）。
        val moreTarget = profile
        if (showMore && moreTarget != null && !moreTarget.isSelf) {
            val hasId = moreTarget.puid.isNotEmpty() || moreTarget.euid.isNotEmpty()
            if (hasId) {
                LiquidGlassCard(
                    backdrop = pageBackdrop,
                    onDismiss = { showMore = false },
                ) { close ->
                    Text(
                        "更多操作",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
                    )
                    Text(
                        moreTarget.name,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
                    )
                    LiquidGlassButton(
                        text = "分享该用户",
                        accent = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                    ) {
                        // 分享的是官方用户主页链接（my.hupu.com/{euid}），无 euid 时退回 puid
                        val shareId = moreTarget.euid.ifEmpty { moreTarget.puid }
                        shareLinkToSystem(
                            ctx = ctx,
                            chooserTitle = "分享用户主页",
                            shareText = "「${moreTarget.name}」的虎扑主页",
                            shareUrl = "https://my.hupu.com/$shareId",
                        )
                        close()
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassButton(
                        text = if (blacklisted) "取消拉黑该用户" else "拉黑该用户",
                        accent = false,
                        contentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                    ) {
                        toggleBlacklist()
                        close()
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassButton(
                        text = "取消",
                        accent = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                    ) { close() }
                }
            }
        }
    }
}

/** 1.401：用户主页单页信息流缓存（跨预览页 / 正式页共享，防止左右滑动切页时重复加载） */
private class ProfileFeedState {
    val items = mutableStateListOf<ListItem>()
    var loaded by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var endReached by mutableStateOf(false)
    var page by mutableStateOf(1)
    var cursor by mutableStateOf(0L)
}

/** 1.400：用户主页信息流分页标识（关注 Tab 再按 followType 拆成两页） */
private data class ProfileFeedSpec(val tab: Int, val followType: Int) {
    val key: String get() = if (tab == 4) "4_$followType" else "$tab"
}

/**
 * 1.400：用户主页信息流页（只包含 Tab 条下方的分页列表）。
 *
 * 资料卡与 Tab 条已经上移到外层静止头部：外层负责滚动收起与 Tab 选中态，
 * 这里只负责当前信息流的分页渲染与滚动监听，并通过顶部占位让首条内容从头部下方开始。
 *
 * 1.401：首屏/分页数据由父级 [ProfileFeedState] 缓存并去重发起，左右滑动预览页与松手提交后
 * 重建的正式页共用同一份状态，因此第二个页面只加载一次。
 */
@Composable
private fun ProfileFeedPage(
    p: HupuUserProfile,
    logged: Boolean,
    selectedTab: Int,
    followType: Int,
    state: ProfileFeedState,
    listLs: LazyListState,
    headerSpacerHeight: Dp,
    onLoad: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenThread: (HupuThread) -> Unit,
    onOpenUser: (String) -> Unit,
) {
    // 进入页面（或滑动预览）时触发首屏；已加载 / 加载中的页直接复用缓存
    LaunchedEffect(logged, p.euid, selectedTab, followType) {
        if (logged) {
            // 外层头部靠列表滚动量收起，进入页面时从顶部开始
            listLs.scrollToItem(0)
            onLoad()
        }
    }

    // 滚动到底翻下一页：每次触发只请一页，父级缓存会保证不会并发重复请求
    LaunchedEffect(listLs, p.euid, selectedTab, followType) {
        snapshotFlow { listLs.reachedBottom }
            .collect { atEndNow ->
                if (logged && atEndNow) onLoadMore()
            }
    }

    LazyColumn(
        state = listLs,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 顶部占位：垫出静止头部（资料卡 + Tab 条）的高度；列表滚动时与内容一起上移
        item(key = "headerSpacer") {
            Spacer(Modifier.fillMaxWidth().height(headerSpacerHeight))
        }
        if (!logged) {
            item(key = "nologin") {
                Text(
                    "登录后才能查看主页，请先在「我的」页登录虎扑账号",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        } else {
            itemsIndexed(state.items) { _, li ->
                when (li) {
                    is ListItem.Th -> ProfileThreadRow(li.t) {
                        onOpenThread(profileThreadToHupuThread(li.t))
                    }
                    is ListItem.Rp -> ProfileReplyRow(li.r) {
                        if (li.r.tid.isNotEmpty()) {
                            onOpenThread(HupuThread(tid = li.r.tid, title = li.r.threadTitle))
                        }
                    }
                    is ListItem.Fo -> ProfileFollowRow(li.f) { pu -> onOpenUser(pu) }
                }
            }
            if (state.items.isEmpty() && !state.loading && state.endReached) {
                item(key = "emptyList") {
                    val who = if (p.isSelf) "你" else "TA"
                    val emptyMsg = when (selectedTab) {
                        0 -> "${who}还没有发过帖子"
                        1 -> "${who}还没有回过帖"
                        2 -> "${who}还没有推荐过内容"
                        3 -> "${who}还没有收藏任何内容"
                        else -> if (followType == 1) "${who}还没有关注的人" else "${who}还没有粉丝"
                    }
                    Column(
                        // 1.59 空态改视口 42% 高：满屏空态使列表总高超一屏，
                        // 可把资料卡滑出屏；0.42f 叠在 header 后不超屏，滚动距离≈0
                        Modifier.fillParentMaxHeight(0.42f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "(´・ω・`)",
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            emptyMsg,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            if (state.loading) {
                item(key = "footLoading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp))
                    }
                }
            } else if (!state.endReached) {
                item(key = "footSentinel") { Spacer(Modifier.height(1.dp)) }
            }
        }
    }
}

/** 1.394：从用户主页条目构造帖子跳转对象（补上版块名，供浏览记录显示专区） */
private fun profileThreadToHupuThread(t: HupuProfileThread): HupuThread = HupuThread(
    tid = t.tid,
    title = t.title,
    lights = t.recommendNum,
    replies = t.replies,
    cover = t.cover,
    // 1.223w: 带上版块名——否则从用户主页进帖子时 addHistory 会把
    // topicName 写成空，浏览记录里就看不到专区
    topic = t.forumName.takeIf { it.isNotBlank() }
        ?.let { n -> com.java.myapplication.data.HupuTopic(name = n) },
)

/** 资料卡（1.193 方向A「沉浸式个人档案」，四段式）：
 *  ① 身份行：头像 72 + 昵称/Lv 徽章 + 信息行（IP 属地 · 加入天数 · 声望）
 *  ② 操作行：私信 / 关注（等宽平分；仅非本人主页、且按钮就绪时出现）
 *  ③ 指标行：等级积分 ｜ 下一级 + 进度条（无等级数据则整段隐藏）
 *  ④ 数据行：粉丝 / 关注 / 被点亮 / 被推荐（改为卡内嵌，不再单独成卡）
 *  无背景图（用户确认）。
 *  1.193c（真机反馈）：声望由 ③ 移入 ① 的信息行，紧跟在「加入天数」右侧。
 *
 * 版式依据（360dp 屏实测）：卡内可用 296dp，减去 72dp 头像 + 12dp 后中列仅剩 212dp。
 * 昵称(18sp 约 54dp) + Lv 徽章(约 38dp) = 约 100dp 可放下；若再把「私信+关注」
 * 两个按钮(约 120dp)塞进同一行，中列只剩 92dp —— 所以身份行与操作行必须拆开。
 */
@Composable
private fun ProfileCard(
    p: HupuUserProfile,
    showFollow: Boolean = false,
    followed: Boolean? = null,
    followBusy: Boolean = false,
    onToggleFollow: () -> Unit = {},
    onPm: (() -> Unit)? = null,
    onOpenFollowers: (() -> Unit)? = null,
    onOpenFollowing: (() -> Unit)? = null,
) {
    val dark = isAppDarkTheme()
    // 官方 Lv 徽章色（levelColor 为空/非法时回落主题色）
    val levelColor = runCatching {
        Color(android.graphics.Color.parseColor(p.levelColor))
    }.getOrDefault(MaterialTheme.colorScheme.primary)
    // 1.193: 先落到局部 val，避免在 Compose lambda 里对可空参数做智能转换
    val pmAction = onPm
    val canFollow = showFollow && followed != null

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- ① 身份行：头像 + 昵称/Lv + 信息行 ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (p.avatar.isNotEmpty()) {
                AsyncImage(
                    model = p.avatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        p.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // fill = false：昵称按内容宽度占用，不和徽章抢整行
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (p.levelDesc.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        // 1.214（真机反馈）：保留渐变 + 液体按压手感，并做成可点击
                        //（点击动作暂为占位——需要接什么菜单/页面请告知）
                        val lvHighlight = rememberLiquidHighlight()
                        Box(
                            Modifier
                                .liquidPressTransform(lvHighlight)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            lerp(levelColor, Color.White, 0.18f),
                                            lerp(levelColor, Color.Black, 0.08f),
                                        )
                                    )
                                )
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Button,
                                ) { /* 占位：等级铭牌点击动作 */ }
                                .then(lvHighlight.modifier)
                                .then(lvHighlight.gestureModifier)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                p.levelDesc,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                        }
                    }
                }
                // 信息行：IP 属地 · 加入天数 · 声望（分段拼接，任一为空则自动省略）
                // 1.193c（真机反馈）：声望从 ③ 指标行移回此处，排在「加入天数」右侧。
                // 为免声望数值变大（4 位以上）时整行被省略号截断，这里拆成两段：
                //   左段（IP 属地 / 加入天数）weight(1f, fill = false) → 空间不足时自己省略
                //   右段（声望）不参与压缩 → 永远完整可见
                val infoLine = listOfNotNull(
                    p.locationStr.takeIf { it.isNotBlank() }?.let { "IP 属地 $it" },
                    p.regTimeStr.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                // 1.2xx（真机反馈）：声望 ≤ 0 也要显示（此前只显示 >0 的，0 与负声望会整段消失）
                val repText = "声望 ${formatCount(p.reputation)}"
                if (infoLine.isNotEmpty() || repText.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (infoLine.isNotEmpty()) {
                            Text(
                                infoLine,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (repText.isNotEmpty()) {
                            Text(
                                if (infoLine.isEmpty()) repText else " · $repText",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        // ---------- ② 操作行：私信 / 关注（等宽平分） ----------
        // 1.222:「拉黑」已从操作行移到顶栏「更多」弹窗里（产品要求：三点 → 弹窗 → 纵向按钮）
        if (pmAction != null || canFollow) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (pmAction != null) {
                    LiquidButton(
                        onClick = pmAction,
                        fill = buttonFill(dark),
                        border = buttonBorder(dark),
                        modifier = Modifier.weight(1f),
                        // 1.206（真机反馈）：38 → 42dp —— 原来跟排序条同高，作为「操作按钮」显扁
                        height = 42.dp,
                        contentPadding = 12.dp,
                        // 1.193b（真机反馈）：图标与文字的间距对齐「关注」按钮 ——
                        // 关注是 arrangement 3dp + 显式 Spacer 3dp（共 6dp），此前这里是 8+6=14dp
                        arrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    ) {
                        Icon(
                            HupuIcons.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "私信",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (canFollow) {
                    FollowButton(
                        followed == true,
                        followBusy,
                        onToggleFollow,
                        Modifier.weight(1f),
                    )
                }
                // 单按钮时用等宽占位：否则「关注态未知 → 已知」的那一瞬，
                // 按钮会从满行宽突变到半行宽（可见跳变）。
                val shownActions = (if (pmAction != null) 1 else 0) + (if (canFollow) 1 else 0)
                if (shownActions < 2) Spacer(Modifier.weight(1f))
            }
        }
        // ---------- ③ 指标行：等级积分 ｜ 下一级 + 进度条 ----------
        //（1.193c：声望已上移到 ① 的信息行，和「加入天数」并排，此处不再重复）
        if (p.levelScore > 0 && p.nextLevelScore > p.levelScore) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "等级积分 ${formatCount(p.levelScore.toInt())}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "下一级 ${formatCount(p.nextLevelScore.toInt())}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val frac = (p.levelScore.toDouble() / p.nextLevelScore.toDouble()).coerceIn(0.0, 1.0)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(frac.toFloat())
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(levelColor),
                    )
                }
            }
        }
        // ---------- ④ 数据行：卡内嵌四格 ----------
        // 1.193b（真机反馈）：去掉分隔线（1 条横线 + 3 条纵线），改用留白分组
        StatsRow(p, onOpenFollowers, onOpenFollowing)
    }
}

/** 1.126 关注按钮：未关注 = 主题色实心 + 加号；已关注 = 浅灰底。即时反馈，失败由调用方回滚。
 *  1.193: 增加 modifier —— 在操作行里用 weight(1f) 与「私信」按钮等宽平分。 */
@Composable
private fun FollowButton(
    followed: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isAppDarkTheme()
    val bg = buttonFill(dark)
    // 1.224o：**关注按钮统一为玻璃底**（真机反馈：实心主题色与整体风格不搭）。
    // 未关注 → 玻璃底 + 主题色文字/图标；已关注 → 玻璃底 + 次要色（保持可读性差异）。
    val fg = if (followed) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.primary
    // 1.192e: 关注按钮 → 液态玻璃按钮
    LiquidButton(
        onClick = { if (!busy) onClick() },
        isInteractive = !busy,
        fill = bg,
        border = buttonBorder(dark),
        modifier = modifier,
        // 1.206（真机反馈）：与「私信」同步 38 → 42dp
        height = 42.dp,
        contentPadding = 16.dp,
        arrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
    ) {
        if (!followed) {
            Icon(
                HupuIcons.Plus,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            if (followed) "已关注" else "关注",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
        )
    }
}

/** 数据行（1.193）：改为资料卡内嵌 —— 不再自带背景/圆角/内边距，
 *  四格等宽，作为资料卡的「第 ④ 段」。
 *  1.193b（真机反馈）：去掉卡内分隔线（横 1 + 纵 3），改用留白分组。 */
@Composable
private fun StatsRow(
    p: HupuUserProfile,
    onOpenFollowers: (() -> Unit)? = null,
    onOpenFollowing: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatCell("粉丝", p.followers, onOpenFollowers, Modifier.weight(1f))
        StatCell("关注", p.following, onOpenFollowing, Modifier.weight(1f))
        StatCell("被点亮", p.beLightCount, null, Modifier.weight(1f))
        StatCell("被推荐", p.beRecommendCount, null, Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(
    label: String,
    value: Int,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.then(
            // 1.179: 可点（粉丝/关注）时加点击反馈；不可点保持原样（不占额外尺寸）
            if (onClick != null) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClick)
            } else {
                Modifier
            },
        ),
    ) {
        Text(
            formatCount(value),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TabChip(text: String, selected: Boolean, onClick: () -> Unit) {
    // 1.192e: 材质升级为与顶部玻璃胶囊同源；1.413：改用全站统一的玻璃 Tab 材质
    // （白提亮选中 + 压灰未选 + 液体按压形变 / 高光 + 统一描边 / 落影；无 backdrop 时自动走渐变玻璃底）
    val dark = isAppDarkTheme()
    val highlight = rememberLiquidHighlight()
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .liquidPressTransform(highlight, growDp = 4f)
            .liquidElevation(shape, dark, elevation = if (selected) 6.dp else 3.dp)
            .topBarGlassSurface(
                dark = dark,
                shape = shape,
                tint = when {
                    // 1.418：深色主题选中 20% 白提亮、未选 7% 白（不再与页底融成一片）
                    selected -> Color.White.copy(alpha = if (dark) 0.20f else 0.96f)
                    dark -> Color.White.copy(alpha = 0.07f)
                    else -> Color.Black.copy(alpha = 0.05f)
                },
                blurDp = 10f,
                lensDp = 12f,
            )
            .clip(shape)
            .border(
                0.75.dp,
                if (selected) Color.Transparent else topBarGlassBorder(dark),
                shape,
            )
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .then(highlight.modifier)
            .then(highlight.gestureModifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** \u4e3b\u9898\u5e16\u884c\uff1a\u6807\u9898 + \u7248\u5757/\u65f6\u95f4 + \u56de\u590d/\u63a8\u8350\uff08\u771f\u5b9e\u6570\uff0c\u4e0d\u5c01\u9876\uff09 */
@Composable
private fun ProfileThreadRow(t: HupuProfileThread, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                t.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (t.forumName.isNotBlank()) {
                    Text(
                        t.forumName,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    listOf(t.createdAtText, "\u56de\u590d ${formatCount(t.replies)}", "\u63a8\u8350 ${formatCount(t.recommendNum)}")
                        .filter { it.isNotBlank() }
                        .joinToString(" \u00b7 "),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (t.cover != null) {
            // 1.190: 封面加载失败时整块撤掉——否则右侧会留一块 84×60 空洞，把标题压窄换行
            var coverOk by remember(t.cover) { mutableStateOf(true) }
            if (coverOk) {
                AsyncImage(
                    // 1.190: 84×60dp 小图位走 CDN 缩略图（原图 155KB → 约 14KB）
                    model = thumbnailUrl(t.cover, 240),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { coverOk = false },
                    modifier = Modifier
                        .size(width = 84.dp, height = 60.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}

/** \u56de\u5e16\u884c\uff1a\u6240\u5728\u5e16\u6807\u9898 + \u5185\u5bb9\u7eaf\u6587\u672c + \u65f6\u95f4/\u70b9\u4eae */
@Composable
private fun ProfileReplyRow(r: HupuProfileReply, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (r.tid.isNotEmpty()) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (r.threadTitle.isNotBlank()) {
            Text(
                "\u56de\u590d\uff1a${r.threadTitle}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (r.content.isNotBlank()) {
            Text(
                r.content,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            listOf(r.formatTime, "\u70b9\u4eae ${formatCount(r.lights)}")
                .filter { it.isNotBlank() }
                .joinToString(" \u00b7 "),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** \u767b\u5f55\u6001\u4e94 Tab \u7edf\u4e00\u5217\u8868\u9879 */
// \u662f\u5426\u6eda\u52a8\u5230\u5e95\uff1a\u672b\u9879\u53ef\u89c1\u4e14\u8d34\u4f4f\u89c6\u53e3\u5e95\u90e8\uff1b\u521d\u59cb\u672a\u5e03\u5c40\u65f6\u6052\u4e3a false
private val androidx.compose.foundation.lazy.LazyListState.reachedBottom: Boolean
    get() {
        val li = layoutInfo
        val last = li.visibleItemsInfo.lastOrNull() ?: return false
        return last.index == li.totalItemsCount - 1 &&
            last.size > 0 &&
            last.offset + last.size <= li.viewportEndOffset
    }

private sealed class ListItem {
    data class Th(val t: HupuProfileThread) : ListItem()
    data class Rp(val r: HupuProfileReply) : ListItem()
    data class Fo(val f: HupuFollowUser) : ListItem()
}

/** \u5173\u6ce8\u5217\u8868\u884c\uff1a\u5934\u50cf + \u6635\u79f0 + \u7b49\u7ea7/\u7c89\u4e1d/\u52a0\u5165\u5929\u6570\uff0c\u70b9\u51fb\u8fdb\u5165\u5bf9\u65b9\u4e3b\u9875 */
@Composable
private fun ProfileFollowRow(f: HupuFollowUser, onOpenUser: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (f.puid.isNotEmpty()) Modifier.clickable { onOpenUser(f.puid) } else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AsyncImage(
            model = f.avatar.ifEmpty { null },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                f.name.ifEmpty { "\u864e\u6251\u7528\u6237" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(
                    if (f.level > 0) "Lv.${f.level}" else "",
                    "\u7c89\u4e1d ${formatCount(f.fansNum)}",
                    f.joinDaysText,
                ).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
