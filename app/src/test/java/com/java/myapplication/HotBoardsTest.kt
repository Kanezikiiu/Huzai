package com.java.myapplication

import com.java.myapplication.data.HupuBoardRotation
import com.java.myapplication.data.filterHotBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 1.380：热帖来源版块设置 —— 过滤/校验纯函数。
 */
class HotBoardsTest {

    @Test
    fun `keeps only known boards in canonical order and drops unknown or duplicates`() {
        val known = listOf("/", "/all-nba", "/all-lol")
        val saved = listOf("/all-lol", "/all-unknown", "/", "/all-lol")
        assertEquals(listOf("/", "/all-lol"), filterHotBoards(saved, known))
    }

    @Test
    fun `empty saved or empty known yields empty`() {
        val known = listOf("/", "/all-nba")
        assertTrue(filterHotBoards(emptyList(), known).isEmpty())
        assertTrue(filterHotBoards(listOf("/"), emptyList()).isEmpty())
        assertTrue(filterHotBoards(listOf("/all-digital"), known).isEmpty())
    }

    @Test
    fun `board pool lists are consistent and have unique paths`() {
        val boards = HupuBoardRotation.BOARDS
        val pool = HupuBoardRotation.POOL
        assertEquals(10, boards.size)
        assertEquals(boards.size, boards.map { it.path }.toSet().size)
        assertEquals(boards.map { it.path }, pool)
        assertTrue(boards.all { it.name.isNotBlank() })
        assertEquals("NBA", HupuBoardRotation.boardName("/all-nba"))
        assertEquals("/all-unknown", HupuBoardRotation.boardName("/all-unknown"))
    }
}
