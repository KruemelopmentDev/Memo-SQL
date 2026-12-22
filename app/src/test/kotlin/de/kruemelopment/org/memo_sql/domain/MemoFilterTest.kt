package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoFilterTest {

    private val memos = listOf(
        Memo(1, "Einkauf", "Privat", "Milch und Brot", "10.12.2026,10:00:00", isFavorite = true, password = null),
        Memo(2, "Geheim", "Arbeit", "TopSecretPin", "10.12.2026,12:00:00", isFavorite = false, password = "123"),
        Memo(3, "Meeting", "Arbeit", "Agenda besprechen", "11.12.2026,15:00:00", isFavorite = true, password = null)
    )

    @Test
    fun multipleMatchingCriteriaDoNotProduceDuplicates() {
        val criteria = MemoFilterCriteria(
            categories = setOf("Privat"),
            dates = setOf("10.12.2026"),
            favoritesOnly = true
        )
        val filtered = MemoFilter.filter(memos, criteria)
        assertEquals(listOf(1L, 2L, 3L), filtered.map { it.id })
    }

    @Test
    fun searchDoesNotLeakPasswordProtectedContent() {
        val result = MemoFilter.filter(memos, MemoFilterCriteria(), searchQuery = "TopSecretPin")
        assertEquals(emptyList<Long>(), result.map { it.id })

        val byTitle = MemoFilter.filter(memos, MemoFilterCriteria(), searchQuery = "geheim")
        assertEquals(listOf(2L), byTitle.map { it.id })
    }

    @Test
    fun widgetTokenFilteringSupportsLegacyTokensWithoutDuplicates() {
        val result = MemoFilter.filterByWidgetTokens(
            memos,
            "Arbeit§%21/markedmemo/643%§%21/passwordprotected/643%§%21/"
        )
        assertEquals(listOf(1L, 2L, 3L), result.map { it.id })
    }
}
