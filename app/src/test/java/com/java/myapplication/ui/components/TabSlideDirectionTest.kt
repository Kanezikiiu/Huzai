package com.java.myapplication.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.367: 多 Tab 页面左右滑动过场的方向判定。
 *
 * 约定：+1 = 目标在后（新页从右进、旧页向左出）；-1 = 目标在前（反向）；0 = 同一位置。
 */
class TabSlideDirectionTest {

    @Test
    fun `moving to a later tab is forward`() {
        assertEquals(1, tabSlideDirection(0, 1))
        assertEquals(1, tabSlideDirection(1, 5))
    }

    @Test
    fun `moving to an earlier tab is backward`() {
        assertEquals(-1, tabSlideDirection(5, 1))
        assertEquals(-1, tabSlideDirection(1, 0))
    }

    @Test
    fun `same index has no direction`() {
        assertEquals(0, tabSlideDirection(0, 0))
        assertEquals(0, tabSlideDirection(3, 3))
    }

    // 1.373: 「先过场、后加载」—— 落定等待时长必须与 transitionSpec 的实际动画时长一致
    @Test
    fun `settle delay matches slide duration when moving to another tab`() {
        assertEquals(TAB_SLIDE_MS.toLong(), tabSlideSettleDelayMs(0, 1))
        assertEquals(TAB_SLIDE_MS.toLong(), tabSlideSettleDelayMs(4, 2))
    }

    @Test
    fun `settle delay matches fade duration when staying at same index`() {
        assertEquals(TAB_FADE_MS.toLong(), tabSlideSettleDelayMs(2, 2))
    }

    @Test
    fun `settle delay is shorter than slide for same index`() {
        assertEquals(120L, TAB_FADE_MS.toLong())
        assertEquals(260L, TAB_SLIDE_MS.toLong())
        assertTrue(tabSlideSettleDelayMs(1, 1) < tabSlideSettleDelayMs(1, 2))
    }

    // 1.393：分类面板左右滑动切换的目标下标（到头不循环）
    @Test
    fun `swipe target moves one tab within bounds`() {
        assertEquals(1, tabSwipeTargetIndex(0, 1, 3))
        assertEquals(1, tabSwipeTargetIndex(2, -1, 3))
    }

    @Test
    fun `swipe target stops at both edges`() {
        assertNull(tabSwipeTargetIndex(0, -1, 3))
        assertNull(tabSwipeTargetIndex(2, 1, 3))
    }

    @Test
    fun `swipe target rejects invalid current index or empty list`() {
        assertNull(tabSwipeTargetIndex(-1, 1, 3))
        assertNull(tabSwipeTargetIndex(0, 1, 0))
    }
}
