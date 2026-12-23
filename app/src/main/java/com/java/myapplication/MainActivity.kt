package com.java.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.HupuAccount
import com.java.myapplication.data.HupuCache
import com.java.myapplication.data.HupuMsgBadge
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.data.HupuUiSignals
import com.java.myapplication.data.HupuUpdate
import com.java.myapplication.data.HupuUpdateInfo
import com.java.myapplication.data.HupuUpdateResult
import com.java.myapplication.ui.glass.GlassBottomTabs
import com.java.myapplication.ui.glass.GlassSearchFab
import com.java.myapplication.ui.glass.GlassTab
import com.java.myapplication.ui.components.HupuIcons
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.autoHideScroll
import com.java.myapplication.ui.components.rememberAutoHideBarState
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.pages.HomePage
import com.java.myapplication.ui.pages.DisclaimerGate
import com.java.myapplication.ui.pages.OnboardingFlow
import com.java.myapplication.ui.pages.ProfilePage
import com.java.myapplication.ui.pages.ScorePage
import com.java.myapplication.ui.pages.UpdateDialog
import com.java.myapplication.ui.pages.ZonePage
import com.java.myapplication.ui.theme.LedgerTheme
import com.java.myapplication.ui.theme.isAppDarkTheme
import com.java.myapplication.ui.glass.LocalTabActive
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 1.289：底部系统导航条（小白条）必须**完全透明**。
        // enableEdgeToEdge() 默认允许系统在导航条下面铺一层「对比度遮罩」（浅色底时是一条灰白渐变），
        // 真机看起来就像导航条自带一层模糊背景。这里显式关掉遮罩、并把两条系统栏设为全透明，
        // 让内容/页面底色一直延伸到屏幕最底部。
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        // 旋转屏幕等触发 Activity 重建时：全部 Compose 状态清零（二级页消失、回到主页），
        // 但 SecondaryPage 计数是进程级单例不随重建清零——必须归零，否则 Tab 栏永久隐藏
        SecondaryPage.reset()
        // 初始化虎扑数据缓存（原始 HTML 磁盘缓存，布局调试期减少真实请求）
        HupuCache.init(cacheDir.resolve("hupu_cache"))
        // 1.292：足球数据（懂球帝）磁盘缓存——冷启动也能秒开
        com.java.myapplication.data.DqDiskCache.init(cacheDir.resolve("dq_rank"))
        // 1.344：把清单里的图标别名状态与用户选择对齐。
        // 场景：用户清除数据/换机恢复后，偏好回到默认，但组件启用状态可能还停在旧值。
        runCatching { AppIconSwitcher.syncOnStart(this) }
        // 初始化用户偏好（主页频道自定义等）
        HupuPrefs.init(this)
        // 初始化登录会话（cookie 恢复 / 写端点鉴权）
        HupuAccount.init(this)
        // 1.2xx 局域网数据同步：注入 context（广播发现需 MulticastLock）
        com.java.myapplication.data.HupuSyncNet.init(this)
        // 1.126 本地关注集合（服务端无关注状态查询，本地维护 + 后台校准）
        com.java.myapplication.data.HupuFollowStore.init(this)
        // 应用用户选择的屏幕刷新率（-1=自动则不动，窗口前台期间强制生效）
        com.java.myapplication.data.HupuRefresh.apply(this, HupuPrefs.loadRefreshMode())
        setContent {
            // 1.130: 主题模式（跟随系统/浅色/深色）——即时生效；同时同步状态栏/导航栏图标明暗
            val dark = isAppDarkTheme()
            LaunchedEffect(dark) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            LedgerTheme(darkTheme = dark) {
                // 1.154: 首次启动必须同意「免责声明」才能使用。不同意（点「不同意」按钮、
                // 点弹窗以外任意区域、按系统返回键）→ 退出应用；下次启动仍会拦截。
                // 1.283: 同意之后，若引导还没做过 → 进入首次使用引导（外观 / 阅读字号）。
                // 老用户的完成标记已在 HupuPrefs.init 里同步迁移好，不会看到引导。
                when {
                    !HupuPrefs.disclaimerAccepted -> DisclaimerGate(
                        onAgree = { HupuPrefs.acceptDisclaimer() },
                        onExit = {
                            finishAffinity()
                            android.os.Process.killProcess(android.os.Process.myPid())
                        },
                    )
                    !HupuPrefs.onboardingDone -> OnboardingFlow(
                        onFinish = { HupuPrefs.completeOnboarding() },
                    )
                    else -> PocketLedgerApp()
                }
            }
        }
    }

    /**
     * 1.224n：崩溃取证的「正常结束」信号 —— App 退到后台即清掉运行标记，
     * 之后被系统回收就不再算异常终止；只有**前台崩溃/被强杀**才会把标记留到下次启动。
     */
    override fun onStop() {
        com.java.myapplication.data.HupuCrashLog.onAppBackground()
        super.onStop()
    }

    /**
     * 1.169: 页面销毁时取消在途的角标拉取（原 HupuMsgBadge 用 GlobalScope，
     * 不受生命周期约束；现在有明确的作用域 + 取消钩子）。
     */
    override fun onDestroy() {
        com.java.myapplication.data.HupuMsgBadge.cancelAll()
        super.onDestroy()
    }
}

/**
 * 1.183: 悬浮 Tab 栏「栏底到屏幕底」的留白，按底部是否有「可见且可点的系统 UI」分档：
 * - 三键导航：底部是一排可见、可点的导航按钮，必须让开 → 导航条之上再留一点间距；
 * - 手势导航：底部只有一条极细手势条（导航条只是系统"预留的拦截区域"，部分 ROM 甚至
 *   虚报到 ≈47dp，真机实测 safe=47.06 / gesture=47.06 / nav=22.18）→ 贴到极细手势条之上即可。
 *
 * 判据用「导航条高度」而不是「systemGestures 是否存在」：**三键模式下系统同样会暴露边缘
 * 返回手势区**，用 systemGestures 会把三键误判成手势，导致 Tab 栏压低后压在导航按钮上
 * （真机踩坑）。三键的导航条通常 48dp，手势的只有 16~24dp，用高度阈值区分才可靠。
 */
internal val TAB_GAP_GESTURE = 20.dp
internal val TAB_GAP_BUTTON_EXTRA = 12.dp
internal val TAB_BUTTON_NAV_MIN = 30.dp

@Composable
fun PocketLedgerApp() {
    val backgroundColor = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }
    // 1.182: 默认启动页（设置页可选；冷启动读取）
    var selectedTab by remember { mutableIntStateOf(HupuPrefs.loadStartTab()) }
    // 1.341：全局搜索层。底栏搜索入口用它 —— 盖在所有 Tab 之上，
    // 打开/关闭都**不触碰 selectedTab**，因此从哪个 Tab 点开、返回后就还在哪个 Tab。
    var globalSearchOpen by remember { mutableStateOf(false) }
    // 1.224o：正文里的评分链接现在是「在帖子页内盖一层原生评分页」（ScorePage 内嵌模式），
    // 不再切 Tab —— 所以这里原先的「切到评分 Tab / 自动切回」两段逻辑已移除。
    // （返回只回帖子、二级页计数天然正确）
    // 1.181: 每次冷启动静默检查更新（10min 去重；有新版才弹窗，其余完全静默）
    val autoUpdateCtx = LocalContext.current
    var autoUpdateInfo by remember { mutableStateOf<HupuUpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (!HupuPrefs.shouldAutoCheckUpdate(now)) return@LaunchedEffect
        // 先记时间：短窗口内不重复请求（避免网络异常时反复打扰）
        HupuPrefs.markUpdateChecked(now)
        when (val r = HupuUpdate.check(BuildConfig.VERSION_CODE)) {
            // 1.181: 被「忽略此版本」的不再打扰；出现更高版本 / 强制更新时才弹
            is HupuUpdateResult.Available ->
                if (r.info.forceUpdate || r.info.versionCode > HupuPrefs.ignoredUpdateVersion()) {
                    autoUpdateInfo = r.info
                }
            else -> Unit
        }
    }
    // 1.132: 切入评分页信号——页面常驻组合，评分页冷启动首屏加载失败后不会自己重试；
    // 切入时通知评分页做一次补偿重试，避免看到残留的「加载失败」
    // 1.341：订阅全局搜索请求信号（顶栏之外的入口统一走这里）
    LaunchedEffect(HupuUiSignals.searchRequested) {
        if (HupuUiSignals.searchRequested == 0) return@LaunchedEffect
        globalSearchOpen = true
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 2) HupuUiSignals.enterScore()
        // 1.223k: 「我的」页是**常驻组合**（四页常驻 + 盖入式平移），ProfilePage 里的
        // LaunchedEffect(Unit) 只在冷启动触发一次——切过去并不会重查角标。
        // 这里在切到「我的」Tab 时主动刷新一次：三类通知 + 私信在同一个 refresh 里重查，
        // 两者的检测策略保持一致（用户反馈：私信切过去不提示、只有进消息页才提示）。
        if (selectedTab == 3) HupuMsgBadge.refresh()
    }
    // 1.78: IME 底部 insets(组合期读取, 键盘弹出/收起自动重组; 回复框打开时把
    // Tab 栏出屏位移量补上键盘高度, 保证彻底推出屏不卡在键盘上缘)
    val insetsDensity = androidx.compose.ui.platform.LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(insetsDensity)
    // 1.183: 底部留白不再用 safeContent（= max(导航条, 手势区, 可点区, 刘海, IME)）——
    // 手势区在部分 ROM 上虚高到 ≈47dp，会把悬浮栏顶得过高。改为按导航模式分档（见上方常量）。
    val reservedBottomPx = maxOf(
        WindowInsets.navigationBars.getBottom(insetsDensity),
        WindowInsets.displayCutout.getBottom(insetsDensity),
    )
    // 栏底到屏幕底的实际留白（下面 padding 用它，隐藏位移也用它，两者同源）
    val bottomPadPx = if (reservedBottomPx >= with(insetsDensity) { TAB_BUTTON_NAV_MIN.roundToPx() }) {
        // 三键导航：导航条高（通常 48dp）→ 让开可见的导航按钮，再留一点间距
        (reservedBottomPx + with(insetsDensity) { TAB_GAP_BUTTON_EXTRA.roundToPx() }).toFloat()
    } else {
        // 手势导航：导航条只是极细手势条 → 贴底（+ 底部刘海兜底）
        maxOf(with(insetsDensity) { TAB_GAP_GESTURE.roundToPx() }, reservedBottomPx).toFloat()
    }

    // 1.190: 「滚动时自动隐藏底栏」——挂在根节点即可覆盖 4 大主页里所有可滚动列表
    // （NestedScroll 会把子树滚动事件上传到最近连接器，无需逐个页面改造）
    val autoHideBar = rememberAutoHideBarState()
    // 进入二级页（详情 / 搜索 / 用户主页…）时清掉隐藏态，返回主页时 Tab 栏常驻，
    // 不让二级页的滚动状态影响主页底栏
    LaunchedEffect(SecondaryPage.count) {
        if (SecondaryPage.count > 0) autoHideBar.show()
    }

    Box(Modifier.fillMaxSize().autoHideScroll(autoHideBar)) {
        // 内容层：四页常驻组合（状态保留、切 Tab 不重建），盖入式转场
        Surface(
            Modifier.fillMaxSize().layerBackdrop(backdrop),
            color = MaterialTheme.colorScheme.background
        ) {
            val pages = listOf<@Composable () -> Unit>(
                { HomePage() },
                { ZonePage() },
                { ScorePage() },
                { ProfilePage() },
            )
            pages.forEachIndexed { index, page ->
                // 与原 AnimatedContent 同款转场：±1/6 屏宽视差滑动 + 淡入淡出（方向随 Tab 索引自动）
                // 页面常驻不销毁，动画只是 graphicsLayer 平移/透明度变化，零重组零重载
                val targetOffset = when {
                    index == selectedTab -> 0f
                    index > selectedTab -> 0.167f
                    else -> -0.167f
                }
                val targetAlpha = if (index == selectedTab) 1f else 0f
                val offset by animateFloatAsState(
                    targetValue = targetOffset,
                    animationSpec = tween(280),
                    label = "pageX$index",
                )
                val alpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = tween(280),
                    label = "pageA$index",
                )
                val pageAnimated = offset != 0f || alpha != 1f
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (index == selectedTab) 1f else 0f)
                        // 1.224n：**只在动画期间才加图层** —— 动画落定（位移 0 + alpha 1）时返回无层。
                        // 原因：给承载 SurfaceView（视频）的层级长期挂 `graphicsLayer`，会把它推进框架的
                        // 「surface 位置/缩放/alpha 事务」路径（真机崩溃报告里出现过
                        // `SurfaceControl$Transaction.setPosition` → `libgui.so`）；空闲时留一层也白费 GPU。
                        .then(
                            if (pageAnimated) {
                                Modifier.graphicsLayer {
                                    translationX = offset * size.width
                                    this.alpha = alpha
                                }
                            } else {
                                Modifier
                            },
                        )
                        // 穿透守卫：alpha=0 的后台页不可再被命中（否则点击落穿到
                        // 隐形页的卡片上，触发 SecondaryPage.enter 后无路可退）
                        .tapGuard()
                ) {
                    // 1.198：告诉页面「你是不是当前 Tab」——只有当前 Tab 才真正开顶栏渐进模糊，
                    // 避免四个常驻主页同时养四层全屏离屏层（切 Tab / 开关时都更跟手）
                    CompositionLocalProvider(
                        LocalTabActive provides (index == selectedTab)
                    ) {
                        page()
                    }
                }
            }
        }

        // 玻璃 Tab 栏层（整体抬高 12dp，避免贴底过近）：二级页打开时弹性滑出隐藏，返回时 Q 弹回归
        val tabHidden = SecondaryPage.count > 0 || autoHideBar.hidden
        val tabProgress by animateFloatAsState(
            targetValue = if (tabHidden) 1f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "tabBarSpring",
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                // 只用上/水平安全区做避让；底部改为下面的精确留白（避免手势区虚高把栏顶上去）
                .windowInsetsPadding(
                    WindowInsets.safeContent.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(bottom = with(insetsDensity) { bottomPadPx.toDp() })
                .graphicsLayer {
                    // 位移 = 栏高 + 实际底部留白 + 键盘高 + 30dp：任何机型都能彻底送出屏幕
                    translationY = (size.height + bottomPadPx + imeBottomPx + 30.dp.toPx()) * tabProgress
                }
        ) {
            // 1.337：搜索按钮位置（0=顶栏 / 1=底栏左侧 / 2=底栏右侧）。
            // 订阅 searchPositionVersion：设置页改动后即时重排，不用重启。
            val searchPos = remember(HupuPrefs.searchPositionVersion) {
                HupuPrefs.loadSearchPosition()
            }
            // 1.338：底栏搜索 → **先切回首页 Tab，再打开搜索页**。
            //
            // 修的问题：搜索页挂在 HomePage 内部，而底栏按钮在所有 Tab 下都可见。
            // 之前在别的 Tab（如「我的」）点它，搜索页确实在首页里打开了、同时
            // SecondaryPage.enter() 也确实让底栏隐藏 —— 但用户看到的是
            // 「底栏消失、搜索页没出现」（搜索页在非当前 Tab 的图层上）。
            // 先 selectedTab = 0 再发信号，切页与开搜索在同一次点击里完成。
            // 1.341：底栏搜索 —— **不切换 Tab**，直接打开全局搜索层。
            //
            // 走到这一步的历史：
            //  ① 最初把搜索页放在 HomePage 内部 → 从别的 Tab 点开时，搜索页确实打开了、
            //     底栏也确实隐藏了，但用户看到的只是「底栏消失」（搜索页在首页图层上）。
            //  ② 于是点击时强制 selectedTab = 0 → 修了 ①，但返回后被丢在首页（用户抗议）。
            //  ③ 再改成「记来处、关闭时还原」→ 用户仍看到「先跳首页、退出又跳回去」，
            //     因为**跳转动作本身是可见的**，这是一条弯路。
            //  ④ 现在的正解：把搜索页提到**全局层**（见下方 GlobalSearchOverlay），
            //     它在所有 Tab 之上，打开/关闭都只影响自己 —— 完全不需要碰 selectedTab。
            fun openSearchFromBottomBar() {
                globalSearchOpen = true
            }

            // 底栏模式下搜索是**独立控件**（不并进胶囊），所以用 Row 把
            // [搜索圆钮] + [Tab 胶囊] 并排摆放；顶栏模式 Row 只有胶囊一个孩子，等价于原布局。
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            if (searchPos == 1) {
                GlassSearchFab(
                    backdrop = backdrop,
                    onClick = { openSearchFromBottomBar() },
                )
            }
            GlassBottomTabs(
                selectedTabIndex = { selectedTab },
                onTabSelected = { selectedTab = it },
                onTabReselected = { index ->
                    // 轻点已选中 Tab → 刷新信号（首页/评分；专区/我的无列表流不参与）
                    when (index) {
                        0 -> HupuUiSignals.tapHome()
                        2 -> HupuUiSignals.tapScore()
                    }
                },
                backdrop = backdrop,
                tabsCount = 4,
                // 1.224o：把隐藏进度透给栏内诊断浮层（仅诊断包可见）
                debugTabProgress = tabProgress,
                // Row 内让胶囊吃掉剩余宽度
                modifier = Modifier.weight(1f)
            ) {
                // 1.386：底部导航图标换成 HarmonyOS Symbol（未选中线性版 / 选中填充版）
                val tabs = listOf(
                    Triple("首页", HupuIcons.HmHome to HupuIcons.HmHomeFill, "首页"),
                    Triple("专区", HupuIcons.HmGrid to HupuIcons.HmGridFill, "专区"),
                    Triple("评分", HupuIcons.HmStar to HupuIcons.HmStarFill, "评分"),
                    Triple("我的", HupuIcons.HmPerson to HupuIcons.HmPersonFill, "我的")
                )
                tabs.forEachIndexed { index, (label, iconPair, desc) ->
                    val icon = if (selectedTab == index) iconPair.second else iconPair.first
                    GlassTab(onClick = { selectedTab = index }) {
                        // 1.131: 图标下移 2dp / 文字上移 2dp（真机验收微调）；
                        // 文字显式取 onSurface——Tab 栏不在 Surface 内，默认 LocalContentColor
                        // 会落回 Color.Black，深色模式下未选中文字仍是黑色
                        Icon(
                            icon,
                            contentDescription = desc,
                            modifier = Modifier.size(22.dp).offset(y = 2.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.offset(y = (-2).dp),
                        )
                    }
                }
            }
            if (searchPos == 2) {
                GlassSearchFab(
                    backdrop = backdrop,
                    onClick = { openSearchFromBottomBar() },
                )
            }
            }
        }
        // 发现新版本弹窗（与关于页共用；1.191 起为 Liquid Glass 毛玻璃 + Q 弹出入场）。
        // 必须画在内容层 Surface 之后（根 backdrop 记录的就是 Surface 像素）。
        autoUpdateInfo?.let { info ->
            UpdateDialog(
                backdrop = backdrop,
                info = info,
                onDismiss = {
                    // 1.181: 「忽略此版本」→ 记住版本号，自动弹窗不再打扰
                    HupuPrefs.ignoreUpdateVersion(info.versionCode)
                    autoUpdateInfo = null
                },
                onDownload = {
                    runCatching {
                        autoUpdateCtx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl.ifEmpty { info.releaseUrl }))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    autoUpdateInfo = null
                },
            )
        }
        // 1.341：全局搜索层。放在 Tab 栏之后（能盖住底栏）+ Toast 之前（提示仍最上层）。
        // 搜索页自身会 SecondaryPage.enter() → 底栏按既有的弹性动画滑出，符合"进入二级页"的语义。
        if (globalSearchOpen) {
            val repoForSearch = remember { com.java.myapplication.data.HupuRepository() }
            // 1.343：搜索层与详情页**同时挂载**，详情只是叠在搜索之上。
            //
            // 修「点结果会一瞬间返回最外层页面，再打开详情；退出时也是一瞬间返回最外层」：
            // 根因是上一版用 if/else 二选一（搜索页 or 详情页）——
            //   · 点结果 → 搜索页被卸载（那 280ms 退场动画就是"闪回最外层"）
            //   · 返回   → 详情页被卸载、搜索页重新挂载（又"闪一下"）
            // 现在搜索页**常驻**，详情用共享的 RenderThreadDetailOverlay 叠上去，
            // 与首页里点帖子完全同款（盖入/滑出），并且用的是同一份完整实现。
            val searchHost = com.java.myapplication.ui.pages.rememberThreadDetailHost(repoForSearch)
            com.java.myapplication.ui.pages.SearchPage(
                onOpenThread = { s ->
                    searchHost.open(
                        com.java.myapplication.data.HupuThread(
                            tid = s.tid,
                            title = s.title,
                            cover = s.picture,
                            replies = s.replies,
                            lights = s.lights,
                            topic = s.forumName.takeIf { it.isNotBlank() }
                                ?.let { n -> com.java.myapplication.data.HupuTopic(name = n) },
                        )
                    )
                },
                onClose = { globalSearchOpen = false },
            )
            // 1.366：搜索页自身是 zIndex(2f)，详情 overlay 内部也是 2f —— 同值时靠绘制顺序
            // 侥幸正确。这里再包一层显式提到 3f，保证"搜索 → 帖子详情"永远在搜索页之上。
            Box(Modifier.fillMaxSize().zIndex(3f)) {
                com.java.myapplication.ui.pages.RenderThreadDetailOverlay(state = searchHost)
            }
        }
        // 1.223: 全局统一提示（位置 / 时长 / Q 弹出入场统一）——根 Box 最后一个子节点，盖过所有页面
        com.java.myapplication.ui.components.HuzaiToastHost()
    }
}