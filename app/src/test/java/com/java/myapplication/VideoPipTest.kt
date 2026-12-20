package com.java.myapplication

import android.app.AppOpsManager
import com.java.myapplication.ui.player.PipPermissionState
import com.java.myapplication.ui.player.pipAspect
import com.java.myapplication.ui.player.pipAspectPair
import com.java.myapplication.ui.player.pipStateFromAppOpMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.374：系统画中画浮窗的纯函数部分 —— 浮窗宽高比归一化。
 *
 * 系统 PictureInPictureParams.setAspectRatio 只接受约 0.4184~2.39 的宽高比；
 * 非法/未知（0、负数、NaN、∞）必须回落 16:9，不能把坏比例带进 PiP 参数。
 */
class VideoPipTest {

    @Test
    fun `valid aspects are kept`() {
        assertEquals(16f / 9f, pipAspect(16f / 9f), 1e-4f)
        assertEquals(9f / 16f, pipAspect(9f / 16f), 1e-4f)
        assertEquals(4f / 3f, pipAspect(4f / 3f), 1e-4f)
    }

    @Test
    fun `out of range aspects are clamped to system range`() {
        assertEquals(0.43f, pipAspect(0.1f), 1e-4f)
        assertEquals(2.38f, pipAspect(10f), 1e-4f)
    }

    @Test
    fun `invalid aspects fall back to 16 by 9`() {
        assertEquals(16f / 9f, pipAspect(0f), 1e-4f)
        assertEquals(16f / 9f, pipAspect(-3f), 1e-4f)
        assertEquals(16f / 9f, pipAspect(Float.NaN), 1e-4f)
        assertEquals(16f / 9f, pipAspect(Float.POSITIVE_INFINITY), 1e-4f)
        assertEquals(16f / 9f, pipAspect(Float.NEGATIVE_INFINITY), 1e-4f)
    }

    @Test
    fun `aspect pair approximates the ratio with positive integers`() {
        val (w, h) = pipAspectPair(16f / 9f)
        assertEquals(1000, h)
        assertTrue("16:9 宽应为 1777~1778，实际 $w", w in 1777..1778)
        val (pw, ph) = pipAspectPair(9f / 16f)
        assertTrue("竖屏 9:16 宽高都应 > 0", pw > 0 && ph > 0)
        assertTrue("9:16 宽应小于高", pw < ph)
    }

    // ---------- 1.375：画中画权限（AppOps 模式映射） ----------

    @Test
    fun `app op allowed and default mean pip allowed`() {
        assertEquals(PipPermissionState.ALLOWED, pipStateFromAppOpMode(AppOpsManager.MODE_ALLOWED))
        assertEquals(PipPermissionState.ALLOWED, pipStateFromAppOpMode(AppOpsManager.MODE_DEFAULT))
    }

    @Test
    fun `other app op modes mean pip denied`() {
        assertEquals(PipPermissionState.DENIED, pipStateFromAppOpMode(AppOpsManager.MODE_IGNORED))
        assertEquals(PipPermissionState.DENIED, pipStateFromAppOpMode(AppOpsManager.MODE_ERRORED))
        assertEquals(PipPermissionState.DENIED, pipStateFromAppOpMode(AppOpsManager.MODE_FOREGROUND))
        assertEquals(PipPermissionState.DENIED, pipStateFromAppOpMode(-1))
    }
}
