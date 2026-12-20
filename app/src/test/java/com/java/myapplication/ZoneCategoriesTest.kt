package com.java.myapplication

import com.java.myapplication.data.HupuCategory
import com.java.myapplication.data.orderZoneCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.377：专区频道自定义 —— 按保存顺序挑出专区类别（纯函数）。
 */
class ZoneCategoriesTest {

    private fun cat(id: String, name: String = id) = HupuCategory(cateId = id, name = name)

    @Test
    fun `saved order is preserved and unknown ids are dropped`() {
        val all = listOf(cat("sports"), cat("ent"), cat("game"), cat("life"))
        val out = orderZoneCategories(listOf("game", "unknown", "sports"), all)
        assertEquals(listOf("game", "sports"), out.map { it.cateId })
    }

    @Test
    fun `duplicates are kept once and blank ids ignored`() {
        val all = listOf(cat("a"), cat("b"), cat("c"))
        val out = orderZoneCategories(listOf("b", "a", "b", "", "c", "a"), all)
        assertEquals(listOf("b", "a", "c"), out.map { it.cateId })
    }

    @Test
    fun `empty saved list or empty catalog yields empty`() {
        val all = listOf(cat("a"), cat("b"))
        assertTrue(orderZoneCategories(emptyList(), all).isEmpty())
        assertTrue(orderZoneCategories(listOf("a"), emptyList()).isEmpty())
    }
}
