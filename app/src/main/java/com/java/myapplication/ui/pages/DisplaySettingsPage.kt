package com.java.myapplication.ui.pages

import com.java.myapplication.ui.glass.buttonFill
import com.java.myapplication.ui.glass.liquidElevation
import com.java.myapplication.ui.glass.liquidPressTransform
import com.java.myapplication.ui.glass.rememberLiquidHighlight
import androidx.compose.ui.draw.shadow
import com.java.myapplication.ui.components.chipGlassFill
import com.java.myapplication.ui.components.chipGlassBorder
import com.java.myapplication.ui.components.rememberInstantPressScale
import com.java.myapplication.ui.components.pressScale
import com.java.myapplication.ui.theme.isAppDarkTheme
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.java.myapplication.AppIconSwitcher
import com.java.myapplication.ui.components.HuzaiToast
import com.java.myapplication.R
import com.java.myapplication.ui.components.SortBar
import com.java.myapplication.data.SortTab
import android.app.Activity
import android.view.Display
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.java.myapplication.data.HupuPrefs
import com.java.myapplication.data.HupuRefresh
import com.java.myapplication.ui.components.Chip
import com.java.myapplication.ui.components.CenteredTopBar
import com.java.myapplication.ui.components.HelpDialog
import com.java.myapplication.ui.components.HelpIconButton
import com.java.myapplication.ui.components.HelpSection
import com.java.myapplication.ui.glass.FrostedHeaderLayout
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.java.myapplication.ui.glass.GlassSwitch
import com.java.myapplication.ui.components.LiquidBackButton
import com.java.myapplication.ui.components.SecondaryPage
import com.java.myapplication.ui.components.tabSwipeSwitch
import com.java.myapplication.ui.components.TabSlideContent
import com.java.myapplication.ui.components.rememberTabSwipeState
import com.java.myapplication.ui.components.tapGuard
import com.java.myapplication.ui.glass.LiquidSlider
import com.java.myapplication.ui.theme.ACCENT_DYNAMIC
import com.java.myapplication.ui.theme.AccentPalettes
import com.java.myapplication.ui.theme.accentPaletteOf
import com.java.myapplication.ui.theme.isDynamicColorAvailable
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import kotlin.coroutines.cancellation.CancellationException

/**
 * 「显示与阅读」合并页（盖入式二级页）。
 *
 * 把原先三个语义相近、内容都较短的独立二级页合并为「我的」里的单一入口：
 *   ① 界面设置（深浅模式 / 色彩主题 / 底栏）
 *   ② 阅读字号（实时预览 + 液态滑条）
 *   ③ 屏幕刷新率（设备真实档位）
 * 三段各自保留原有交互与持久化，互不影响；共用同一个滚动容器与顶栏。
 */
@Composable
fun DisplaySettingsPage(onClose: () -> Unit) {
    val progress = remember { Animatable(0f) }
    // 计数 flag 门控：多页叠加 / 重挂载时不会多减，离开组合时兜底回收
    var pageEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        pageEntered = true
        SecondaryPage.enter()
        progress.animateTo(1f, tween(280))
    }
    DisposableEffect(Unit) {
        onDispose { if (pageEntered) { pageEntered = false; SecondaryPage.exit() } }
    }
    var closing by remember { mutableStateOf(false) }
    var helpOpen by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (closing) {
            if (pageEntered) { pageEntered = false; SecondaryPage.exit() }
            progress.animateTo(0f, tween(280))
            onClose()
        }
    }
    PredictiveBackHandler { events ->
        if (helpOpen && !closing) {
            events.collect { }
            helpOpen = false
            return@PredictiveBackHandler
        }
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
    // ---------- 二级 Tab：0 = 外观，1 = 阅读字号，2 = 屏幕刷新率 ----------
    var tab by remember { mutableIntStateOf(0) }
    val displayTabSwipeState = rememberTabSwipeState()
    // 1.388：帮助弹窗采样层（记录本页内容像素；弹窗为其后续兄弟节点）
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
        // 1.198 header
        FrostedHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            header = {

            CenteredTopBar(
                title = "显示与阅读",
                onBack = { closing = true },
                actions = { HelpIconButton { helpOpen = true } },
            )
            // 二级 Tab 条（复用三大页顶部横滑条同款玻璃胶囊 Chip）
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(text = "外观", selected = tab == 0, glass = true, onClick = { tab = 0 })
                Chip(text = "阅读字号", selected = tab == 1, glass = true, onClick = { tab = 1 })
                Chip(text = "屏幕刷新率", selected = tab == 2, glass = true, onClick = { tab = 2 })
                // 1.224n：「音视频」tab 已移除（里面的「视频兼容模式」随播放崩溃修复一并撤销）
            }
            },
        ) { topInset ->
        Column(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            // 内容区：左右滑动切换 Tab（与三大页同款 tabSwipeSwitch）
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .tabSwipeSwitch(
                        onPrevious = { if (tab > 0) tab-- },
                        onNext = { if (tab < 2) tab++ },
                        state = displayTabSwipeState,
                    ),
            ) {
                TabSlideContent(
                    targetState = tab,
                    tabIndex = { it },
                    swipeState = displayTabSwipeState,
                    pageStates = listOf(0, 1, 2),
                ) { tabValue ->
                when (tabValue) {
                    // ① 外观（原「界面设置」）
                    0 -> Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 1.198：浮空顶栏时首块内容从栏下开始
                        Spacer(Modifier.height(topInset))
                        AppearanceSection()
                        Spacer(Modifier.height(24.dp))
                    }
                    // ② 阅读字号（原「阅读字号」）
                    1 -> Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 1.198：同上
                        Spacer(Modifier.height(topInset))
                        TextSizeSection()
                        Spacer(Modifier.height(24.dp))
                    }
                    // ③ 屏幕刷新率（原「屏幕刷新率」）
                    else -> Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 1.198：同上
                        Spacer(Modifier.height(topInset))
                        RefreshRateSection()
                        Spacer(Modifier.height(24.dp))
                    }
                }
                }
            }
        }
        }
        if (helpOpen) {
            HelpDialog(
                backdrop = backdrop,
                title = "说明",
                sections = when (tab) {
                    0 -> listOf(
                        HelpSection(
                            heading = "顶栏渐进模糊",
                            body = "开启后顶栏浮在内容之上，条目滚到栏下会逐渐模糊淡出；手机性能较弱时建议关闭。",
                        ),
                        HelpSection(
                            heading = "搜索按钮位置",
                            body = "选择「底栏左侧」或「底栏右侧」后，搜索会作为独立圆钮放在底部 Tab 胶囊的左侧或右侧；选择「顶栏」则显示在首页顶栏。",
                        ),
                        HelpSection(
                            heading = "滚动时自动隐藏底栏",
                            body = "向上滚动（往下看）时收起底栏，向下滚动时重新出现。",
                        ),
                    )
                    1 -> listOf(
                        HelpSection(
                            heading = "阅读字号",
                            body = "拖动下方滑块实时预览，松手后自动保存，仅应用于帖子详情页。",
                        ),
                    )
                    else -> listOf(
                        HelpSection(
                            heading = "屏幕刷新率",
                            body = "档位来自设备真实支持的显示模式，选择后即时生效。「自动」跟随系统调度（LTPO 动态刷新率），更省电。",
                        ),
                    )
                },
                onDismiss = { helpOpen = false },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// ① 外观：深浅模式 / 色彩主题 / 底栏（原 ThemeSettingsPage 内容）
// ---------------------------------------------------------------------------

@Composable
private fun AppearanceSection() {
    var mode by remember { mutableStateOf(HupuPrefs.loadThemeMode()) }
    var accentId by remember { mutableStateOf(HupuPrefs.loadColorTheme()) }
    val options = listOf(
        Triple(HupuPrefs.THEME_SYSTEM, "跟随系统", "跟随手机系统的深色 / 浅色设置"),
        Triple(HupuPrefs.THEME_LIGHT, "浅色", "始终使用浅色主题"),
        Triple(HupuPrefs.THEME_DARK, "深色", "始终使用深色主题"),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupLabel("深浅模式")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            options.forEachIndexed { i, (m, title, desc) ->
                ThemeOptionRow(
                    title = title,
                    subtitle = desc,
                    selected = mode == m,
                    onClick = {
                        mode = m
                        HupuPrefs.saveThemeMode(m)
                    },
                )
                if (i != options.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        GroupLabel("色彩主题")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (isDynamicColorAvailable()) {
                        AccentDot(
                            label = "动态",
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF4285F4), Color(0xFF34A853),
                                    Color(0xFFFBBC05), Color(0xFFEA4335),
                                    Color(0xFF4285F4),
                                )
                            ),
                            selected = accentId == ACCENT_DYNAMIC,
                            checkTint = Color.White,
                            onClick = {
                                accentId = ACCENT_DYNAMIC
                                HupuPrefs.saveColorTheme(ACCENT_DYNAMIC)
                            },
                        )
                    }
                    AccentPalettes.forEach { p ->
                        AccentDot(
                            label = p.label,
                            color = p.swatch,
                            selected = accentId == p.id,
                            checkTint = if (p.swatch.luminance() > 0.6f) Color(0xFF1A1A1A) else Color.White,
                            onClick = {
                                accentId = p.id
                                HupuPrefs.saveColorTheme(p.id)
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    if (accentId == ACCENT_DYNAMIC) {
                        "动态取色 · 跟随壁纸自动配色（Android 12+）"
                    } else {
                        "当前色彩：" + accentPaletteOf(accentId).label
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupLabel("顶栏")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            // 1.198：顶栏渐进模糊（**默认关**）—— 开启后顶栏浮在内容之上并做 progressive blur；
            // 关闭 = 原有形态（顶栏在页面流里），低端机保持零额外开销
            var progressiveHeader by remember { mutableStateOf(HupuPrefs.loadProgressiveHeader()) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        progressiveHeader = !progressiveHeader
                        HupuPrefs.saveProgressiveHeader(progressiveHeader)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "顶栏渐进模糊",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(12.dp))
                GlassSwitch(
                    checked = progressiveHeader,
                    onCheckedChange = {
                        progressiveHeader = it
                        HupuPrefs.saveProgressiveHeader(it)
                    },
                )
            }
            // 1.336：搜索按钮位置（顶栏 / 底栏左侧 / 底栏右侧）。
            // 选到「底栏」时，搜索会以第 5 个 Tab 的形态并入底部玻璃胶囊（与其它 Tab 同外观）。
            var searchPos by remember { mutableStateOf(HupuPrefs.loadSearchPosition()) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    "搜索按钮位置",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                // 1.338：改用**二级 tab 控件**（与首页/专区的排序条同款 iOS 分段胶囊），
                // 与全站二级 tab 视觉统一。hPad/bottomPad 传 0 —— 外层卡片已有 16dp 内边距。
                val posTabs = remember {
                    listOf(
                        SortTab(id = 0, title = "顶栏", url = "0"),
                        SortTab(id = 1, title = "底栏左侧", url = "1"),
                        SortTab(id = 2, title = "底栏右侧", url = "2"),
                    )
                }
                SortBar(
                    sorts = posTabs,
                    selected = searchPos.toString(),
                    hPad = 0.dp,
                    bottomPad = 0.dp,
                    onSelect = { url ->
                        val v = url.toIntOrNull() ?: 0
                        searchPos = v
                        HupuPrefs.saveSearchPosition(v)
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupLabel("底栏")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            var autoHideBar by remember { mutableStateOf(HupuPrefs.loadAutoHideBar()) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        autoHideBar = !autoHideBar
                        HupuPrefs.saveAutoHideBar(autoHideBar)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "滚动时自动隐藏底栏",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(12.dp))
                GlassSwitch(
                    checked = autoHideBar,
                    onCheckedChange = {
                        autoHideBar = it
                        HupuPrefs.saveAutoHideBar(it)
                    },
                )
            }
        }
        GroupLabel("应用图标")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            // 1.344：图标切换。左侧探头为默认，经典图标保留可选。
            // 文案必须写清"桌面可能需要手动删掉旧图标"—— 这是 activity-alias 方案的固有限制。
            val ctx = LocalContext.current
            var appIcon by remember(HupuPrefs.appIconVersion) { mutableStateOf(HupuPrefs.loadAppIcon()) }
            // 1.346：按真机要求**只保留图标本身** —— 去掉分组内标题、说明文字与图标下的文字。
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1.349：切换后必须**退出应用**，否则桌面/最近任务不会重读图标
                    // （真机反馈：只切换组件状态时仅软件内生效）。
                    // 退出前给一句提示，避免用户以为闪退。
                    fun switchTo(icon: Int) {
                        if (appIcon == icon) return
                        // 1.350：先应用 alias 再落偏好 —— **应用成功才保存**，
                        // 否则会出现"偏好已改、桌面没变"的不一致。
                        when (val r = AppIconSwitcher.apply(ctx, icon)) {
                            is AppIconSwitcher.Result.Ok -> {
                                appIcon = icon
                                HupuPrefs.saveAppIcon(icon)
                                HuzaiToast.show("图标已切换，应用将重新启动以刷新桌面图标")
                                AppIconSwitcher.restartApp(ctx)
                            }
                            is AppIconSwitcher.Result.NoSuchComponent -> {
                                // 走到这里说明清单里的别名没生效（多半是包名/别名不匹配）
                                HuzaiToast.show("切换失败：找不到启动器组件 " + r.name)
                            }
                            is AppIconSwitcher.Result.Failed -> {
                                HuzaiToast.show("切换失败：" + r.message)
                            }
                        }
                    }
                    IconOption(
                        drawableRes = R.mipmap.ic_launcher_peek,
                        label = "左侧探头",
                        selected = appIcon == 0,
                        modifier = Modifier.weight(1f),
                    ) { switchTo(0) }
                    IconOption(
                        drawableRes = R.mipmap.ic_launcher,
                        label = "经典",
                        selected = appIcon == 1,
                        modifier = Modifier.weight(1f),
                    ) { switchTo(1) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ② 阅读字号（原 TextSizeSettingsPage 内容）
// ---------------------------------------------------------------------------

@Composable
private fun TextSizeSection() {
    var scale by remember { mutableFloatStateOf(HupuPrefs.loadFontScale()) }
    // 滑条拇指的玻璃采样源：位于 surface 卡片上，用卡片底色做「画布背景层」即可
    val sliderSurface = MaterialTheme.colorScheme.surface
    val sliderBackdrop = rememberCanvasBackdrop { drawRect(sliderSurface) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 实时预览卡：按当前缩放渲染样例
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "示例：这是帖子标题",
                fontSize = (17 * scale).sp,
                lineHeight = (24 * scale).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size((36 * scale).dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "猪",
                        fontSize = (13 * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "猪猪侠 GGBond",
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "10分钟前",
                    fontSize = (12 * scale).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "这是正文示例文字。",
                fontSize = (15 * scale).sp,
                lineHeight = (24 * scale).sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("12楼", fontSize = (11 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(
                    "亮 56",
                    fontSize = (12 * scale).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // 滑条卡
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "小",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    (scale * 100).toInt().toString() + "%",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "大",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LiquidSlider(
                value = { scale },
                onValueChange = { scale = it },
                valueRange = HupuPrefs.FONT_SCALE_MIN..HupuPrefs.FONT_SCALE_MAX,
                backdrop = sliderBackdrop,
                onValueChangeFinished = { HupuPrefs.saveFontScale(scale) },
                modifier = Modifier.padding(vertical = 10.dp),
            )
            Row {
                Spacer(Modifier.weight(1f))
                Text(
                    "恢复默认",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            scale = 1.0f
                            HupuPrefs.saveFontScale(1.0f)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ③ 屏幕刷新率（原 RefreshRateSettingsPage 内容）
// ---------------------------------------------------------------------------

@Composable
private fun RefreshRateSection() {
    val context = LocalContext.current
    val display: Display = context.display
    val modes = remember {
        HupuRefresh.buildModes(
            display.supportedModes.map {
                HupuRefresh.ModeInfo(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate)
            },
        )
    }
    val systemModeId = remember { display.mode.modeId }
    var selected by remember { mutableIntStateOf(HupuPrefs.loadRefreshMode()) }

    fun choose(id: Int) {
        selected = id
        HupuPrefs.saveRefreshMode(id)
        (context as? Activity)?.let { HupuRefresh.apply(it, id) }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            RateRow(
                title = "自动",
                subtitle = "跟随系统调度",
                selected = selected <= 0,
                onClick = { choose(-1) },
            )
            modes.forEach { m ->
                RateRow(
                    title = "${Math.round(m.refresh)} Hz",
                    subtitle = "${m.width} × ${m.height}" + if (m.modeId == systemModeId) " · 系统" else "",
                    selected = selected == m.modeId,
                    onClick = { choose(m.modeId) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 复用小组件（原 ThemeSettingsPage / RefreshRateSettingsPage 私有件，随合并搬入）
// ---------------------------------------------------------------------------

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = "已选中",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * 1.353：图标选项 —— **去掉容器**（真机要求）。
 *
 * 之前尝试过玻璃底 / 描边 / 按钮底，都会在设置页的白色卡片上留下"脏色块"观感。
 * 现在改为最朴素、也不会有任何色块的形态：
 *
 *    [ 图标 88dp ]      [ 图标 88dp ]     ← 只有图标本身，无底、无描边、无阴影
 *        ○ 单选            ● 单选         ← 选中状态由下方单选钮表达
 *
 * 点击区域是「图标 + 单选钮」整列，符合设置项的一般手感。
 */
@Composable
private fun IconOption(
    @DrawableRes drawableRes: Int,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val ctx = LocalContext.current
    val bmp = remember(drawableRes) {
        runCatching {
            ContextCompat.getDrawable(ctx, drawableRes)
                ?.toBitmap(width = 240, height = 240)
                ?.asImageBitmap()
        }.getOrNull()
    }
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = null, indication = null) { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = label,
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(accent.copy(alpha = 0.20f)),
            )
        }
        Spacer(Modifier.height(10.dp))
        // 单选钮：iOS 风格 —— 实心主题色圆环 + 白点
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(accent)
                    else Modifier.border(
                        1.6.dp,
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        CircleShape,
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                )
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
    )
}

/**
 * 色彩主题色块（圆形）。[brush] 用于「动态取色」的彩虹渐变；固定主题传 [color]。
 * 选中态：中性描边加粗 + 对勾（勾的颜色按底色调明暗，保证可见）。
 */
@Composable
private fun AccentDot(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    color: Color? = null,
    brush: Brush? = null,
    checkTint: Color = Color.White,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    if (brush != null) Modifier.background(brush)
                    else Modifier.background(color ?: Color.Gray)
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                    shape = CircleShape,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "已选中",
                    tint = checkTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RateRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(MaterialTheme.colorScheme.primary)
                    else Modifier
                        .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape),
                ),
        )
    }
}
