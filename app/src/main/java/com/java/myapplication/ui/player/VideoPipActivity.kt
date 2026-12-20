package com.java.myapplication.ui.player

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.java.myapplication.ui.theme.LedgerTheme
import com.java.myapplication.ui.theme.isAppDarkTheme

/**
 * 1.374：**系统画中画（PiP）播放 Activity**。
 *
 * 生命周期（设计要点，改前先看）：
 *  1. 由内联视频的浮窗按钮启动（[launchVideoPip]），带 url / 进度 / 倍速 / 是否在播 / 宽高比。
 *  2. `onResume` 里立刻 `enterPictureInPictureMode` → 本页缩成系统小窗，MainActivity 回到前台继续浏览。
 *     · 小窗里渲染纯播放面 [PlayerStage]（不碰方向/系统栏，避免在 PiP 中乱转屏）；
 *     · 小窗与展开态**共用同一个 PlayerStage / PlayerView**，展开时只额外套全屏窗口行为（沉浸式系统栏 + 屏幕常亮 + 按视频方向转屏）。
 *       不要展开时换成 FullscreenVideo（它内部是另一个 PlayerView）：旧 TextureView 解绑时会把 ExoPlayer 的视频输出清掉 → 黑屏。
 *     · 展开态按 Home / `onUserLeaveHint` → 自动再进小窗（API 31+ 用 `setAutoEnterEnabled(true)`）。
 *  3. 结束路径：
 *     · 用户在小窗里点 X 关闭 / 系统收回 → `onStop`：写回续播信息（暂停态）并暂停旧播放器；
 *     · 展开态按返回 / 点退出全屏 / 内联占位点「收回」→ [returnToInline]：写回续播信息（保持播放态）并 finish；
 *     · 换另一个视频浮窗 → [closeSilently]：不写回续播，直接结束。
 *     续播信息写进 [VideoPipSession.restore]，原来的内联 [VideoPlayer] 据此新建播放器并 seek 到原位续播。
 *
 * 小窗里的播/暂停用 [RemoteAction] 广播（[ACTION_TOGGLE_PLAY]），播放状态变化时用 `setPictureInPictureParams` 刷新动作图标。
 */
class VideoPipActivity : ComponentActivity() {

    private var player: ExoPlayer? = null
    private var hostId: Long = -1L
    private var url: String = ""
    private var initialSpeed: Float = 1f
    private var aspect: Float = 16f / 9f
    private var pipRequested = false
    private var suppressRestore = false
    private var restoreSaved = false
    private var receiverRegistered = false

    /** 是否处于 PiP 小窗（含展开/收起切换时由系统回调更新） */
    private val inPipState = mutableStateOf(false)

    /** 是否已经成功进过一次 PiP —— 只有「进过 PiP 再被展开」才进入全屏沉浸式播放（首次启动直接进 PiP） */
    private val enteredPipState = mutableStateOf(false)

    /** 视频是否为竖屏（展开成全屏时决定自动转屏方向） */
    private val portraitState = mutableStateOf(false)

    private val toggleReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_TOGGLE_PLAY) return
            val p = player ?: return
            if (p.isPlaying) {
                p.pause()
            } else {
                if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
                p.play()
            }
        }
    }

    /** 由内联占位点击调用（[VideoPipSession.returnToInline]）：把视频收回帖子里的内联播放器 */
    private val returnAction: () -> Unit = { returnToInline() }

    /** 换另一个视频浮窗时被调用（[VideoPipSession.closeActivePip]）：静默结束，不写回续播 */
    private val closeAction: () -> Unit = { closeSilently() }

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (isInPictureInPictureMode) {
                // 小窗里收到返回：交给系统收掉（onStop 会按「小窗关闭」写回暂停态续播）
                finish()
            } else {
                returnToInline()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        url = intent?.getStringExtra(VideoPipExtra.URL).orEmpty()
        hostId = intent?.getLongExtra(VideoPipExtra.HOST_ID, -1L) ?: -1L
        if (url.isBlank() || !canUseVideoPip(this)) {
            // 启动失败兜底：把「浮窗中」状态还给内联（恢复成暂停在原位），避免占位卡住
            if (hostId >= 0L && VideoPipSession.activeHostId == hostId) {
                VideoPipSession.publishRestore(hostId, url, 0L, false, 1f)
            }
            finish()
            return
        }
        val cover = intent?.getStringExtra(VideoPipExtra.COVER).orEmpty()
        val positionMs = (intent?.getLongExtra(VideoPipExtra.POSITION, 0L) ?: 0L).coerceAtLeast(0L)
        val wantPlay = intent?.getBooleanExtra(VideoPipExtra.PLAYING, true) ?: true
        initialSpeed = intent?.getFloatExtra(VideoPipExtra.SPEED, 1f) ?: 1f
        aspect = pipAspect(intent?.getFloatExtra(VideoPipExtra.ASPECT, 16f / 9f) ?: (16f / 9f))

        val p = buildPlayer(this, url)
        if (VideoMuteState.muted) p.volume = 0f
        runCatching { p.setPlaybackSpeed(initialSpeed) }
        if (positionMs > 0L) p.seekTo(positionMs)
        // buildPlayer 默认 playWhenReady=true；暂停态浮出（用户本来就暂停着）就保持暂停
        if (!wantPlay) p.pause()
        player = p
        runCatching {
            val vs0 = p.videoSize
            if (vs0.width > 0 && vs0.height > 0) portraitState.value = vs0.height > vs0.width
        }
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePipParams()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspect = pipAspect(
                        videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height,
                    )
                    portraitState.value = videoSize.height > videoSize.width
                    updatePipParams()
                }
            }
        })

        val filter = IntentFilter(ACTION_TOGGLE_PLAY)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                toggleReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }

        onBackPressedDispatcher.addCallback(this, backCallback)

        VideoPipSession.returnToInline = returnAction
        VideoPipSession.closeActive = closeAction
        VideoPipSession.activeHostId = hostId

        updatePipParams()

        setContent {
            LedgerTheme(darkTheme = isAppDarkTheme()) {
                var posterUp by remember { mutableStateOf(true) }
                val inPip = inPipState.value
                // 只有「已经进过小窗、现在不在小窗」= 用户把浮窗展开成了全屏播放器
                val expanded = enteredPipState.value && !inPip
                val view = LocalView.current
                // 展开态：沉浸式系统栏 + 屏幕常亮（与 FullscreenVideo 同款）；回到小窗/结束时自动还原
                DisposableEffect(expanded) {
                    if (!expanded) return@DisposableEffect onDispose { }
                    val w = window
                    val c = WindowInsetsControllerCompat(w, view)
                    c.hide(WindowInsetsCompat.Type.systemBars())
                    c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    onDispose {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        WindowInsetsControllerCompat(w, view).show(WindowInsetsCompat.Type.systemBars())
                        w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                // 展开态：方向跟随视频（竖屏视频锁竖屏、横屏视频锁横屏）；小窗态不碰方向
                LaunchedEffect(expanded, portraitState.value) {
                    if (!expanded) return@LaunchedEffect
                    requestedOrientation = if (portraitState.value) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    // 小窗与展开态共用同一个 PlayerStage/PlayerView（不换渲染面，避免黑屏）
                    val ui = rememberPlayerUi(p)
                    PlayerStage(
                        player = p,
                        ui = ui,
                        isFullscreen = true,
                        posterUrl = cover.ifBlank { null },
                        posterScale = ContentScale.Fit,
                        posterVisible = posterUp && cover.isNotBlank(),
                        onReady = { posterUp = false },
                        onToggleFullscreen = { returnToInline() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 首次启动：立刻请求进入 PiP（必须在 resumed 状态下调用；post 到窗口 attach 后更稳）
        if (!enteredPipState.value && !pipRequested && !isInPictureInPictureMode) {
            pipRequested = true
            window.decorView.post { enterPipNow() }
        }
    }

    private fun enterPipNow() {
        if (isFinishing || isDestroyed || isInPictureInPictureMode) return
        val ok = runCatching { enterPictureInPictureMode(buildPipParams()) }.getOrDefault(false)
        if (!ok) {
            // 1.375: 系统拒绝进入 PiP（权限被关 / 个别 ROM 限制）→ 交回内联继续播，并让内联页弹出提示
            //（不能静默回退：用户会以为浮窗功能坏了）
            VideoPipSession.showPrompt(hostId, PipPromptReason.ENTER_FAILED)
            returnToInline()
        }
    }

    /** API 31 以下没有 autoEnterEnabled：展开态按 Home 时在这里手动进小窗 */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !isInPictureInPictureMode) {
            runCatching { enterPictureInPictureMode(buildPipParams()) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipState.value = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            enteredPipState.value = true
            updatePipParams()
        }
    }

    override fun onStop() {
        super.onStop()
        // 小窗被用户点 X 关闭 / 被系统收回 / 离开后未进小窗：写回「暂停态」续播信息并暂停旧播放器，
        // 避免后台继续出声；同时结束这个只承载浮窗的 Activity（否则会留成后台 stopped 任务、播放器也不释放）
        if (!suppressRestore && !restoreSaved) {
            saveRestore(playWhenReady = false)
            if (!isFinishing) {
                if (isTaskRoot) finishAndRemoveTask() else finish()
            }
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(toggleReceiver) }
            receiverRegistered = false
        }
        // 只清自己的回调（可能已有新的浮窗 Activity 注册了它的回调）
        if (VideoPipSession.returnToInline === returnAction) VideoPipSession.returnToInline = null
        if (VideoPipSession.closeActive === closeAction) VideoPipSession.closeActive = null
        val p = player
        player = null
        runCatching { p?.release() }
        super.onDestroy()
    }

    /** 用户主动退出（展开态返回 / 退出全屏钮 / 内联占位点「收回」）：保持当前播放状态收回内联 */
    private fun returnToInline() {
        if (restoreSaved) {
            // 已经写过续播（例如重复点击）：直接结束
            suppressRestore = true
            finish()
            return
        }
        val p = player
        val continuePlaying = p != null &&
            p.playWhenReady &&
            p.playbackState != Player.STATE_ENDED
        saveRestore(playWhenReady = continuePlaying)
        suppressRestore = true
        finish()
    }

    /** 另一个视频要进浮窗：静默结束本页（不写回续播、不抢 activeHostId） */
    private fun closeSilently() {
        suppressRestore = true
        restoreSaved = true
        runCatching { player?.pause() }
        finish()
    }

    /** 写回续播信息（只写一次）并暂停本页播放器，避免与新内联播放器同时出声 */
    private fun saveRestore(playWhenReady: Boolean) {
        if (restoreSaved) return
        restoreSaved = true
        val p = player
        val pos = p?.currentPosition ?: 0L
        val spd = p?.playbackParameters?.speed ?: initialSpeed
        runCatching { p?.pause() }
        VideoPipSession.publishRestore(
            hostId = hostId,
            url = url,
            positionMs = pos,
            playWhenReady = playWhenReady,
            speed = spd,
        )
    }

    private fun aspectRational(): Rational {
        val (w, h) = pipAspectPair(aspect)
        return Rational(w, h)
    }

    private fun buildPipActions(): List<RemoteAction> {
        val playing = player?.isPlaying == true
        val iconRes = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val label = if (playing) "暂停" else "播放"
        val pi = PendingIntent.getBroadcast(
            this,
            1,
            Intent(ACTION_TOGGLE_PLAY).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return listOf(
            RemoteAction(Icon.createWithResource(this, iconRes), label, label, pi),
        )
    }

    private fun buildPipParams(): PictureInPictureParams {
        val b = PictureInPictureParams.Builder()
            .setAspectRatio(aspectRational())
            .setActions(buildPipActions())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // 展开成整屏播放器后按 Home → 自动回到小窗（不用重新走启动流程）
            b.setAutoEnterEnabled(true)
            b.setSeamlessResizeEnabled(true)
        }
        return b.build()
    }

    private fun updatePipParams() {
        runCatching { setPictureInPictureParams(buildPipParams()) }
    }

    private companion object {
        const val ACTION_TOGGLE_PLAY = "com.java.myapplication.action.PIP_TOGGLE_PLAY"
    }
}
