package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoSorterTest {

    private val memos = listOf(
        Memo(1, "Beta", "Work", "Short", "14.12.2026,09:30:00"),
        Memo(2, "alpha", "Home", "A much longer memo content here", "14.12.2026,14:15:00"),
        Memo(3, "Gamma", "Work", "Medium text", "14.12.2026,23:45:00")
    )

    @Test
    fun sortNewestFirstHandles24HourTimesCorrectly() {
        val sorted = MemoSorter.sort(memos, SortOrder.NEWEST_FIRST)
        assertEquals(listOf(3L, 2L, 1L), sorted.map { it.id })
    }

    @Test
    fun sortOldestFirstHandles24HourTimesCorrectly() {
        val sorted = MemoSorter.sort(memos, SortOrder.OLDEST_FIRST)
        assertEquals(listOf(1L, 2L, 3L), sorted.map { it.id })
    }

    @Test
    fun sortLongestFirst() {
        val sorted = MemoSorter.sort(memos, SortOrder.LONGEST_FIRST)
        assertEquals(listOf(2L, 3L, 1L), sorted.map { it.id })
    }

    @Test
    fun sortShortestFirst() {
        val sorted = MemoSorter.sort(memos, SortOrder.SHORTEST_FIRST)
        assertEquals(listOf(1L, 3L, 2L), sorted.map { it.id })
    }

    @Test
    fun sortAlphabeticallyAscAndDesc() {
        val asc = MemoSorter.sort(memos, SortOrder.ALPHA_ASC)
        assertEquals(listOf(2L, 1L, 3L), asc.map { it.id })

        val desc = MemoSorter.sort(memos, SortOrder.ALPHA_DESC)
        assertEquals(listOf(3L, 1L, 2L), desc.map { it.id })
    }
}
