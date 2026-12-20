package com.java.myapplication.ui.player

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.java.myapplication.ui.glass.LiquidGlassDialog
import com.kyant.backdrop.Backdrop
import kotlin.math.roundToInt

/**
 * 1.376：帖子详情页的「页面标识」（由 `ThreadDetailPage` 在根层提供）。
 * 浮窗权限/失败提示用 [LiquidGlassDialog] 渲染在详情页根层（与「删除帖子」「清空搜索历史」同款），
 * 只有 `prompt.pageToken === 本页标识` 的那一页才弹，避免多个详情层/其它页面误弹。
 */
internal val LocalVideoPipPage = staticCompositionLocalOf<Any?> { null }

/**
 * 1.374：**系统画中画（PiP）视频浮窗** —— 内联播放器 ↔ [VideoPipActivity] 的交接状态。
 *
 * 为什么要有这一层：
 *  · 系统 PiP 是**按 Activity** 的：进入 PiP 的 Activity 会被缩成小窗，任务里它下面的 Activity 重新回到前台。
 *    想让用户「一边看帖子一边看视频」，就得把视频交给一个**独立的播放 Activity**：
 *    点浮窗 → 启动 [VideoPipActivity] → 它立刻进 PiP → MainActivity（帖子页/信息流）回到前台继续可点，
 *    小窗浮在所有页面（以及其它 App）之上。
 *  · 内联的 ExoPlayer 与新 Activity 的 ExoPlayer 不是同一个实例 → 交出去时带「当前进度 / 倍速 / 是否在播」，
 *    浮窗结束（收起/关闭/从小窗展开后返回）时再把最新进度写回这里，由原来的内联 [VideoPlayer] 续上。
 *
 * 同一时间只允许一个视频在浮窗里：点另一个视频的浮窗按钮会先静默关掉旧的。
 */
internal object VideoPipSession {
    /** 每个 [VideoHost] 的唯一 id（进程内自增）；用来把「浮窗中 / 续播信息」精确还给对应的内联播放器 */
    private var nextHostId = 1L
    fun newHostId(): Long = nextHostId++

    /** 当前在浮窗里播放的视频所属宿主 id；内联 [VideoPlayer] 读到自己 → 显示「正在浮窗播放」占位 */
    var activeHostId: Long? by mutableStateOf(null)

    /** 浮窗退出/被关时写回的续播信息；对应内联播放器消费后清空 */
    var restore: Restore? by mutableStateOf(null)
        private set
    private var restoreSerial = 0

    data class Restore(
        val serial: Int,
        val hostId: Long,
        val url: String,
        val positionMs: Long,
        val playWhenReady: Boolean,
        val speed: Float,
    )

    /** 当前浮窗 Activity 提供的「把视频收回内联」入口（内联占位被点击时调用）；Activity 销毁时自己清掉 */
    var returnToInline: (() -> Unit)? = null

    /** 当前浮窗 Activity 提供的「静默关闭（不写回续播）」入口（换另一个视频浮窗时用） */
    var closeActive: (() -> Unit)? = null

    /**
     * 1.375：需要弹给用户的浮窗提示（未开启画中画权限 / 系统拒绝进入 PiP）。
     * 由对应内联 [VideoPlayer] 读取（`hostId` 命中才弹）并 [consumePrompt]；
     * 放在进程级是为了让「进入失败」的 VideoPipActivity 也能把提示交回内联播放器所在的页面展示。
     */
    var prompt: PipPrompt? by mutableStateOf(null)
        private set
    private var promptSerial = 0

    /** hostId → 所属详情页标识（启动浮窗时记录，供 Activity 里「进入失败」回传提示时找回页面） */
    private val hostPage = mutableMapOf<Long, Any?>()

    fun registerHostPage(hostId: Long, pageToken: Any?) {
        if (pageToken != null) hostPage[hostId] = pageToken
    }

    fun showPrompt(hostId: Long, reason: PipPromptReason, pageToken: Any? = null) {
        promptSerial++
        prompt = PipPrompt(
            serial = promptSerial,
            hostId = hostId,
            reason = reason,
            pageToken = pageToken ?: hostPage[hostId],
        )
    }

    fun consumePrompt(p: PipPrompt) {
        if (prompt?.serial == p.serial) prompt = null
    }

    fun clearPrompt() {
        prompt = null
    }

    fun publishRestore(
        hostId: Long,
        url: String,
        positionMs: Long,
        playWhenReady: Boolean,
        speed: Float,
    ) {
        restoreSerial++
        restore = Restore(
            serial = restoreSerial,
            hostId = hostId,
            url = url,
            positionMs = positionMs.coerceAtLeast(0L),
            playWhenReady = playWhenReady,
            speed = if (speed.isFinite() && speed > 0f) speed else 1f,
        )
        activeHostId = null
    }

    fun consumeRestore(r: Restore) {
        if (restore?.serial == r.serial) restore = null
    }

    fun clearRestore() {
        restore = null
    }

    /** 关掉当前浮窗（不写回续播）；用于「已有浮窗时又点了另一个视频的浮窗」 */
    fun closeActivePip() {
        val c = closeActive
        closeActive = null
        returnToInline = null
        activeHostId = null
        c?.invoke()
    }
}

/** PictureInPictureParams 的宽高比合法区间（系统限制约 0.4184 ~ 2.39，留一点余量避免被拦） */
private const val PIP_MIN_ASPECT = 0.43f
private const val PIP_MAX_ASPECT = 2.38f

/**
 * 1.374：浮窗宽高比（宽/高）归一化 —— 非法/未知回落 16:9，并钳到系统允许区间。
 * 纯函数，便于单测（PiP 参数里的 Rational 由 [pipAspectRational] 在运行期拼）。
 */
internal fun pipAspect(raw: Float): Float =
    if (!raw.isFinite() || raw <= 0f) 16f / 9f else raw.coerceIn(PIP_MIN_ASPECT, PIP_MAX_ASPECT)

/** 浮窗宽高比 → (宽, 高) 整数对（千分位近似，足够表达 16:9 / 9:16 / 4:3 等任意比例） */
internal fun pipAspectPair(raw: Float): Pair<Int, Int> {
    val a = pipAspect(raw)
    return (a * 1000f).roundToInt().coerceAtLeast(1) to 1000
}

/** 设备是否支持系统画中画（API 26+ 且厂商声明了该特性；不支持时不显示浮窗按钮） */
internal fun canUseVideoPip(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

/** 1.375：画中画能否使用（设备支持 + 系统「画中画」特殊权限未被关闭） */
internal enum class PipPermissionState { ALLOWED, DENIED, UNSUPPORTED }

/** 1.375：浮窗提示原因 */
internal enum class PipPromptReason { PERMISSION_DENIED, ENTER_FAILED }

/** 1.375：一次浮窗提示（serial 自增：同一条重复触发也能重新弹出）；1.376 带所属详情页标识 */
internal data class PipPrompt(
    val serial: Int,
    val hostId: Long,
    val reason: PipPromptReason,
    val pageToken: Any? = null,
)

/**
 * 1.375：检查系统「画中画」权限（设置 → 应用 → 特殊应用权限 → 画中画，可单独关掉某个 App）。
 *
 * 之前只看了设备特性 `FEATURE_PICTURE_IN_PICTURE`，所以用户关掉本应用的画中画权限后按钮照常出现：
 * 点下去会释放内联播放器 → 启动 VideoPipActivity → `enterPictureInPictureMode` 被系统拒绝 → 又回退到内联续播，
 * 看起来就是「视频在软件内继续播、毫无提示」。
 *
 * AppOps `OPSTR_PICTURE_IN_PICTURE`：`MODE_ALLOWED` / `MODE_DEFAULT`（该 op 默认允许）算允许，
 * 其余（MODE_IGNORED / MODE_ERRORED…）算被拒。读取异常（个别 ROM 差异）时放行，由 `enterPictureInPictureMode` 自己兜底。
 */
internal fun pipPermissionState(context: Context): PipPermissionState {
    if (!canUseVideoPip(context)) return PipPermissionState.UNSUPPORTED
    return try {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return PipPermissionState.ALLOWED
        val uid = android.os.Process.myUid()
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, uid, context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, uid, context.packageName)
        }
        pipStateFromAppOpMode(mode)
    } catch (e: Throwable) {
        PipPermissionState.ALLOWED
    }
}

/**
 * 1.375：AppOps 模式 → 画中画是否允许（纯函数，便于单测）。
 * `MODE_ALLOWED`（0）/ `MODE_DEFAULT`（3，该 op 默认就是允许）算允许；其余（忽略/报错/仅前台…）都算被拒。
 */
internal fun pipStateFromAppOpMode(mode: Int): PipPermissionState =
    when (mode) {
        AppOpsManager.MODE_ALLOWED, AppOpsManager.MODE_DEFAULT -> PipPermissionState.ALLOWED
        else -> PipPermissionState.DENIED
    }

/**
 * 1.375：跳转到系统的「画中画」权限设置。
 * 优先尝试系统隐藏的 PiP 设置页（部分 ROM 有、可直接定位到本应用），不支持则退到本应用详情页
 * （用户在「特殊应用权限 → 画中画」里也能找到）。全部失败返回 false（调用方用 toast 兜底提示路径）。
 */
internal fun openPipPermissionSettings(context: Context): Boolean {
    val pkgUri = Uri.parse("package:${context.packageName}")
    val list = listOf(
        // 部分 Android 13+ 系统/ROM 提供的 PiP 特殊权限页（公开 SDK 没暴露常量，用 action 字符串探测）
        Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS").apply { data = pkgUri },
        Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS"),
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = pkgUri },
    )
    for (intent in list) {
        val ok = runCatching {
            if (context.findActivity() != null) {
                context.startActivity(intent)
            } else {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            true
        }.getOrDefault(false)
        if (ok) return true
    }
    return false
}

/** 启动 [VideoPipActivity] 的 Intent extra 键 */
internal object VideoPipExtra {
    const val URL = "pip_url"
    const val COVER = "pip_cover"
    const val HOST_ID = "pip_host_id"
    const val POSITION = "pip_position"
    const val PLAYING = "pip_playing"
    const val SPEED = "pip_speed"
    const val ASPECT = "pip_aspect"
}

/**
 * 1.374：把内联视频交给系统浮窗。
 *
 * 步骤：先静默关掉已在浮窗里的别的视频 → 释放内联播放器（避免双份声音/抢解码器）→
 * 标记 [VideoPipSession.activeHostId]（内联立即变成「正在浮窗播放」占位）→ 启动 [VideoPipActivity]。
 * 新 Activity 在 onResume 里立刻 `enterPictureInPictureMode`，随后任务栈里的 MainActivity 回到前台，
 * 用户就能一边刷帖子一边看浮窗了。
 *
 * @return true = 已启动；false = 设备不支持
 */
internal fun launchVideoPip(
    context: Context,
    host: VideoHost,
    url: String,
    cover: String,
    positionMs: Long,
    playWhenReady: Boolean,
    speed: Float,
    aspect: Float,
    /** 1.376：调用方详情页标识（进入失败时要回到那一页弹 Liquid Glass 提示） */
    pageToken: Any? = null,
): Boolean {
    when (pipPermissionState(context)) {
        PipPermissionState.UNSUPPORTED -> return false
        PipPermissionState.DENIED -> return false
        PipPermissionState.ALLOWED -> Unit
    }
    val act = context.findActivity() ?: context
    // 同一时间只保留一个浮窗：换视频时把旧的静默关掉（不写回旧视频的续播状态）
    if (VideoPipSession.activeHostId != null && VideoPipSession.activeHostId != host.id) {
        VideoPipSession.closeActivePip()
    }
    // 释放内联播放器：浮窗 Activity 里会新建一个并从 positionMs 续播
    host.player?.let { p ->
        runCatching { p.pause() }
        runCatching { p.release() }
    }
    host.player = null
    host.started = false
    VideoPipSession.clearRestore()
    VideoPipSession.clearPrompt()
    VideoPipSession.registerHostPage(host.id, pageToken)
    VideoPipSession.activeHostId = host.id
    val intent = Intent(act, VideoPipActivity::class.java).apply {
        putExtra(VideoPipExtra.URL, url)
        putExtra(VideoPipExtra.COVER, cover)
        putExtra(VideoPipExtra.HOST_ID, host.id)
        putExtra(VideoPipExtra.POSITION, positionMs)
        putExtra(VideoPipExtra.PLAYING, playWhenReady)
        putExtra(VideoPipExtra.SPEED, speed)
        putExtra(VideoPipExtra.ASPECT, aspect)
    }
    val ok = runCatching { act.startActivity(intent) }.isSuccess
    if (!ok) VideoPipSession.activeHostId = null
    return ok
}

/**
 * 1.376：浮窗提示弹窗 —— 改用全站统一的 **Liquid Glass 对话框**（[LiquidGlassDialog]，与「清空搜索历史」「删除帖子」同款）。
 *
 * 必须由帖子详情页根层调用：`backdrop` 要采样同窗口里挂了 `.layerBackdrop(actionBackdrop)` 的内容层，
 * 且弹窗节点得是它的后续兄弟（不能包在 `Dialog()` 或列表 item 里）。提示语精简为一句现状说明 +「去设置」。
 */
@Composable
internal fun VideoPipPromptDialog(
    backdrop: Backdrop,
    reason: PipPromptReason,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val title = when (reason) {
        PipPromptReason.PERMISSION_DENIED -> "未开启画中画权限"
        PipPromptReason.ENTER_FAILED -> "无法进入画中画"
    }
    val message = when (reason) {
        PipPromptReason.PERMISSION_DENIED -> "系统已关闭「虎仔」的画中画权限，视频仍会在帖子内播放。"
        PipPromptReason.ENTER_FAILED -> "系统没有允许进入画中画，视频已切回帖子内继续播放。"
    }
    LiquidGlassDialog(
        backdrop = backdrop,
        title = title,
        message = message,
        confirmText = "去设置",
        dismissText = "取消",
        onConfirm = onOpenSettings,
        onDismiss = onDismiss,
    )
}
